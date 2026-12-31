package younin.use.screen;

import mtr.client.ClientData;
import mtr.data.DataConverter;
import mtr.data.IGui;
import mtr.data.NameColorDataBase;
import mtr.data.Platform;
import mtr.data.Route;
import mtr.mappings.ScreenMapper;
import mtr.mappings.Text;
import mtr.mappings.UtilitiesClient;
import mtr.screen.DashboardList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.core.BlockPos;
import younin.use.packet.UsePackets;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** 站名牌选站台：用 MTR 的 DashboardList 列出全部站台（站名 · 线路名 + 线路色块）。 */
public class StationNameSelectScreen extends ScreenMapper implements IGui {

    private static final int LIST_TOP_OFFSET = SQUARE_SIZE + TEXT_FIELD_PADDING;

    private final BlockPos pos;
    private final List<NameColorDataBase> platforms = new ArrayList<>();
    private final DashboardList list;
    private String search = "";
    private int hoverRow = -1;

    public StationNameSelectScreen(BlockPos pos) {
        super(Text.translatable("gui.use.station_name.select_platform"));
        this.pos = pos;
        if (ClientData.PLATFORMS != null) {
            for (final Platform platform : ClientData.PLATFORMS) {
                if (platform == null) {
                    continue;
                }
                final String name = cn(platform.name);
                String routeName = "";
                int color = 0x888888;
                if (ClientData.ROUTES != null) {
                    for (final Route route : ClientData.ROUTES) {
                        if (route != null && !route.isHidden && route.containsPlatformId(platform.id)) {
                            routeName = " · " + cn(route.name);
                            color = route.color;
                            break;
                        }
                    }
                }
                platforms.add(new DataConverter(platform.id, name + routeName, color));
            }
        }
        Collections.sort(platforms);
        list = new DashboardList(null, null, null, null, this::onAdd, null,
                () -> platforms, () -> search, text -> search = text);
    }

    private static String cn(String raw) {
        if (raw == null) {
            return "";
        }
        final int bar = raw.indexOf("||");
        if (bar >= 0) {
            return raw.substring(0, bar);
        }
        final int single = raw.indexOf('|');
        return single >= 0 ? raw.substring(0, single) : raw;
    }

    @Override
    protected void init() {
        super.init();
        list.x = (width - PANEL_WIDTH) / 2;
        list.y = SQUARE_SIZE * 2;
        list.width = PANEL_WIDTH;
        list.height = height - SQUARE_SIZE * 5;
        list.init(this::addDrawableChild);
        list.setData(platforms, false, false, false, false, true, false);

        addRenderableWidget(Button.builder(Text.translatable("gui.use.station_name.clear"),
                        button -> pick(0L))
                .bounds((width - PANEL_WIDTH) / 2, height - SQUARE_SIZE * 2, PANEL_WIDTH, SQUARE_SIZE).build());
    }

    private void onAdd(NameColorDataBase data, int index) {
        if (data != null) {
            pick(data.id);
        }
    }

    private void pick(long platformId) {
        UsePackets.sendStationNamePlatform(pos, platformId);
        UtilitiesClient.setScreen(Minecraft.getInstance(), null);
    }

    @Override
    public void tick() {
        list.tick();
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float delta) {
        renderBackground(guiGraphics);
        guiGraphics.drawCenteredString(font, Text.translatable("gui.use.station_name.select_platform"),
                width / 2, TEXT_PADDING, ARGB_WHITE);
        list.render(guiGraphics, font);
        if (platforms.isEmpty()) {
            guiGraphics.drawString(font, Text.translatable("gui.use.station_name.no_platforms").getString(),
                    list.x + TEXT_PADDING, list.y + LIST_TOP_OFFSET, ARGB_WHITE, false);
        }
        super.render(guiGraphics, mouseX, mouseY, delta);
    }

    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        list.mouseMoved(mouseX, mouseY);
        final int top = list.y + LIST_TOP_OFFSET;
        hoverRow = mouseX >= list.x && mouseX < list.x + list.width
                && mouseY >= top && mouseY < list.y + list.height
                ? (int) ((mouseY - top) / SQUARE_SIZE) : -1;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        list.mouseScrolled(mouseX, mouseY, amount);
        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        if (button == 0 && hoverRow >= 0) {
            final int index = list.getHoverItemIndex();
            if (index >= 0 && index < platforms.size()) {
                pick(platforms.get(index).id);
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
