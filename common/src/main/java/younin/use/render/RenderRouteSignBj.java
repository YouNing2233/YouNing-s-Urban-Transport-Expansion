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

    /** 已提示过 platform_id 缺失的方块坐标，避免每帧刷日志。 */
    private static final java.util.Set<BlockPos> WARNED_MISSING = java.util.concurrent.ConcurrentHashMap.newKeySet();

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

        // 站台：优先用 BE 里刷子选中的 platformId；未选（0）时先看同一方块另一半格是否存了
        // platformId（上下半格数据可能只有一格被写入），仍为空再回退到方块所在站台。
        long selectedId = entity.getPlatformId();
        if (selectedId == 0 && entity instanceof younin.use.block.BlockRouteSignBj.TileBase tileBase) {
            final BlockPos otherPos = tileBase.siblingPos();
            if (world.getBlockEntity(otherPos) instanceof younin.use.block.BlockRouteSignBj.TileBase otherTile) {
                selectedId = otherTile.getPlatformId();
            }
        }
        if (selectedId == 0 && WARNED_MISSING.add(pos)) {
            System.out.println("[USE-RS] render " + pos + ": platform_id=0, fallback to station route");
        }
        Platform platform = selectedId == 0 ? null : ClientData.DATA_CACHE.platformIdMap.get(selectedId);
        Station station = platform == null ? null : ClientData.DATA_CACHE.platformIdToStation.get(selectedId);

        final Station stationAtPos = RailwayData.getStation(ClientData.STATIONS, ClientData.DATA_CACHE, pos);
        final Map<Long, Platform> platformsAtPos = stationAtPos == null ? null
                : ClientData.DATA_CACHE.requestStationIdToPlatforms(stationAtPos.id);

        // 找线路：先试选中的站台，再试方块所在站台的每个站台
        Route route = findRoute(platform, station);
        if (route == null && platformsAtPos != null) {
            for (final Map.Entry<Long, Platform> entry : platformsAtPos.entrySet()) {
                route = findRoute(entry.getValue(), stationAtPos);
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
     * 超过 8 站时以当前站为中心取最多 8 行，被省略的区段在牌面上用一行「……」
     * 占位（美术示意图的省略站样式），上方省略行位于最顶、下方省略行位于最底。</p>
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
        final int n = order.size();
        final int maxRows = 8;
        final int aboveAvail = center;
        final int belowAvail = n - 1 - center;
        int keepAbove;
        int keepBelow;
        if (n <= maxRows) {
            keepAbove = aboveAvail;
            keepBelow = belowAvail;
        } else {
            // 开局：当前站上方（行进前方）优先保留 3 行、下方保留 4 行；省略区段各占 1 行
            keepAbove = Math.min(3, aboveAvail);
            keepBelow = Math.min(4, belowAvail);
            while (rowsNeeded(aboveAvail, belowAvail, keepAbove, keepBelow) > maxRows) {
                if (keepBelow > keepAbove) {
                    keepBelow--;
                } else {
                    keepAbove--;
                }
            }
            // 行数有余量时尽量多显示真实站点（先补上方，再补下方；补满靠近省略行的站点会替换掉省略行）
            while (rowsNeeded(aboveAvail, belowAvail, keepAbove, keepBelow) < maxRows) {
                if (keepAbove < aboveAvail) {
                    keepAbove++;
                } else if (keepBelow < belowAvail) {
                    keepBelow++;
                } else {
                    break;
                }
            }
        }
        final boolean omittedAbove = keepAbove < aboveAvail;
        final boolean omittedBelow = keepBelow < belowAvail;

        final List<RouteSignCanvas.Stop> result = new ArrayList<>();
        if (omittedAbove) {
            result.add(RouteSignCanvas.Stop.omitted());
        }
        for (int i = center - keepAbove; i <= center + keepBelow; i++) {
            final int index = order.get(i);
            final long platformId = platforms.get(index).platformId;
            final Station station = ClientData.DATA_CACHE.platformIdToStation.get(platformId);
            if (station == null) {
                continue;
            }
            // 与 MTR 原生路线牌/路线详情一致：按线路的站台列表原样逐条显示，
            // 同一站在线路上出现多次（多站台/重复记录）也不合并，重复站照常占一行。
            final String[] name = splitName(station.name);
            final List<String> transferCn = new ArrayList<>();
            final List<String> transferEn = new ArrayList<>();
            final List<Integer> transferColor = new ArrayList<>();
            // 换乘线路取法与屏蔽门吊板 BjPlateTextures.getOtherLines 一致：
            // 遍历 ClientData.ROUTES，找经过该站台且不属于本线路（按线号去重）的线路，
            // 颜色直接取 Route.color；不再用 stationIdToRoutes 的 ColorNameTuple，
            // 也不再使用美术固定的橙/粉装饰色——此前箭头颜色与该站实际换乘线全对不上。
            for (final Route other : otherRoutes(platformId, route)) {
                // MTR 线路名形如「3号线|Line 3||上行」（第 3 段起是方向等附加信息）。
                // 按全部 | 切分只取前两段：此前 split("\\|", 2) 把「||上行」并进英文名，
                // 牌面出现「Transfer to Line 3||上行」。同时防御性去掉方向后缀。
                final String[] parts = other.name.split("\\|");
                final String raw = stripDirection(parts.length > 0 ? parts[0] : "");
                final String number = raw.replaceAll("[^0-9A-Za-z]", "");
                final String cn = number.isEmpty() || raw.length() != number.length()
                        ? raw : number + "号线";
                final String enRaw = parts.length > 1 ? stripDirection(parts[1]) : "";
                final String en = !enRaw.isEmpty()
                        ? enRaw : (number.isEmpty() ? "" : "Line " + number);
                if (!transferCn.contains(cn)) {
                    transferCn.add(cn);
                    transferEn.add(en);
                    transferColor.add(other.color & 0x00FFFFFF);
                }
            }
            result.add(new RouteSignCanvas.Stop(name[0], name.length > 1 ? name[1] : "",
                    transferCn, transferEn, transferColor, index == currentIndex));
        }
        if (omittedBelow) {
            result.add(RouteSignCanvas.Stop.omitted());
        }
        return result;
    }

    /** 当前分配下的总行数：保留站点 + 当前站 1 行 + 上/下方省略占位行。 */
    private static int rowsNeeded(int aboveAvail, int belowAvail, int keepAbove, int keepBelow) {
        return keepAbove + keepBelow + 1
                + (keepAbove < aboveAvail ? 1 : 0)
                + (keepBelow < belowAvail ? 1 : 0);
    }

    /**
     * 该站（不含本线路）的其他线路（按线号去重）。
     *
     * <p>换乘按<strong>站</strong>判定（与 MTR 原生一致）：换乘站各线路有各自的站台、站台 id 不同，
     * 按单个站台 id 用 {@code containsPlatformId} 过滤永远查不到其他线路。
     * 因此先取本站全部站台 id，再看候选线路是否经过其中任意一个。
     * 颜色直接取 {@code Route.color}；同一条线的上下行两个 Route（id 不同但线号相同）不算换乘。</p>
     */
    static List<Route> otherRoutes(long platformId, Route currentRoute) {
        final List<Route> result = new ArrayList<>();
        final Station station = ClientData.DATA_CACHE == null ? null : ClientData.DATA_CACHE.platformIdToStation.get(platformId);
        final java.util.Set<Long> stationPlatformIds = new java.util.HashSet<>();
        if (station != null) {
            final Map<Long, Platform> stationPlatforms = ClientData.DATA_CACHE.requestStationIdToPlatforms(station.id);
            if (stationPlatforms != null) {
                for (final Platform platform : stationPlatforms.values()) {
                    stationPlatformIds.add(platform.id);
                }
            }
        }
        final String currentNumber = lineNumber(currentRoute.name);
        for (final Route candidate : ClientData.ROUTES) {
            if (candidate == null || candidate.isHidden || candidate.name == null) {
                continue;
            }
            boolean servesStation;
            if (stationPlatformIds.isEmpty()) {
                // 站台查不到所属站（异常数据）时退回按本站台判断
                servesStation = candidate.containsPlatformId(platformId);
            } else {
                servesStation = false;
                for (final long pid : stationPlatformIds) {
                    if (candidate.containsPlatformId(pid)) {
                        servesStation = true;
                        break;
                    }
                }
            }
            if (!servesStation) {
                continue;
            }
            final String number = lineNumber(candidate.name);
            if (!number.isEmpty() && number.equals(currentNumber)) {
                continue;
            }
            if (number.isEmpty() && candidate.name.equals(currentRoute.name)) {
                continue;
            }
            boolean duplicate = false;
            for (final Route existing : result) {
                if (lineNumber(existing.name).equals(number)) {
                    duplicate = true;
                    break;
                }
            }
            if (!duplicate) {
                result.add(candidate);
            }
        }
        return result;
    }

    /** 线路号：优先取阿拉伯数字；纯中文数字（「一号线」）转成阿拉伯数字，非编号名返回空串。 */
    static String lineNumber(String name) {
        if (name == null) {
            return "";
        }
        final String cjk = name.split("\\|", 2)[0];
        final StringBuilder digits = new StringBuilder();
        for (int i = 0; i < cjk.length(); i++) {
            final char c = cjk.charAt(i);
            if (c >= '0' && c <= '9') {
                digits.append(c);
            }
        }
        if (digits.length() > 0) {
            return digits.toString();
        }
        final String table = "一二三四五六七八九";
        final int hao = cjk.indexOf('号');
        final String part = hao > 0 ? cjk.substring(0, hao) : cjk;
        if (part.isEmpty()) {
            return "";
        }
        final int ten = part.indexOf('十');
        if (ten < 0) {
            final int digit = table.indexOf(part.charAt(0));
            return digit >= 0 ? String.valueOf(digit + 1) : "";
        }
        int value = ten > 0 ? (table.indexOf(part.charAt(0)) + 1) * 10 : 10;
        if (ten > 0 && table.indexOf(part.charAt(0)) < 0) {
            return "";
        }
        if (ten + 1 < part.length()) {
            final int digit = table.indexOf(part.charAt(ten + 1));
            if (digit >= 0) {
                value += digit + 1;
            }
        }
        return String.valueOf(value);
    }

    /** 去掉线路名末尾的方向后缀（上行/下行），避免把行车方向渲染进换乘线路名。 */
    static String stripDirection(String name) {
        if (name == null) {
            return "";
        }
        return name.trim().replaceAll("[\\s|]*(上行|下行)$", "").trim();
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
    static Route findRoute(Platform platform, Station station) {
        if (platform == null) {
            return null;
        }
        final List<Route> candidates = new ArrayList<>();
        for (final Route candidate : ClientData.ROUTES) {
            if (candidate != null && !candidate.isHidden && candidate.containsPlatformId(platform.id)) {
                candidates.add(candidate);
            }
        }
        if (candidates.isEmpty()) {
            return null;
        }
        // 同一站台被往返两条线路都包含时（建线时把本站两个站台都加进了同一条线路），
        // 优先选「不包含本站其它站台」的线路——即专属于所选站台方向的线路，
        // 否则选「往1」的站台会按遍历顺序显示成「往2」方向的线路。
        if (candidates.size() > 1 && station != null && ClientData.DATA_CACHE != null) {
            final Map<Long, Platform> stationPlatforms = ClientData.DATA_CACHE.requestStationIdToPlatforms(station.id);
            if (stationPlatforms != null && stationPlatforms.size() > 1) {
                for (final Route candidate : candidates) {
                    boolean exclusive = true;
                    for (final Platform sibling : stationPlatforms.values()) {
                        if (sibling.id != platform.id && candidate.containsPlatformId(sibling.id)) {
                            exclusive = false;
                            break;
                        }
                    }
                    if (exclusive) {
                        return candidate;
                    }
                }
            }
        }
        return candidates.get(0);
    }

    private static RouteSignCanvas.LineInfo toLineInfo(Route route) {
        final String[] parts = route.name.split("\\|");
        final String raw = parts.length > 0 ? parts[0] : "";
        final String number = raw.replaceAll("[^0-9A-Za-z]", "");
        final String suffix = raw.replaceAll("[0-9A-Za-z]", "");
        final String latin = parts.length > 1 ? parts[1] : ("Line " + number);
        return new RouteSignCanvas.LineInfo(number, suffix.isEmpty() ? "号线" : suffix, latin, route.color);
    }

    static String[] splitName(String name) {
        return name == null ? new String[]{"", ""} : name.split("\\|", 2);
    }

    @Override
    public boolean shouldRenderOffScreen(mtr.block.BlockRouteSignBase.TileEntityRouteSignBase blockEntity) {
        return true;
    }
}
