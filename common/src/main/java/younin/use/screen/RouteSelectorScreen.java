package younin.use.screen;

import mtr.client.ClientData;
import mtr.data.IGui;
import mtr.data.NameColorDataBase;
import mtr.data.Route;
import mtr.mappings.ScreenMapper;
import mtr.mappings.Text;
import mtr.mappings.UtilitiesClient;
import mtr.screen.DashboardList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.LongConsumer;

/**
 * 线路选择：直接用 MTR 的 {@link DashboardList} 渲染列表——搜索框、翻页、线路色块、
 * 站名省略号缩放全部是 MTR 自己的实现，外观与仪表盘完全一致。
 *
 * <p>MTR 的列表本体没有行点击回调，选中只能「悬停某行 → 点行右侧的 + 图标」，
 * 而且那排图标还受 {@code ClientData.hasPermission()} 限制（无权限时根本不出现）。
 * 所以这里保留它的原生交互，另外补一层点击行即选中，两条路都能用。</p>
 */
public class RouteSelectorScreen extends ScreenMapper implements IGui {

    /** 列表内部第一行相对 list.y 的偏移，与 DashboardList.TOP_OFFSET 一致。 */
    private static final int LIST_TOP_OFFSET = SQUARE_SIZE + TEXT_FIELD_PADDING;

    private final ScreenMapper previousScreen;
    private final LongConsumer onPick;
    private final long selectedRouteId;
    /** 非空时只列出经过这些站台（本站全部站台）的线路；null = 不过滤（列全部线路）。 */
    private final java.util.function.Predicate<mtr.data.Route> routeFilter;
    private final List<NameColorDataBase> routes = new ArrayList<>();
    private final DashboardList list;

    private String search = "";
    /** 当前鼠标命中的行号（相对可见区），-1 表示不在行上。 */
    private int hoverRow = -1;

    public RouteSelectorScreen(ScreenMapper previousScreen, long selectedRouteId, LongConsumer onPick) {
        this(previousScreen, selectedRouteId, onPick, null);
    }

    public RouteSelectorScreen(ScreenMapper previousScreen, long selectedRouteId, LongConsumer onPick,
                               java.util.function.Predicate<mtr.data.Route> routeFilter) {
        super(Text.translatable("gui.use.timetable.select_route"));
        this.previousScreen = previousScreen;
        this.onPick = onPick;
        this.selectedRouteId = selectedRouteId;
        this.routeFilter = routeFilter;
        if (ClientData.ROUTES != null) {
            for (final Route route : ClientData.ROUTES) {
                if (route != null && (routeFilter == null || routeFilter.test(route))) {
                    routes.add(route);
                }
            }
        }
        Collections.sort(routes);

        // onAdd = 悬停行右侧的「+」图标；hasAdd 在 setData 时打开（有权限才会显示）
        list = new DashboardList(null, null, null, null, this::onAdd, null,
                () -> routes, () -> search, text -> search = text);
    }

    @Override
    protected void init() {
        super.init();
        list.x = (width - PANEL_WIDTH) / 2;
        list.y = SQUARE_SIZE * 2;
        list.width = PANEL_WIDTH;
        list.height = height - SQUARE_SIZE * 5;
        list.init(this::addDrawableChild);
        // hasAdd = true：有 MTR 权限时悬停某行会出现 MTR 原生的「+」，点它也能选中
        list.setData(routes, false, false, false, false, true, false);

        addRenderableWidget(Button.builder(Text.translatable("gui.use.timetable.route_auto"),
                        button -> pick(0L))
                .bounds((width - PANEL_WIDTH) / 2, height - SQUARE_SIZE * 2, PANEL_WIDTH, SQUARE_SIZE).build());
    }

    /** MTR 原生「+」图标回调。 */
    private void onAdd(NameColorDataBase data, int index) {
        if (data != null) {
            pick(data.id);
        }
    }

    private void pick(long routeId) {
        onPick.accept(routeId);
        UtilitiesClient.setScreen(Minecraft.getInstance(), previousScreen);
    }

    @Override
    public void tick() {
        list.tick();
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float delta) {
        renderBackground(guiGraphics);
        guiGraphics.drawCenteredString(font, Text.translatable("gui.use.timetable.select_route"),
                width / 2, TEXT_PADDING, ARGB_WHITE);
        list.render(guiGraphics, font);
        if (routes.isEmpty()) {
            guiGraphics.drawString(font, Text.translatable("gui.use.timetable.no_routes").getString(),
                    list.x + TEXT_PADDING, list.y + LIST_TOP_OFFSET, ARGB_WHITE, false);
        }
        final String current = currentRouteName();
        if (current != null) {
            guiGraphics.drawString(font, Text.translatable("gui.use.timetable.current_route", current).getString(),
                    list.x, height - SQUARE_SIZE * 2 - 11, ARGB_WHITE, false);
        }
        super.render(guiGraphics, mouseX, mouseY, delta);
    }

    /** 当前已选线路名（取「|」前的部分并尝试翻译）；未指定线路返回 null。 */
    private String currentRouteName() {
        if (selectedRouteId == 0L) {
            return null;
        }
        for (final NameColorDataBase data : routes) {
            if (data.id != selectedRouteId) {
                continue;
            }
            String raw = data.name == null ? "" : data.name;
            final int bar = raw.indexOf('|');
            if (bar >= 0) {
                raw = raw.substring(0, bar);
            }
            final String text = Text.translatable(raw).getString();
            return text == null || text.isEmpty() ? raw : text;
        }
        return null;
    }

    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        list.mouseMoved(mouseX, mouseY);
        // 自己记一份命中行：MTR 的 hoverIndex 会在鼠标移出后残留，点击时不能直接信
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
        // 先交给 MTR 的原生控件：搜索框、翻页箭头、悬停行的「+」
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        if (button == 0 && hoverRow >= 0) {
            final int index = list.getHoverItemIndex();
            if (index >= 0 && index < routes.size()) {
                // MTR 的列表没有行点击回调，这里补上：点行即选中
                pick(routes.get(index).id);
                return true;
            }
        }
        return false;
    }

    @Override
    public void onClose() {
        // 顺序要紧：Screen.onClose() 会把当前界面置空，必须先调它再切回上一级
        super.onClose();
        UtilitiesClient.setScreen(Minecraft.getInstance(), previousScreen);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
