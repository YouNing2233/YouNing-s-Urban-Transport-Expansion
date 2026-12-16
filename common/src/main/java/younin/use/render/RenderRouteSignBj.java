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
import java.util.HashSet;
import java.util.Set;
import java.util.Collections;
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
    private static final float TEXTURE_BREAK = MIDDLE / (MIDDLE - BOTTOM + 1);
    private static final Set<String> DIAG = new HashSet<>();

    private static void diag(BlockPos pos, String stage, Object... args) {
        if (DIAG.add(pos + "|" + stage)) {
            younin.use.Use.LOGGER.warn("[USE] route-sign stage={} pos={} " +
                    String.join(" ", java.util.Arrays.stream(args).map(a -> String.valueOf(a)).toArray(String[]::new)),
                    stage, pos);
        }
    }

    public RenderRouteSignBj(BlockEntityRendererProvider.Context context) {
        super(context.getBlockEntityRenderDispatcher());
    }

    @Override
    public void render(mtr.block.BlockRouteSignBase.TileEntityRouteSignBase entity, float tickDelta, PoseStack matrices,
                       MultiBufferSource vertexConsumers, int light, int overlay) {
        final BlockGetter world = entity.getLevel();
        diag(entity.getBlockPos(), "0-called be=" + entity.getClass().getSimpleName());
        if (world == null) {
            diag(entity.getBlockPos(), "1-no-world");
            return;
        }
        final BlockPos pos = entity.getBlockPos();
        final BlockState state = world.getBlockState(pos);
        final Direction facing = mtr.block.IBlock.getStatePropertySafe(state, BlockStationNameBase.FACING);
        // 不做 MTR 的背面剔除：其朝向判定依赖牌面朝向语义，取错会把正面当背面剔除，
        // 表现就是只剩模型黑条白底。改为只按距离剔除（去掉方向参数）。
        if (RenderTrains.shouldNotRender(pos, RenderTrains.maxTrainRenderDistance, null)) {
            diag(pos, "2-culled-by-distance");
            return;
        }
        diag(pos, "3-pass-cull facing=" + facing + " state=" + state);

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
        diag(pos, "4-platform selected=" + selectedId + " platform=" + (platform != null)
                + " station=" + (station != null));
        if (platform == null || station == null || route == null || route.platformIds.isEmpty()) {
            diag(pos, "5-route-fail route=null");
            return;
        }
        diag(pos, "5-route route=" + route.name);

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
        diag(pos, "6-stops n=" + stops.size() + " arrow=" + arrowDirection);
        if (stops.isEmpty()) {
            return;
        }
        final RouteSignCanvas.Stop first = stops.get(0);
        final String destCn = first.cn();
        final String destEn = first.en();

        final boolean isTop = mtr.block.IBlock.getStatePropertySafe(state, mtr.block.IBlock.HALF) == DoubleBlockHalf.UPPER;
        matrices.pushPose();
        matrices.translate(0.5, 0, 0.5);
        UtilitiesClient.rotateYDegrees(matrices, -facing.toYRot());
        matrices.translate(-0.5, 0, 0.4375 - SMALL_OFFSET * 2);

        // 方向条（上半格）
        final VertexConsumer headerVc = vertexConsumers.getBuffer(MoreRenderLayers.getExterior(
                RouteSignTextures.header(destCn, destEn, line, arrowDirection)));
        IDrawing.drawTexture(matrices, headerVc, 1 - SIDE, TOP + (isTop ? 0 : 1), 0,
                SIDE, MIDDLE + (isTop ? 0 : 1), 0, 0, 0, 1, 1, facing.getOpposite(), -1, light);

        // 线路图（下半格，UV 在上下半之间按 TEXTURE_BREAK 切开，照抄原版）
        final VertexConsumer mapVc = vertexConsumers.getBuffer(MoreRenderLayers.getExterior(
                RouteSignTextures.map(stops, line)));
        IDrawing.drawTexture(matrices, mapVc, 1 - SIDE, MIDDLE + (isTop ? 0 : 1), 0,
                1 - SIDE, isTop ? 0 : BOTTOM, 0,
                SIDE, isTop ? 0 : BOTTOM, 0,
                SIDE, MIDDLE + (isTop ? 0 : 1), 0,
                0, 0, isTop ? TEXTURE_BREAK : 1, 1, facing.getOpposite(), -1, light);

        matrices.popPose();
    }

    private static final float SMALL_OFFSET = 0.001F;

    /**
     * 按运行方向排列站点，当前站固定在索引 3（与美术基准一致）：前面 3 站为开往方向，
     * 后面为已驶过段。超过 8 站时前后各裁到能放下为止。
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
        // 取窗口：中心前最多 3 站、后最多 4 站（共 8 站）
        final int from = Math.max(0, center - 3);
        final int to = Math.min(order.size(), center + 5);
        final List<RouteSignCanvas.Stop> result = new ArrayList<>();
        for (int i = from; i < to; i++) {
            final int index = order.get(i);
            final long platformId = platforms.get(index).platformId;
            final Station station = ClientData.DATA_CACHE.platformIdToStation.get(platformId);
            if (station == null) {
                continue;
            }
            final String[] name = splitName(station.name);
            final List<String> transferCn = new ArrayList<>();
            final List<String> transferEn = new ArrayList<>();
            final Map<Integer, mtr.client.ClientCache.ColorNameTuple> routesAtStation =
                    ClientData.DATA_CACHE.stationIdToRoutes.get(station.id);
            if (routesAtStation != null) {
                for (final mtr.client.ClientCache.ColorNameTuple tuple : routesAtStation.values()) {
                    if (tuple == null || tuple.color == route.color || tuple.name.equals(route.name)) {
                        continue;
                    }
                    final String[] parts = tuple.name.split("\\|");
                    final String raw = parts.length > 0 ? parts[0] : "";
                    final String number = raw.replaceAll("[^0-9A-Za-z]", "");
                    final String cn = number.isEmpty() ? raw : number + "号线";
                    final String en = parts.length > 1 ? parts[1] : ("Line " + number);
                    if (!transferCn.contains(cn)) {
                        transferCn.add(cn);
                        transferEn.add(en);
                    }
                }
            }
            result.add(new RouteSignCanvas.Stop(name[0], name.length > 1 ? name[1] : "",
                    transferCn, transferEn, index == currentIndex));
        }
        return result;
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
