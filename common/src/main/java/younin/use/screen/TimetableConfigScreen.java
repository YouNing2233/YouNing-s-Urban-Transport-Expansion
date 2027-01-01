package younin.use.screen;

import mtr.client.ClientData;
import mtr.client.IDrawing;
import mtr.data.IGui;
import mtr.data.Route;
import mtr.mappings.ScreenMapper;
import mtr.mappings.Text;
import mtr.mappings.UtilitiesClient;
import mtr.screen.WidgetBetterTextField;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import mtr.screen.WidgetBetterCheckbox;
import younin.use.Use;
import younin.use.block.BlockTimetableBj;
import younin.use.packet.UsePackets;

/**
 * 列车时刻表配置：线路（自动 / 手动选）＋ 本站距始发站的运行分钟数。
 *
 * <p>运行时分必须手填：MTR 的区间时刻（{@code Depot.platformTimes}）只在服务端，
 * 且不随 Depot 下发客户端，纯客户端玩家拿不到。手填值存在方块实体里随区块同步，
 * 渲染时用「车辆段发车时刻 + 该分钟数」得到到站时刻。</p>
 */
public class TimetableConfigScreen extends ScreenMapper implements IGui {

    private final BlockPos blockPos;
    private final WidgetBetterCheckbox autoCheckbox;
    private final Button routeButton;
    private final WidgetBetterTextField runMinutesInput;
    private final int initialRunMinutes;
    private boolean runMinutesInitialised = false;
    private long selectedRouteId = 0L;

    public TimetableConfigScreen(BlockPos blockPos) {
        super(Text.literal(""));
        this.blockPos = blockPos;
        int runMinutes = 0;
        final BlockEntity be = Minecraft.getInstance().level == null ? null : Minecraft.getInstance().level.getBlockEntity(blockPos);
        if (be instanceof BlockTimetableBj.Tile tile) {
            selectedRouteId = tile.getRouteId();
            runMinutes = tile.getRunMinutes();
        }
        autoCheckbox = new WidgetBetterCheckbox(0, 0, 0, 0,
                Text.translatable("gui.mtr.automatically_detect_nearby_platform"), selected -> {
                    if (selected) {
                        selectedRouteId = 0L;
                        updateRouteButton();
                    }
                });
        routeButton = Button.builder(Text.translatable("gui.use.timetable.select_route"), button -> openRouteSelector())
                .size(PANEL_WIDTH, SQUARE_SIZE).build();
        runMinutesInput = new WidgetBetterTextField(WidgetBetterTextField.TextFieldFilter.POSITIVE_INTEGER,
                Text.translatable("gui.use.timetable.run_minutes_placeholder").getString(), 4);
        this.initialRunMinutes = runMinutes;
    }

    @Override
    protected void init() {
        super.init();
        autoCheckbox.setChecked(selectedRouteId == 0L);
        IDrawing.setPositionAndWidth(autoCheckbox, SQUARE_SIZE, SQUARE_SIZE, PANEL_WIDTH);
        addRenderableWidget(autoCheckbox);
        routeButton.setPosition(SQUARE_SIZE, SQUARE_SIZE * 2 + TEXT_PADDING);
        updateRouteButton();
        addRenderableWidget(routeButton);
        IDrawing.setPositionAndWidth(runMinutesInput, SQUARE_SIZE + TEXT_FIELD_PADDING / 2,
                SQUARE_SIZE * 5 + TEXT_FIELD_PADDING / 2, PANEL_WIDTH / 2 - TEXT_FIELD_PADDING);
        addRenderableWidget(runMinutesInput);
        if (!runMinutesInitialised) {
            // 只在首次进入时填初值；从线路列表返回会再 init 一次，不能覆盖玩家已输入的内容
            runMinutesInput.setValue(String.valueOf(initialRunMinutes));
            runMinutesInitialised = true;
        }
    }

    /** 按钮上直接显示当前选中的线路名，选没选中一眼可辨。 */
    private void updateRouteButton() {
        final Route route = routeById(selectedRouteId);
        final String name = route == null ? null : lineName(route);
        routeButton.setMessage(name == null || name.isEmpty()
                ? Text.translatable("gui.use.timetable.select_route")
                : Text.literal(name));
    }

    private static Route routeById(long routeId) {
        if (routeId == 0L || ClientData.ROUTES == null) {
            return null;
        }
        for (final Route route : ClientData.ROUTES) {
            if (route.id == routeId) {
                return route;
            }
        }
        return null;
    }

    /** 线路名取「|」前的部分（中文名），翻译失败则用原文。 */
    private static String lineName(Route route) {
        String raw = route.name == null ? "" : route.name;
        final int bar = raw.indexOf('|');
        if (bar >= 0) {
            raw = raw.substring(0, bar);
        }
        final String text = Text.translatable(raw).getString();
        return text == null || text.isEmpty() ? raw : text;
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float delta) {
        final Font textRenderer = Minecraft.getInstance().font;
        renderBackground(guiGraphics);
        guiGraphics.drawString(textRenderer, Text.translatable("gui.use.timetable.run_minutes").getString(),
                SQUARE_SIZE, SQUARE_SIZE * 4 + TEXT_PADDING, ARGB_WHITE, false);
        guiGraphics.drawString(textRenderer, Text.translatable("gui.use.timetable.run_minutes_hint").getString(),
                SQUARE_SIZE, SQUARE_SIZE * 6 + TEXT_PADDING * 2, ARGB_WHITE, false);
        super.render(guiGraphics, mouseX, mouseY, delta);
    }

    private void openRouteSelector() {
        UtilitiesClient.setScreen(Minecraft.getInstance(),
                new RouteSelectorScreen(this, selectedRouteId, routeId -> {
                    selectedRouteId = routeId;
                    autoCheckbox.setChecked(routeId == 0L);
                }, routesServingNearbyStation()));
    }

    /**
     * 线路过滤：只保留经过本站（牌位所在站）任意站台的线路。
     * 时刻表显示的是本站的发车信息，别的站/别的线的线路选了也不会来车；
     * 方块不在任何站内（或站数据缺失）时返回 null，不过滤（列全部线路）。
     */
    private java.util.function.Predicate<mtr.data.Route> routesServingNearbyStation() {
        if (ClientData.STATIONS == null || ClientData.DATA_CACHE == null) {
            return null;
        }
        final mtr.data.Station station =
                mtr.data.RailwayData.getStation(ClientData.STATIONS, ClientData.DATA_CACHE, blockPos);
        if (station == null) {
            return null;
        }
        final java.util.Set<Long> stationPlatformIds = new java.util.HashSet<>();
        try {
            for (final mtr.data.Platform platform :
                    ClientData.DATA_CACHE.requestStationIdToPlatforms(station.id).values()) {
                stationPlatformIds.add(platform.id);
            }
        } catch (Exception e) {
            return null;
        }
        if (stationPlatformIds.isEmpty()) {
            return null;
        }
        return route -> {
            for (final long pid : stationPlatformIds) {
                if (route.containsPlatformId(pid)) {
                    return true;
                }
            }
            return false;
        };
    }

    /** 输入框里的分钟数；非法或为空时回退到 0。 */
    private int readRunMinutes() {
        try {
            final int minutes = Integer.parseInt(runMinutesInput.getValue());
            return Math.max(0, Math.min(BlockTimetableBj.MAX_RUN_MINUTES, minutes));
        } catch (Exception e) {
            return 0;
        }
    }

    @Override
    public void onClose() {
        final int minutes = readRunMinutes();
        // 先写本地方块实体：重开界面、渲染都立刻反映新值，不必等网络往返
        final Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.level.getBlockEntity(blockPos) instanceof BlockTimetableBj.Tile tile) {
            tile.applyConfig(selectedRouteId, minutes);
        }
        Use.LOGGER.info("[USE] timetable config sent: pos={} route={} minutes={}", blockPos, selectedRouteId, minutes);
        UsePackets.sendTimetableRoute(blockPos, selectedRouteId, minutes);
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
