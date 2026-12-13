package younin.use.screen;

import mtr.client.ClientData;
import mtr.client.IDrawing;
import mtr.data.IGui;
import mtr.data.NameColorDataBase;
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
import younin.use.block.BlockTimetableBj;
import younin.use.packet.UsePackets;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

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
        final List<NameColorDataBase> routes = new ArrayList<>();
        if (ClientData.ROUTES != null) {
            routes.addAll(ClientData.ROUTES);
        }
        final Set<Long> selected = new HashSet<>();
        if (selectedRouteId != 0L) {
            selected.add(selectedRouteId);
        }
        final Minecraft mc = Minecraft.getInstance();
        UtilitiesClient.setScreen(mc, new mtr.screen.DashboardListSelectorScreen(() -> {
            UtilitiesClient.setScreen(mc, TimetableConfigScreen.this);
            autoCheckbox.setChecked(selectedRouteId == 0L);
        }, routes, selected, false, false) {
            @Override
            public void onClose() {
                // 从列表返回时读回单选结果
                if (!selected.isEmpty()) {
                    selectedRouteId = selected.iterator().next();
                } else {
                    selectedRouteId = 0L;
                }
                super.onClose();
            }
        });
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
        UsePackets.sendTimetableRoute(blockPos, selectedRouteId, readRunMinutes());
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
