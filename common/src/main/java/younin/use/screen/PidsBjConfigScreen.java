package younin.use.screen;

import io.netty.buffer.Unpooled;
import mtr.client.ClientData;
import mtr.client.IDrawing;
import mtr.data.IGui;
import mtr.data.DataConverter;
import mtr.data.Platform;
import mtr.data.RailwayData;
import mtr.data.Station;
import mtr.mappings.ScreenMapper;
import mtr.mappings.Text;
import mtr.mappings.UtilitiesClient;
import mtr.RegistryClient;
import mtr.screen.DashboardListSelectorScreen;
import mtr.screen.WidgetBetterCheckbox;
import mtr.screen.WidgetBetterTextField;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntity;
import younin.use.block.BlockPidsBj;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;


/**
 * PIDS (Tianjin Metro) configuration screen.
 *
 * <p>Layout is a row-by-row port of the upstream Mapping API
 * {@code younin.use.mod.screen.PidsBjConfigScreen}: every widget uses the same
 * {@code SQUARE_SIZE} / {@code TEXT_PADDING} / {@code TEXT_FIELD_PADDING} row formulas and the
 * same two-column split for the page number field and the advertisement button.</p>
 *
 * <p>Two intentional differences from upstream (see the porting report):</p>
 * <ul>
 *     <li>The two button labels keep this fork's descriptive translation keys
 *     ({@code gui.tjmetro.filter_platforms} / {@code gui.tjmetro.play_advertisements}) instead of
 *     upstream's copy-pasted vanilla {@code selectWorld.edit} placeholder.</li>
 *     <li>The fork-only "use real time" checkbox (no upstream equivalent: upstream's block entity
 *     has no such field) is appended on its own row below the upstream block, so every upstream
 *     control stays at its exact upstream coordinates.</li>
 * </ul>
 */
public class PidsBjConfigScreen extends ScreenMapper implements IGui {

    private final BlockPos blockPos;
    private final WidgetBetterCheckbox selectAllCheckbox;
    private final WidgetBetterCheckbox useRealTimeCheckbox;
    private final WidgetBetterCheckbox onlyFirstLastTrainCheckbox;
    private final Button filterButton;
    private final Button categoryButton;
    private final WidgetBetterTextField displayPageInput;
    private final Set<Long> filterPlatformIds;
    private final int displayPage;
    private final int filteredAdsCount;
    private boolean useRealTime;
    private boolean onlyFirstLastTrain;
    /** 吊板版 PIDS 不支持「仅显示首末车时间」，界面里直接不显示该选项。 */
    private final boolean psdTopScreen;

    public PidsBjConfigScreen(BlockPos blockPos) {
        super(Text.literal(""));
        this.blockPos = blockPos;
        this.filterPlatformIds = new HashSet<>();

        int displayPage = 0;
        int filteredAdsCount = 0;
        final BlockEntity blockEntity = Minecraft.getInstance().level.getBlockEntity(blockPos);
        psdTopScreen = false;
        if (blockEntity instanceof BlockPidsBj.TileEntityBlockPidsBj pidsEntity) {
            filterPlatformIds.addAll(pidsEntity.getPlatformIds());
            useRealTime = pidsEntity.isUseRealTime();
            onlyFirstLastTrain = pidsEntity.isOnlyFirstLastTrain();
            displayPage = pidsEntity.getDisplayPage();
            filteredAdsCount = pidsEntity.getCategories().size();
        }
        this.displayPage = displayPage;
        this.filteredAdsCount = filteredAdsCount;

        selectAllCheckbox = new WidgetBetterCheckbox(0, 0, PANEL_WIDTH, SQUARE_SIZE, Text.translatable("gui.mtr.automatically_detect_nearby_platform"), selected -> {
            if (selected) {
                filterPlatformIds.clear();
            }
        });

        useRealTimeCheckbox = new WidgetBetterCheckbox(0, 0, PANEL_WIDTH, SQUARE_SIZE, Text.translatable("gui.tjmetro.use_real_time"), selected -> {
            useRealTime = selected;
        });

        onlyFirstLastTrainCheckbox = new WidgetBetterCheckbox(0, 0, PANEL_WIDTH, SQUARE_SIZE, Text.translatable("gui.tjmetro.only_first_last_train"), selected -> {
            onlyFirstLastTrain = selected;
        });

        filterButton = Button.builder(Component.translatable("gui.tjmetro.filter_platforms"), button -> openPlatformSelector()).size(PANEL_WIDTH / 2, SQUARE_SIZE).build();
        categoryButton = Button.builder(Component.translatable("gui.tjmetro.play_advertisements"), button -> openCategorySelector()).size(PANEL_WIDTH / 2, SQUARE_SIZE).build();
        displayPageInput = new WidgetBetterTextField(WidgetBetterTextField.TextFieldFilter.POSITIVE_INTEGER, "1", 3);
    }

    @Override
    protected void init() {
        super.init();

        selectAllCheckbox.setChecked(filterPlatformIds.isEmpty());
        IDrawing.setPositionAndWidth(selectAllCheckbox, SQUARE_SIZE, SQUARE_SIZE, PANEL_WIDTH);
        addDrawableChild(selectAllCheckbox);

        IDrawing.setPositionAndWidth(filterButton, SQUARE_SIZE, SQUARE_SIZE * 3, PANEL_WIDTH / 2);
        addDrawableChild(filterButton);

        displayPageInput.setValue(String.valueOf(displayPage + 1));
        IDrawing.setPositionAndWidth(displayPageInput, SQUARE_SIZE + TEXT_FIELD_PADDING / 2, SQUARE_SIZE * 5 + TEXT_FIELD_PADDING / 2, PANEL_WIDTH / 2 - TEXT_FIELD_PADDING);
        addDrawableChild(displayPageInput);

        IDrawing.setPositionAndWidth(categoryButton, SQUARE_SIZE + TEXT_FIELD_PADDING / 2, SQUARE_SIZE * 7 + TEXT_FIELD_PADDING, PANEL_WIDTH / 2);
        addDrawableChild(categoryButton);

        useRealTimeCheckbox.setChecked(useRealTime);
        IDrawing.setPositionAndWidth(useRealTimeCheckbox, SQUARE_SIZE, SQUARE_SIZE * 8 + TEXT_FIELD_PADDING * 2, PANEL_WIDTH);
        addDrawableChild(useRealTimeCheckbox);

        onlyFirstLastTrainCheckbox.setChecked(onlyFirstLastTrain);
        IDrawing.setPositionAndWidth(onlyFirstLastTrainCheckbox, SQUARE_SIZE, SQUARE_SIZE * 9 + TEXT_FIELD_PADDING * 2, PANEL_WIDTH);
        // 原来同一行又 addDrawableChild 了一次，控件被注册两遍（尺寸/点击区域错乱）
        if (!psdTopScreen) {
            addDrawableChild(onlyFirstLastTrainCheckbox);
        }
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float delta) {
        final Font textRenderer = Minecraft.getInstance().font;
        renderBackground(guiGraphics);
        guiGraphics.drawString(textRenderer, Text.translatable("gui.mtr.filtered_platforms", selectAllCheckbox.selected() ? 0 : filterPlatformIds.size()).getString(), SQUARE_SIZE, SQUARE_SIZE * 2 + TEXT_PADDING, ARGB_WHITE, false);
        guiGraphics.drawString(textRenderer, Text.translatable("gui.mtr.display_page").getString(), SQUARE_SIZE, SQUARE_SIZE * 4 + TEXT_PADDING, ARGB_WHITE, false);
        guiGraphics.drawString(textRenderer, Text.translatable("gui.tjmetro.filtered_ads", filteredAdsCount).getString(), SQUARE_SIZE, SQUARE_SIZE * 6 + TEXT_PADDING * 2, ARGB_WHITE, false);
        super.render(guiGraphics, mouseX, mouseY, delta);
    }

    @Override
    public void onClose() {
        if (selectAllCheckbox.selected()) {
            filterPlatformIds.clear();
        }
        int displayPage = 0;
        try {
            displayPage = Math.max(0, Integer.parseInt(displayPageInput.getValue()) - 1);
        } catch (Exception e) {
            e.printStackTrace();
        }
        sendConfigToServer(filterPlatformIds, displayPage, useRealTime, onlyFirstLastTrain);
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void openPlatformSelector() {
        final Station station = RailwayData.getStation(ClientData.STATIONS, ClientData.DATA_CACHE, blockPos);
        if (station != null) {
            final List<mtr.data.NameColorDataBase> platformsForList = new ArrayList<>();
            final List<Platform> platforms = new ArrayList<>(ClientData.DATA_CACHE.requestStationIdToPlatforms(station.id).values());
            Collections.sort(platforms);
            platforms.stream().map(platform -> new DataConverter(platform.id, platform.name + " " + IGui.mergeStations(ClientData.DATA_CACHE.requestPlatformIdToRoutes(platform.id).stream().map(route -> route.stationDetails.get(route.stationDetails.size() - 1).stationName).collect(Collectors.toList())), 0)).forEach(platformsForList::add);
            if (selectAllCheckbox.selected()) {
                filterPlatformIds.clear();
            }
            final Minecraft minecraft = Minecraft.getInstance();
            UtilitiesClient.setScreen(minecraft, new DashboardListSelectorScreen(() -> {
                UtilitiesClient.setScreen(minecraft, PidsBjConfigScreen.this);
                selectAllCheckbox.setChecked(filterPlatformIds.isEmpty());
            }, platformsForList, filterPlatformIds, false, false));
        }
    }

    private void openCategorySelector() {
        final BlockEntity blockEntity = Minecraft.getInstance().level.getBlockEntity(blockPos);
        if (blockEntity instanceof BlockPidsBj.TileEntityBlockPidsBj pidsEntity) {
            minecraft.setScreen(new CategorySelectorScreen(pidsEntity, this));
        }
    }

    private void sendConfigToServer(Set<Long> platformIds, int displayPage, boolean useRealTime, boolean onlyFirstLastTrain) {
        final net.minecraft.world.level.Level level = net.minecraft.client.Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        final net.minecraft.world.level.block.entity.BlockEntity blockEntity = level.getBlockEntity(blockPos);
        if (!(blockEntity instanceof younin.use.block.BlockPidsBj.TileEntityBlockPidsBj entity)) {
            return;
        }

        // messages[0] 里带首末班/实时开关的隐藏标记，走 MTR 的 PIDS 配置包即可存到服务端
        final String[] messages = entity.messagesWithFlags();
        final boolean[] hideArrival = new boolean[entity.getMaxArrivals()];
        for (int i = 0; i < hideArrival.length; i++) {
            hideArrival[i] = entity.getHideArrival(i);
        }

        // 先写本机方块实体：单人/客户端立刻生效，不用等一个 tick 的回包
        entity.setData(messages, hideArrival, platformIds, displayPage, useRealTime, onlyFirstLastTrain);
        younin.use.render.RenderPidsBj.setFirstLastMode(blockPos, onlyFirstLastTrain);
        entity.setChanged();

        // 再同步到服务端：只有服务端知道站台，PIDS 才会收到该站的到站/时刻表数据
        mtr.packet.PacketTrainDataGuiClient.sendPIDSConfigC2S(blockPos, blockPos, messages, hideArrival, platformIds, displayPage);
    }
}
