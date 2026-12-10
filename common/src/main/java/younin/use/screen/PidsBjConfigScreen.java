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
    private int displayPage;
    private final int filteredAdsCount;
    /** {@link #init()} 会在从子界面返回时被再次调用，页码输入框只在第一次初始化时填值。 */
    private boolean pageInputInitialised;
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

        if (!pageInputInitialised) {
            displayPageInput.setValue(String.valueOf(displayPage + 1));
            pageInputInitialised = true;
        }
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
        this.displayPage = displayPage;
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
        final Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }
        final long[] ids = new long[platformIds.size()];
        int i = 0;
        for (long id : platformIds) {
            ids[i++] = id;
        }
        String[] messages = new String[0];
        boolean[] hideArrival = new boolean[0];
        long[] categoryIds = new long[0];
        int categoryIndex = 0;
        int advertisementIndex = 0;
        final BlockEntity be = minecraft.level.getBlockEntity(blockPos);
        if (be instanceof BlockPidsBj.TileEntityBlockPidsBj tile) {
            // 广告选择由子界面直接写回方块实体，这里必须以方块实体为准，不能用界面里的旧快照
            final BlockPidsBj.LongAdderList categories = tile.getCategories();
            categoryIds = new long[categories.size()];
            for (int j = 0; j < categoryIds.length; j++) {
                categoryIds[j] = categories.getLong(j);
            }
            categoryIndex = tile.getCategoryIndex();
            advertisementIndex = tile.getAdvertisementIndex();
            messages = tile.messagesWithFlags(useRealTime, onlyFirstLastTrain, categories, categoryIndex, advertisementIndex);
            hideArrival = new boolean[messages.length];
            // 客户端先落一份：界面一关就是新配置，随后服务端回包再校准
            tile.applyConfig(messages, hideArrival, platformIds, displayPage, useRealTime, onlyFirstLastTrain,
                    categoryIds, categoryIndex, advertisementIndex, false);
        }
        // 服务端落值 + 回包给同维度所有玩家（含自己），不再依赖 blockChanged 重发 NBT
        younin.use.packet.UsePackets.sendPidsConfig(blockPos, messages, hideArrival, ids, displayPage,
                useRealTime, onlyFirstLastTrain, categoryIds, categoryIndex, advertisementIndex);
    }
}
