package younin.use.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import mtr.client.ClientData;
import mtr.data.RailwayData;
import mtr.data.Route;
import mtr.data.Station;
import younin.use.screen.EntranceExitScreen;
import younin.use.screen.PidsBjConfigScreen;
import younin.use.screen.RailwaySignWallBjDoubleScreen;
import younin.use.screen.RailwaySignWallBjScreen;
import younin.use.screen.StationNameSelector;
import younin.use.screen.TimetableConfigScreen;

import org.jetbrains.annotations.Nullable;

/**
 * 客户端专用钩子：公共代码（方块 use 等）只允许调用本类，绝不能在方法体里直接
 * 出现 {@code Minecraft}/{@code Screen} 等客户端类型。
 *
 * <p>原因：服务端类校验时会把方法栈帧里出现的类型做赋值兼容检查，
 * {@code setScreen(Screen)} 之类的调用会迫使 JVM 加载 {@code class_437}（Screen），
 * 而服务端 jar 里没有客户端类，直接 {@code NoClassDefFoundError} 崩服。
 * 本类自身只在客户端分支里被首次调用，服务端永远不会加载它。</p>
 */
public final class UseClientHooks {

    private UseClientHooks() {
    }

    /** PIDS（北京）：刷子右键打开配置界面。 */
    public static void openPidsConfig(BlockPos dataPos) {
        Minecraft.getInstance().setScreen(new PidsBjConfigScreen(dataPos));
    }

    /** 列车时刻表（北京）：刷子右键打开配置界面。 */
    public static void openTimetableConfig(BlockPos pos) {
        Minecraft.getInstance().setScreen(new TimetableConfigScreen(pos));
    }

    /** 出入口站牌（北京）：刷子右键打开出口编号编辑界面。 */
    public static void openEntranceExit(BlockPos pos, String exit) {
        Minecraft.getInstance().setScreen(new EntranceExitScreen(pos, exit));
    }

    /** 站名牌（北京、22号线）：刷子右键打开 MTR 原生站台选择器。 */
    public static void openStationNameSelector(BlockPos pos, long platformId) {
        StationNameSelector.open(pos, platformId);
    }

    /** 指示牌（北京、靠墙）/（双层）：刷子右键打开标牌配置界面。 */
    public static void openRailwaySignWallBj(BlockPos pos, boolean doubleSided) {
        Minecraft.getInstance().setScreen(doubleSided
                ? new RailwaySignWallBjDoubleScreen(pos) : new RailwaySignWallBjScreen(pos));
    }

    /** 时刻表：取方块位置最近的站台（原 BlockTimetableBj.nearestStation，仅客户端使用）。 */
    @Nullable
    public static Station nearestStation(BlockPos pos) {
        if (ClientData.STATIONS == null || ClientData.DATA_CACHE == null) {
            return null;
        }
        return RailwayData.getStation(ClientData.STATIONS, ClientData.DATA_CACHE, pos);
    }

    /** 时刻表：自动线路（最近站台经过的第一条线路）。 */
    @Nullable
    public static Route autoRoute(BlockPos pos) {
        final Station station = nearestStation(pos);
        if (station == null || ClientData.DATA_CACHE == null) {
            return null;
        }
        final var routes = ClientData.DATA_CACHE.stationIdToRoutes.get(station.id);
        if (routes == null || routes.isEmpty()) {
            return null;
        }
        final long firstId = routes.keySet().iterator().next();
        for (final Route route : ClientData.ROUTES) {
            if (route.id == firstId) {
                return route;
            }
        }
        return null;
    }
}
