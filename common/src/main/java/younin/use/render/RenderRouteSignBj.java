package younin.use.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import mtr.block.BlockRouteSignBase;

import mtr.block.BlockStationNameBase;
import mtr.client.ClientData;
import mtr.client.IDrawing;
import mtr.data.IGui;
import mtr.data.Platform;
import mtr.data.RailwayData;
import mtr.data.Route;
import mtr.data.Station;
import mtr.mappings.BlockEntityRendererMapper;
import mtr.mappings.UtilitiesClient;
import mtr.render.MoreRenderLayers;
import mtr.render.RenderTrains;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import younin.use.client.RouteSignCanvas;
import younin.use.client.RouteSignTextures;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 北京路线牌渲染器：坐标/UV 完全照抄 MTR 原版 {@code RenderRouteSign}（双格上下半接缝一致），
 * 只把两张贴图换成按参3版式自绘的结果。
 *
 * <p>数据全部来自 MTR 客户端缓存：站台 id（刷子配置）→ 线路 / 站序 / 换乘 / 终点。</p>
 */
public class RenderRouteSignBj extends BlockEntityRendererMapper<mtr.block.BlockRouteSignBase.TileEntityRouteSignBase> implements IGui {

    // 与 MTR RenderRouteSign 完全一致的牌面几何
    private static final float SIDE = 2.5F / 16;
    private static final float BOTTOM = 10.5F / 16;
    private static final float MIDDLE = 13F / 16;
    private static final float TOP = 15.5F / 16;
    /**
     * 双格路线牌由 UPPER/LOWER 两个方块实体各渲染一次，地图必须按 UV 切成两段：
     * UPPER 画纹理上部（占地图世界高度的 0.8125/1.15625），LOWER 画下部，
     * 两段在世界空间首尾相接不重叠。否则两半各画整张地图 → 内容摞在一起。
     */
    private static final float TEXTURE_BREAK = MIDDLE / (MIDDLE - BOTTOM + 1);
    /**
     * 牌面局部坐标系中的绘制深度（与 MTR RenderRouteSign 一致：0.43125）。
     * 牌面模型正面在局部 z=0.434375（14.95/16），绘制平面必须更小才在模型前方，
     * 否则会被金属背板整面遮住，表现就是「只有模型、没有任何贴图」。
     */
    private static final float DRAW_Z = 0.43125F;

    public RenderRouteSignBj(BlockEntityRendererProvider.Context context) {
        super(context.getBlockEntityRenderDispatcher());
    }

    @Override
    public void render(mtr.block.BlockRouteSignBase.TileEntityRouteSignBase entity, float tickDelta, PoseStack matrices,
                       MultiBufferSource vertexConsumers, int light, int overlay) {
        final BlockGetter world = entity.getLevel();
        if (world == null) {
            return;
        }
        final BlockPos pos = entity.getBlockPos();
        final BlockState state = world.getBlockState(pos);
        final Direction facing = mtr.block.IBlock.getStatePropertySafe(state, BlockStationNameBase.FACING);
        // 只按距离剔除：传 null 方向等于关闭 MTR 的牌面背面剔除，避免朝向语义取反时
        // 把正面误剔掉；牌面本身已被模型背板遮挡背面，无需额外剔除。
        if (RenderTrains.shouldNotRender(pos, RenderTrains.maxTrainRenderDistance, null)) {
            return;
        }

        // 站台：优先用 BE 里刷子选中的 platformId；未选（0）或选中站台找不到线路时，
        // 回退到方块所在站台——牌挂墙上时位置查找可能为空，故两者都试。
        final long selectedId = entity.getPlatformId();
        Platform platform = selectedId == 0 ? null : ClientData.DATA_CACHE.platformIdMap.get(selectedId);
        Station station = platform == null ? null : ClientData.DATA_CACHE.platformIdToStation.get(selectedId);

        final Station stationAtPos = RailwayData.getStation(ClientData.STATIONS, ClientData.DATA_CACHE, pos);
        final Map<Long, Platform> platformsAtPos = stationAtPos == null ? null
                : ClientData.DATA_CACHE.requestStationIdToPlatforms(stationAtPos.id);

        // 找线路：先试选中的站台，再试方块所在站台的每个站台
        Route route = findRoute(platform);
        if (route == null && platformsAtPos != null) {
            for (final Map.Entry<Long, Platform> entry : platformsAtPos.entrySet()) {
                route = findRoute(entry.getValue());
                if (route != null) {
                    platform = entry.getValue();
                    station = stationAtPos;
                    break;
                }
            }
        }
        if (route == null && stationAtPos != null) {
            station = stationAtPos;
        }
        if (platform == null || station == null || route == null || route.platformIds.isEmpty()) {
            return;
        }

        int currentIndex = route.getPlatformIdIndex(platform.id);
        if (currentIndex < 0) {
            // 站台不在该线路上（选的站台与线路不匹配）→ 用方块所在站台的第一个匹配站台
            currentIndex = 0;
            for (int i = 0; i < route.platformIds.size(); i++) {
                final Station s = ClientData.DATA_CACHE.platformIdToStation.get(route.platformIds.get(i).platformId);
                if (s != null && s.id == station.id) {
                    currentIndex = i;
                    break;
                }
            }
        }

        // 方向：ARROW_DIRECTION bit0=左、bit1=右；刷子点上半格 cycle 0→1→2→3，
        // 依次是「无箭头 / 左箭头 / 右箭头 / 左右双箭头」，由画布按位绘制。
        final int arrowDirection = mtr.block.IBlock.getStatePropertySafe(state, BlockRouteSignBase.ARROW_DIRECTION);
        final boolean hasLeft = (arrowDirection & 0b01) > 0;
        final boolean forward = !hasLeft;

        final RouteSignCanvas.LineInfo line = toLineInfo(route);
        final List<RouteSignCanvas.Stop> stops = buildStops(route, currentIndex, forward);
        if (stops.isEmpty()) {
            return;
        }
        // 终点取线路在行进方向的真正终端站，不能用窗口首站：
        // 线路被截窗后窗口首站只是中间站（曾把「荃湾」当成终点），与 MTR 线路详情对不上。
        final Station terminal = terminalStation(route, forward);
        final String destCn;
        final String destEn;
        if (terminal != null) {
            final String[] dn = splitName(terminal.name);
            destCn = dn[0];
            destEn = dn.length > 1 ? dn[1] : "";
        } else {
            destCn = stops.get(0).cn();
            destEn = stops.get(0).en();
        }

        final boolean isTop = mtr.block.IBlock.getStatePropertySafe(state, mtr.block.IBlock.HALF) == DoubleBlockHalf.UPPER;
        matrices.pushPose();
        matrices.translate(0.5, 0, 0.5);
        UtilitiesClient.rotateYDegrees(matrices, -facing.toYRot());
        matrices.translate(-0.5, 0, DRAW_Z);

        // 方向条（上半格）
        final VertexConsumer headerVc = vertexConsumers.getBuffer(MoreRenderLayers.getExterior(
                RouteSignTextures.header(platform.id, destCn, destEn, line, arrowDirection)));
        IDrawing.drawTexture(matrices, headerVc, 1 - SIDE, TOP + (isTop ? 0 : 1), 0,
                SIDE, MIDDLE + (isTop ? 0 : 1), 0, 0, 0, 1, 1, facing.getOpposite(), -1, light);

        // 线路图：竖版纹理（站点沿 y 轴），用两点式直贴避免原版四点式的 90° 旋转。
        // 关键：双格牌的 UPPER/LOWER 两个实体都会渲染，几何在世界空间会重叠于
        // y∈[1, MIDDLE+1]。必须按 TEXTURE_BREAK 把纹理切成上下两段——
        // UPPER 画纹理 v∈[0, TEXTURE_BREAK]、几何 y∈[0, MIDDLE]；
        // LOWER 画纹理 v∈[TEXTURE_BREAK, 1]、几何 y∈[BOTTOM, 1]。
        // 两段在世界空间首尾相接不重叠，拼成完整地图；否则两半各画整张图就会摞在一起。
        final VertexConsumer mapVc = vertexConsumers.getBuffer(MoreRenderLayers.getExterior(
                RouteSignTextures.map(platform.id, stops, line)));
        final float mx1 = 1 - SIDE;
        final float mx2 = SIDE;
        if (isTop) {
            IDrawing.drawTexture(matrices, mapVc, mx1, MIDDLE, 0, mx2, 0, 0,
                    0, 0, 1, TEXTURE_BREAK, facing.getOpposite(), -1, light);
        } else {
            IDrawing.drawTexture(matrices, mapVc, mx1, 1, 0, mx2, BOTTOM, 0,
                    0, TEXTURE_BREAK, 1, 1, facing.getOpposite(), -1, light);
        }

        matrices.popPose();
    }

    /**
     * 按牌面显示方向排列站点（牌面上方 = 行进方向前方，终点在顶；下方 = 已驶过段）。
     *
     * <p>线路不超过 8 站时整条线路全部显示，与 MTR 线路详情站表一一对应；
     * 超过 8 站才以当前站为中心截 8 站窗口。此前无论线路长短都固定取
     * center-3..center+5，6 站线路在当前站靠后时会丢掉前两站，表现为牌面
     * 少站、终点错成中间站。</p>
     */
    private static List<RouteSignCanvas.Stop> buildStops(Route route, int currentIndex, boolean forward) {
        final List<Route.RoutePlatform> platforms = route.platformIds;
        final List<Integer> order = new ArrayList<>();
        if (forward) {
            for (int i = 0; i < platforms.size(); i++) {
                order.add(i);
            }
        } else {
            for (int i = platforms.size() - 1; i >= 0; i--) {
                order.add(i);
            }
        }
        int center = order.indexOf(currentIndex);
        if (center < 0) {
            center = Math.min(3, order.size() - 1);
        }
        final int maxStops = 8;
        final int from;
        final int to;
        if (order.size() <= maxStops) {
            from = 0;
            to = order.size();
        } else {
            from = Math.max(0, Math.min(center - 3, order.size() - maxStops));
            to = from + maxStops;
        }

        final String[] routeParts = route.name == null ? new String[]{""} : route.name.split("\\|", 2);
        final String routeRaw = routeParts.length > 0 ? routeParts[0] : "";
        final String routeNumber = routeRaw.replaceAll("[^0-9A-Za-z]", "");

        final List<RouteSignCanvas.Stop> result = new ArrayList<>();
        long lastStationId = -1;
        for (int i = from; i < to; i++) {
            final int index = order.get(i);
            final long platformId = platforms.get(index).platformId;
            final Station station = ClientData.DATA_CACHE.platformIdToStation.get(platformId);
            if (station == null) {
                continue;
            }
            // 同一车站在线路上可能有多个平台（上下行/岛式两侧），窗口会把它们
            // 连续加入，表现为牌面连续两站同名（用户反馈「港滨科创园」重复/重叠）。
            // 连续同名站只保留一个；若后来者才是当前站，则替换前一个以保住高亮标记。
            if (!result.isEmpty() && lastStationId == station.id) {
                if (index == currentIndex) {
                    result.remove(result.size() - 1);
                } else {
                    continue;
                }
            }
            final String[] name = splitName(station.name);
            final List<String> transferCn = new ArrayList<>();
            final List<String> transferEn = new ArrayList<>();
            final List<Integer> transferColor = new ArrayList<>();
            final Map<Integer, mtr.client.ClientCache.ColorNameTuple> routesAtStation =
                    ClientData.DATA_CACHE.stationIdToRoutes.get(station.id);
            if (routesAtStation != null) {
                for (final mtr.client.ClientCache.ColorNameTuple tuple : routesAtStation.values()) {
                    if (tuple == null || tuple.name == null) {
                        continue;
                    }
                    // 排除本线路自身：MTR 的 route.color 可能带 alpha 高字节，
                    // ColorNameTuple.color 是纯 RGB，只比较低 24 位；同时比对线路名与
                    // 线路编号，避免「换乘 X 号线」显示自己。
                    if ((tuple.color & 0x00FFFFFF) == (route.color & 0x00FFFFFF)) {
                        continue;
                    }
                    final String[] selfParts = tuple.name.split("\\|", 2);
                    final String selfRaw = selfParts.length > 0 ? selfParts[0] : "";
                    final String selfNumber = selfRaw.replaceAll("[^0-9A-Za-z]", "");
                    if (tuple.name.equals(route.name) || selfRaw.equals(routeRaw)) {
                        continue;
                    }
                    if (!routeNumber.isEmpty() && routeNumber.equals(selfNumber)) {
                        continue;
                    }
                    // 显示名：纯编号命名（「1」「1号线」）统一成「N号线」；
                    // 非编号名称（「未命名」等）原样显示，不能硬拼「号线」变成「未命名号线」。
                    final String cn = selfNumber.isEmpty() || selfRaw.length() != selfNumber.length()
                            ? selfRaw : selfNumber + "号线";
                    final String en = selfParts.length > 1 && !selfParts[1].isEmpty()
                            ? selfParts[1] : (selfNumber.isEmpty() ? "" : "Line " + selfNumber);
                    if (!transferCn.contains(cn)) {
                        transferCn.add(cn);
                        transferEn.add(en);
                        // 换乘圆标按被换乘线路的颜色染色，避免所有圆标都染成本线红色
                        // 而被误认为「换乘自己」。
                        transferColor.add(tuple.color & 0x00FFFFFF);
                    }
                }
            }
            result.add(new RouteSignCanvas.Stop(name[0], name.length > 1 ? name[1] : "",
                    transferCn, transferEn, transferColor, index == currentIndex));
            lastStationId = station.id;
        }
        return result;
    }

    /** 行进方向的终点站：牌面方向 forward 时终点在牌面顶部（线路序首站），反向时取线路末站。 */
    private static Station terminalStation(Route route, boolean forward) {
        if (route.platformIds.isEmpty()) {
            return null;
        }
        final long platformId = forward
                ? route.platformIds.get(0).platformId
                : route.platformIds.get(route.platformIds.size() - 1).platformId;
        return ClientData.DATA_CACHE.platformIdToStation.get(platformId);
    }

    /** 找经过该站台的第一条可见线路。 */
    private static Route findRoute(Platform platform) {
        if (platform == null) {
            return null;
        }
        for (final Route candidate : ClientData.ROUTES) {
            if (candidate != null && !candidate.isHidden && candidate.containsPlatformId(platform.id)) {
                return candidate;
            }
        }
        return null;
    }

    private static RouteSignCanvas.LineInfo toLineInfo(Route route) {
        final String[] parts = route.name.split("\\|");
        final String raw = parts.length > 0 ? parts[0] : "";
        final String number = raw.replaceAll("[^0-9A-Za-z]", "");
        final String suffix = raw.replaceAll("[0-9A-Za-z]", "");
        final String latin = parts.length > 1 ? parts[1] : ("Line " + number);
        return new RouteSignCanvas.LineInfo(number, suffix.isEmpty() ? "号线" : suffix, latin, route.color);
    }

    private static String[] splitName(String name) {
        return name == null ? new String[]{"", ""} : name.split("\\|", 2);
    }

    @Override
    public boolean shouldRenderOffScreen(mtr.block.BlockRouteSignBase.TileEntityRouteSignBase blockEntity) {
        return true;
    }
}
