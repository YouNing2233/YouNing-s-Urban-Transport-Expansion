package younin.use.screen;

import mtr.client.ClientData;
import mtr.client.IDrawing;
import mtr.data.IGui;
import mtr.data.NameColorDataBase;
import mtr.data.Route;
import mtr.mappings.ScreenMapper;
import mtr.mappings.Text;
import mtr.mappings.UtilitiesClient;
import net.minecraft.client.Minecraft;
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

/** 列车时刻表配置：选一条线路，或自动检测最近站台线路。 */
public class TimetableConfigScreen extends ScreenMapper implements IGui {

    private final BlockPos blockPos;
    private final WidgetBetterCheckbox autoCheckbox;
    private final Button routeButton;
    private long selectedRouteId = 0L;

    public TimetableConfigScreen(BlockPos blockPos) {
        super(Text.literal(""));
        this.blockPos = blockPos;
        final BlockEntity be = Minecraft.getInstance().level == null ? null : Minecraft.getInstance().level.getBlockEntity(blockPos);
        if (be instanceof BlockTimetableBj.Tile tile) {
            selectedRouteId = tile.getRouteId();
        }
        autoCheckbox = new WidgetBetterCheckbox(0, 0, 0, 0,
                Text.translatable("gui.mtr.automatically_detect_nearby_platform"), selected -> {
                    if (selected) {
                        selectedRouteId = 0L;
                    }
                });
        routeButton = Button.builder(Text.translatable("gui.use.timetable.select_route"), button -> openRouteSelector())
                .size(PANEL_WIDTH, SQUARE_SIZE).build();
    }

    @Override
    protected void init() {
        super.init();
        autoCheckbox.setChecked(selectedRouteId == 0L);
        IDrawing.setPositionAndWidth(autoCheckbox, SQUARE_SIZE, SQUARE_SIZE, PANEL_WIDTH);
        addRenderableWidget(autoCheckbox);
        routeButton.setPosition(SQUARE_SIZE, SQUARE_SIZE * 2);
        addRenderableWidget(routeButton);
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

    @Override
    public void onClose() {
        UsePackets.sendTimetableRoute(blockPos, selectedRouteId);
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
