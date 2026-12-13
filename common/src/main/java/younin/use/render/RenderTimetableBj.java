package younin.use.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import mtr.client.ClientData;
import mtr.client.IDrawing;
import mtr.data.Depot;
import mtr.data.IGui;
import mtr.data.Platform;
import mtr.data.RailwayData;
import mtr.data.Route;
import mtr.data.ScheduleEntry;
import mtr.data.Station;
import mtr.mappings.BlockEntityRendererMapper;
import mtr.mappings.Text;
import mtr.render.MoreRenderLayers;
import mtr.render.RenderTrains;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import younin.use.block.BlockTimetableBj;
import younin.use.client.TimetableCanvas;
import younin.use.client.TimetableTextures;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 列车时刻表（北京）：把 MTR 站名/线路/班次组装成画布参数并绘制到贴墙面。
 *
 * <p>班次口径与 PIDS 的首末班车完全同源：{@code ClientData.SCHEDULES_FOR_PLATFORM} 只覆盖
 * 当前正在模拟的列车的下一两趟，撑不起整张表；覆盖全天的是车辆段配置的
 * {@code Depot.departures}（当天 0 点起的毫秒数，随 Depot 同步到客户端）。</p>
 *
 * <p>方向由方块最近的站台决定，终点用 MTR 自己的 {@code getFormattedRouteDestination}，
 * 站名/线路名/线路色全部取自 MTR 数据，版式见 {@link TimetableCanvas}。</p>
 */
public class RenderTimetableBj extends BlockEntityRendererMapper<BlockTimetableBj.Tile> implements IGui {

    private static final float SMALL_OFFSET = 0.001F;
    /**
     * 每行最多画几列分钟。背景板列距 175、x390 起：12 列末列右边界 2385，距可用右界 2472 还有 87，
     * 13 列会超界。5 分钟一班时每小时正好 12 趟，取 12 才不会被截断。
     */
    private static final int MAX_COLUMNS = 12;
    /** 背景板时刻表只画 5 点到 23 点。 */
    private static final int FIRST_HOUR = 5;
    private static final int ROW_COUNT = 19;

    public RenderTimetableBj(net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context context) {
        super(context.getBlockEntityRenderDispatcher());
    }

    @Override
    public void render(BlockTimetableBj.Tile entity, float tickDelta, PoseStack matrices, MultiBufferSource vertexConsumers, int light, int overlay) {
        final Level level = entity.getLevel();
        if (level == null) {
            return;
        }
        final BlockPos pos = entity.getBlockPos();
        final BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof BlockTimetableBj)) {
            return;
        }
        if (RenderTrains.shouldNotRender(pos, RenderTrains.maxTrainRenderDistance, null)) {
            return;
        }
        final Direction facing = state.getValue(BlockTimetableBj.FACING);

        final Station station = BlockTimetableBj.nearestStation(level, pos);
        final String[] stationName = splitName(station == null ? "" : station.name);

        // 站台决定方向：先按「离方块最近的站台」，找不到再按本站站台里最近的
        final long nearestPlatformId = nearestPlatformId(pos, station);
        Route route = routeById(entity.getRouteId());
        if (route == null) {
            route = routeAtPlatform(nearestPlatformId);
        }
        final long platformId = platformForRoute(route, nearestPlatformId, station, pos);
        final int platformIndex = platformIndex(route, platformId);

        final TimetableCanvas.LineInfo line = toLineInfo(route);
        final String[] dest = destinationOf(route, platformIndex);
        final int offsetSeconds = offsetSeconds(entity, route, platformIndex, dest[0]);
        final List<List<String>> minutes = departureRows(route, platformId, offsetSeconds);

        final ResourceLocation texture = TimetableTextures.of(stationName[0], stationName[1], dest[0], dest[1], line, minutes);

        matrices.pushPose();
        matrices.translate(0.5, 0.5, 0.5);
        matrices.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
        matrices.mulPose(Axis.ZP.rotationDegrees(180));
        matrices.translate(0, 0, 0.5F - SMALL_OFFSET);
        IDrawing.drawTexture(matrices, vertexConsumers.getBuffer(MoreRenderLayers.getLight(texture, true)),
                -0.5F, -0.5F, 0F, 0.5F, 0.5F, 0F, 0F, 0F, 1F, 1F,
                facing, 0xFFFFFFFF, MAX_LIGHT_GLOWING);
        matrices.popPose();
    }

    // ── 站台 / 线路 ─────────────────────────────────────────────

    /** 离方块最近的站台 id；MTR 的自动检测失败时退到本站最近的站台。 */
    private static long nearestPlatformId(BlockPos pos, Station station) {
        if (ClientData.PLATFORMS == null || ClientData.DATA_CACHE == null) {
            return 0;
        }
        final long id = RailwayData.getClosePlatformId(ClientData.PLATFORMS, ClientData.DATA_CACHE, pos);
        if (id != 0 || station == null) {
            return id;
        }
        long best = 0;
        int bestDistance = Integer.MAX_VALUE;
        for (final Platform platform : ClientData.DATA_CACHE.requestStationIdToPlatforms(station.id).values()) {
            final int distance = platform.getMidPos().distManhattan(pos);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = platform.id;
            }
        }
        return best;
    }

    private static Route routeById(long routeId) {
        if (routeId == 0 || ClientData.ROUTES == null) {
            return null;
        }
        for (final Route route : ClientData.ROUTES) {
            if (route.id == routeId) {
                return route;
            }
        }
        return null;
    }

    /** 自动模式：站台所属的线路；站台没有线路信息时从在报班次反查。 */
    private static Route routeAtPlatform(long platformId) {
        if (platformId == 0) {
            return null;
        }
        for (final Route route : ClientData.ROUTES) {
            if (route.containsPlatformId(platformId)) {
                return route;
            }
        }
        final Set<ScheduleEntry> schedules = ClientData.SCHEDULES_FOR_PLATFORM.get(platformId);
        if (schedules != null) {
            for (final ScheduleEntry entry : schedules) {
                final Route route = ClientData.DATA_CACHE.routeIdMap.get(entry.routeId);
                if (route != null) {
                    return route;
                }
            }
        }
        return null;
    }

    /**
     * 手动选了他线时，最近站台未必在那条线路上：
     * 改取该线路经过本站台里离方块最近的一个；都不在就退回最近站台。
     */
    private static long platformForRoute(Route route, long nearestPlatformId, Station station, BlockPos pos) {
        if (route == null || station == null) {
            return nearestPlatformId;
        }
        if (route.containsPlatformId(nearestPlatformId)) {
            return nearestPlatformId;
        }
        long best = 0;
        int bestDistance = Integer.MAX_VALUE;
        for (final Route.RoutePlatform routePlatform : route.platformIds) {
            if (!belongsToStation(routePlatform.platformId, station.id)) {
                continue;
            }
            final Platform platform = platformById(routePlatform.platformId);
            final int distance = platform == null ? Integer.MAX_VALUE : platform.getMidPos().distManhattan(pos);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = routePlatform.platformId;
            }
        }
        return best == 0 ? nearestPlatformId : best;
    }

    private static boolean belongsToStation(long platformId, long stationId) {
        if (ClientData.DATA_CACHE == null) {
            return false;
        }
        final Station station = ClientData.DATA_CACHE.platformIdToStation.get(platformId);
        return station != null && station.id == stationId;
    }

    private static Platform platformById(long platformId) {
        if (ClientData.PLATFORMS == null) {
            return null;
        }
        for (final Platform platform : ClientData.PLATFORMS) {
            if (platform.id == platformId) {
                return platform;
            }
        }
        return null;
    }

    /** 站台在线路里第几站；找不到返回 -1。 */
    private static int platformIndex(Route route, long platformId) {
        if (route == null || platformId == 0) {
            return -1;
        }
        for (int i = 0; i < route.platformIds.size(); i++) {
            if (route.platformIds.get(i).platformId == platformId) {
                return i;
            }
        }
        return -1;
    }

    // ── 文本 ─────────────────────────────────────────────

    private static String[] splitName(String name) {
        final String[] parts = (name == null ? "" : name).split("\\|", -1);
        final String cn = Text.translatable(parts[0].trim()).getString().trim();
        final String en = parts.length > 1 ? Text.translatable(parts[1].trim()).getString().trim() : "";
        return new String[]{cn, en};
    }

    /** 与 PIDS 的 toLineInfo 同一套拆法：数字、中文后缀、拉丁名、线路色。 */
    private static TimetableCanvas.LineInfo toLineInfo(Route route) {
        if (route == null) {
            return new TimetableCanvas.LineInfo("", "号线", "Line", 0xAC372D);
        }
        final String[] parts = (route.name == null ? "" : route.name).split("\\|", -1);
        final String cnRaw = Text.translatable(parts[0].trim()).getString().trim();
        final String enRaw = parts.length > 1 ? parts[1].trim() : "";
        final String number = cnRaw.replaceAll("[^0-9A-Za-z]", "").trim();
        final String chinese = cnRaw.replaceAll("[0-9A-Za-z]", "").trim();
        final int color = route.color == 0 ? 0xAC372D : route.color;
        if (number.isEmpty()) {
            final String latin = enRaw.isEmpty() ? cnRaw : Text.translatable(enRaw).getString().trim();
            return new TimetableCanvas.LineInfo("", cnRaw, latin, color);
        }
        final String latin = enRaw.isEmpty() ? "Line " + number : Text.translatable(enRaw).getString().trim();
        return new TimetableCanvas.LineInfo(number, chinese.isEmpty() ? "号线" : chinese, latin, color);
    }

    /** 终点站：与 MTR PIDS 同源，按班次站序取格式化终点（自带「|」分中英）。 */
    private static String[] destinationOf(Route route, int platformIndex) {
        if (route == null || platformIndex < 0) {
            return new String[]{"", ""};
        }
        try {
            return splitName(ClientData.DATA_CACHE.getFormattedRouteDestination(route, platformIndex, ""));
        } catch (Exception e) {
            return new String[]{"", ""};
        }
    }

    // ── 全天时刻：车辆段发车表 + 到站偏移 ─────────────────────────

    /**
     * 到站时刻偏移秒数：车辆段发车 → 本站。
     *
     * <p>{@code Depot.platformTimes} 只有服务端有，方块实体里存了服务端算好的双向累计秒数，
     * 这里按方向取用：终点是线路首站说明车往回收方向跑，用反向累计。</p>
     */
    private static int offsetSeconds(BlockTimetableBj.Tile tile, Route route, int platformIndex, String destCn) {
        if (tile == null || route == null || platformIndex < 0) {
            return 0;
        }
        return tile.runSeconds(route.id, platformIndex, destinationIsAtStart(route, destCn));
    }

    /** 终点站是不是线路首站（反方向运行）。 */
    private static boolean destinationIsAtStart(Route route, String destCn) {
        if (destCn == null || destCn.isEmpty() || route.platformIds.size() < 2) {
            return false;
        }
        final long firstPlatformId = route.platformIds.get(0).platformId;
        if (ClientData.DATA_CACHE == null) {
            return false;
        }
        final Station firstStation = ClientData.DATA_CACHE.platformIdToStation.get(firstPlatformId);
        if (firstStation == null) {
            return false;
        }
        final String firstName = splitName(firstStation.name)[0];
        return !firstName.isEmpty() && firstName.equals(destCn);
    }

    /**
     * 5–23 点每小时的到站分钟数；行内已排序去重，最多 12 列。
     *
     * <p>发车表来自 {@code Depot.departures}（当天 0 点起的毫秒数，随 Depot 同步到客户端，
     * 是唯一覆盖全天的时刻数据）；到站时刻 = 发车时刻 + 服务端算好的逐站运行时分。
     * 若方块实体里还没有运行时分（例如没刷过、或车辆段没配轨道），就退回发车时刻本身。</p>
     */
    private static List<List<String>> departureRows(Route route, long platformId, int offsetSeconds) {
        final List<List<String>> rows = new ArrayList<>();
        for (int i = 0; i < ROW_COUNT; i++) {
            rows.add(new ArrayList<>());
        }
        if (route == null) {
            return rows;
        }
        final Set<Integer> minutesOfDay = new HashSet<>();
        for (final Depot depot : ClientData.DEPOTS) {
            if (depot == null || !depot.routeIds.contains(route.id)) {
                continue;
            }
            for (final int departure : depot.departures) {
                long millisOfDay = toLocalMillisOfDay(Math.floorMod((long) departure, 86_400_000L));
                if (offsetSeconds != 0) {
                    millisOfDay = Math.floorMod(millisOfDay + offsetSeconds * 1000L, 86_400_000L);
                }
                final int hour = (int) (millisOfDay / 3_600_000L);
                if (hour < FIRST_HOUR || hour > 23) {
                    continue;
                }
                minutesOfDay.add(hour * 60 + (int) (millisOfDay / 60_000L) % 60);
            }
        }
        // 车辆段没配发车表（很多测试存档就是这样）时，退回本站台的实时排班，至少有几班可见
        if (minutesOfDay.isEmpty() && platformId != 0) {
            final Set<ScheduleEntry> schedules = ClientData.SCHEDULES_FOR_PLATFORM.get(platformId);
            if (schedules != null) {
                for (final ScheduleEntry entry : schedules) {
                    if (entry.routeId != route.id) {
                        continue;
                    }
                    final LocalDateTime time = LocalDateTime.ofInstant(Instant.ofEpochMilli(entry.arrivalMillis), ZoneId.systemDefault());
                    if (time.getHour() >= FIRST_HOUR && time.getHour() <= 23) {
                        minutesOfDay.add(time.getHour() * 60 + time.getMinute());
                    }
                }
            }
        }
        final List<Integer> sorted = new ArrayList<>(minutesOfDay);
        Collections.sort(sorted);
        for (final int minuteOfDay : sorted) {
            final List<String> row = rows.get(minuteOfDay / 60 - FIRST_HOUR);
            if (row.size() < MAX_COLUMNS) {
                row.add(String.format(Locale.ROOT, "%02d", minuteOfDay % 60));
            }
        }
        return rows;
    }

    /** 车辆段的发车时刻是「UTC 当日毫秒」，转成本地当日毫秒（与 PIDS 一致）。 */
    private static long toLocalMillisOfDay(long utcMillisOfDay) {
        final long offset = java.util.TimeZone.getDefault().getOffset(System.currentTimeMillis());
        return ((utcMillisOfDay + offset) % 86_400_000L + 86_400_000L) % 86_400_000L;
    }
}
