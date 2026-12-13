package younin.use.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import mtr.client.ClientData;
import mtr.client.IDrawing;
import mtr.data.IGui;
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
import java.util.List;
import java.util.Set;

/** 列车时刻表（北京）：把 MTR 站名/线路/班次组装成画布参数并绘制到贴墙面。 */
public class RenderTimetableBj extends BlockEntityRendererMapper<BlockTimetableBj.Tile> implements IGui {

    private static final float SMALL_OFFSET = 0.001F;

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
        final String stationCn = stationName[0];
        final String stationEn = stationName[1];

        // 线路：手动选中优先，否则自动取最近站台的线路
        Route route = routeById(entity.getRouteId());
        if (route == null) {
            route = BlockTimetableBj.autoRoute(level, pos);
        }
        final TimetableCanvas.LineInfo line = toLineInfo(route);

        // 终点：线路在该站台方向上的终点
        final String[] dest = destinationOf(route, station);
        final String destCn = dest[0];
        final String destEn = dest[1];

        // 班次：从该站台排班里取分钟，按小时分到 5–23 点 19 行
        final List<List<String>> minutes = minutes(station, route);

        final ResourceLocation texture = TimetableTextures.of(stationCn, stationEn, destCn, destEn, line, minutes);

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

    // ── 数据组装 ─────────────────────────────────────────────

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

    private static String[] splitName(String name) {
        final String[] parts = name.split("\\|", -1);
        final String cn = Text.translatable(parts[0].trim()).getString().trim();
        final String en = parts.length > 1 ? Text.translatable(parts[1].trim()).getString().trim() : "";
        return new String[]{cn, en};
    }

    /** 与 PIDS RenderPidsBj.toLineInfo 同构：拆出数字、中文后缀、拉丁名、线路色。 */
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

    /** 终点站：优先 route.getDestination(当前站台索引)，否则取线路末站。 */
    private static String[] destinationOf(Route route, Station station) {
        if (route == null || station == null) {
            return new String[]{"", ""};
        }
        String dest = "";
        for (int i = 0; i < route.platformIds.size(); i++) {
            final long pid = route.platformIds.get(i).platformId;
            if (ClientData.DATA_CACHE != null && ClientData.DATA_CACHE.platformIdToStation.containsKey(pid)
                    && ClientData.DATA_CACHE.platformIdToStation.get(pid).id == station.id) {
                dest = route.getDestination(i);
                break;
            }
        }
        if (dest == null || dest.isEmpty() || Route.destinationIsReset(dest)) {
            dest = stationNameById(route.getLastPlatformId());
        }
        return splitName(dest == null ? "" : dest);
    }

    private static String stationNameById(long platformId) {
        if (ClientData.DATA_CACHE == null) {
            return "";
        }
        final Station s = ClientData.DATA_CACHE.platformIdToStation.get(platformId);
        return s == null ? "" : s.name;
    }

    /** 把排班按发车小时填进 5–23 点 19 行。 */
    private static List<List<String>> minutes(Station station, Route route) {
        final List<List<String>> rows = new ArrayList<>();
        for (int i = 0; i < 19; i++) {
            rows.add(new ArrayList<>());
        }
        if (station == null || ClientData.SCHEDULES_FOR_PLATFORM == null || route == null) {
            return rows;
        }
        final Set<ScheduleEntry> schedules = ClientData.SCHEDULES_FOR_PLATFORM.get(station.id);
        if (schedules == null) {
            return rows;
        }
        final LocalDateTime now = LocalDateTime.ofInstant(Instant.now(), ZoneId.systemDefault());
        for (ScheduleEntry entry : schedules) {
            if (entry.routeId != route.id) {
                continue;
            }
            final LocalDateTime arrival = LocalDateTime.ofInstant(Instant.ofEpochMilli(entry.arrivalMillis), ZoneId.systemDefault());
            // 只显示当天的班次
            if (arrival.toLocalDate().equals(now.toLocalDate())) {
                final int hour = arrival.getHour();
                if (hour >= 5 && hour <= 23) {
                    rows.get(hour - 5).add(String.format("%02d", arrival.getMinute()));
                }
            }
        }
        return rows;
    }
}
