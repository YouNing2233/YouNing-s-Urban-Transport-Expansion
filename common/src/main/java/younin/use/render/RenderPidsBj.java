package younin.use.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import mtr.MTRClient;
import mtr.block.IBlock;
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
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import younin.use.block.BlockPidsBj;
import younin.use.block.BlockPidsBjSingle;
import younin.use.client.BjPidsAds;
import younin.use.client.BjPidsPainter;
import younin.use.client.BjPidsTextures;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 北京地铁 PIDS 渲染器：整屏一张烘焙贴图。
 * 移植自天津地铁 MTR3 适配版（ZiYueCommentary，MIT）的 PIDS 渲染结构。
 */
public class RenderPidsBj<T extends BlockPidsBj.TileEntityBlockPidsBj> extends BlockEntityRendererMapper<T> implements IGui {
    private static final float CANVAS_W = 1920F;
    private static final float CANVAS_H = 885F;
    private static final float PX_PER_BLOCK = 1920F / (251F / 128F); // 与天津版同尺寸：画布 251px = 1.96 格

    private static final int DEFAULT_LINE_COLOR = 0x00A0E9;

    public RenderPidsBj(net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context context) {
        this(context, true, true);
    }

    /**
     * @param rotate90   面板是否相对朝向再转 90°
     * @param doubleSided 双面版画正反两面；单面板（Single）只画朝向面
     */
    protected RenderPidsBj(net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context context, final boolean rotate90, final boolean doubleSided) {
        super(context.getBlockEntityRenderDispatcher());
        this.rotate90 = rotate90;
        this.doubleSided = doubleSided;
    }

    @Override
    public void render(T entity, float tickDelta, PoseStack matrices, MultiBufferSource vertexConsumers, int light, int overlay) {
        // 资源包换包 / F3+T 后重新读广告配置与广告图（引用比较，每帧廉价）
        BjPidsAds.ensureLoaded(Minecraft.getInstance().getResourceManager());

        if (entity.getLevel() == null
                || !(entity.getLevel().getBlockState(entity.getBlockPos()).getBlock() instanceof BlockPidsBj block)
                || !block.canStoreData(entity.getLevel(), entity.getBlockPos())) {
            // 只有「存数据」的那一半负责绘制：双面版由它把背面一起画出来（与天津版一致），
            // 单面版的假半块不画任何东西。
            return;
        }

        final Direction facing = IBlock.getStatePropertySafe(entity.getLevel().getBlockState(entity.getBlockPos()), BlockPidsBj.FACING);
        final LineInfo line = lineInfo(entity);
        // 勾选「使用现实时间」= 画现实时钟与日期；不勾选 = 画游戏内时间，且不画日期（与天津版一致）
        final boolean realTime = entity.isUseRealTime();
        final String date = realTime ? new SimpleDateFormat("yyyy年M月d日", Locale.CHINA).format(new Date()) : "";
        final String clock = realTime ? new SimpleDateFormat("HH:mm", Locale.ROOT).format(new Date()) : worldClock(entity);
        // 时钟/日期进缓存键：整点跳分钟与切换开关时都要重烤，否则画面会停在旧时间
        final String timeKey = "/" + (realTime ? "t" : "w") + "/" + date + "/" + clock;

        final ResourceLocation texture;
        if (entity.isOnlyFirstLastTrain()) {
            // 首末班版式：只显示当日首班 / 末班时刻与终点站
            final String[][] rows = firstLastRows(entity);
            texture = BjPidsTextures.of(
                    "fl/" + entity.getBlockPos().asLong() + "/" + line.number() + "/" + line.color()
                            + "/" + rows[0][1] + "/" + rows[1][1] + "/" + rows[0][2] + "/" + rows[1][2] + timeKey,
                    () -> BjPidsPainter.paintFirstLast(date, clock, line.number(), line.name(), line.latin(), line.color(), rows));
        } else {
            final List<ScheduleEntry> entries = arrivals(entity);
            final String[][] cards = new String[][]{card(entries, 0), card(entries, 1)};
            // 60 秒内切「即将到达」时缓存键要跟着变，否则最多少 5 秒不切换。
            final String imminent = BjPidsPainter.IMMINENT.equals(cards[0][1]) ? "/arriving" : "";
            texture = BjPidsTextures.of(
                    "pids/" + entity.getBlockPos().asLong() + "/" + line.number() + "/" + line.color()
                            + "/" + (entries.isEmpty() ? "" : entries.get(0).arrivalMillis / 60000L) + imminent + timeKey,
                    () -> BjPidsPainter.paintNormal(date, clock, line.number(), line.name(), line.latin(), line.color(), cards, "", ""));
        }

        // 双面版：正面按 FACING 画一次，背面用外侧那一半的方块位置 + 相反朝向再画一次
        //（与天津版 RenderPIDSTianjin 相同做法；背面的贴图由矩阵 180° 旋转保证文字不反）。
        renderFace(matrices, vertexConsumers, entity, facing, texture, 0F, 0F);
        if (doubleSided) {
            final Direction back = facing.getOpposite();
            renderFace(matrices, vertexConsumers, entity, back, texture,
                    facing.getStepX(), facing.getStepZ());
        }
    }

    /**
     * 游戏内时间（HH:mm）：Minecraft 一天 24000 tick，0 tick 是 06:00，
     * 1 tick = 3.6 秒，与天津版 {@code getFormattedTime} 的换算一致。
     */
    private static String worldClock(final BlockPidsBj.TileEntityBlockPidsBj entity) {
        if (entity.getLevel() == null) {
            return "--:--";
        }
        final long totalSeconds = entity.getLevel().getDayTime() % 24000L * 36L / 10L;
        return String.format(Locale.ROOT, "%02d:%02d", (totalSeconds / 3600L + 6L) % 24L, totalSeconds / 60L % 60L);
    }

    /** 画一个朝向的面：整块贴图 + 广告 + 滚动条。 */
    private void renderFace(final PoseStack matrices, final MultiBufferSource vertexConsumers,
                            final T entity, final Direction face,
                            final ResourceLocation texture, final float offsetX, final float offsetZ) {
        matrices.pushPose();
        matrices.translate(0.5 + offsetX, 0.85, 0.5 + offsetZ);
        matrices.mulPose(com.mojang.math.Axis.YP.rotationDegrees((rotate90 ? 90F : 0F) - face.toYRot()));
        matrices.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(180));
        matrices.translate(-0.478, 0, -0.478);
        matrices.scale(1F / PX_PER_BLOCK, 1F / PX_PER_BLOCK, 1F / PX_PER_BLOCK);
        matrices.mulPose(com.mojang.math.Axis.XP.rotationDegrees(22.5F)); // 面板本身后仰 22.5°，屏幕需同角度
        matrices.translate(0, 0.05, 0);

        final VertexConsumer consumer = vertexConsumers.getBuffer(MoreRenderLayers.getLight(texture, true));
        IDrawing.drawTexture(matrices, consumer, 0, 0, 0, CANVAS_W, CANVAS_H, 0, 0, 0, 1, 1, face, 0xFFFFFFFF, MAX_LIGHT_GLOWING);
        drawAdvertisement(matrices, vertexConsumers, face, entity);
        drawMarquee(matrices, vertexConsumers, face, entity);
        matrices.popPose();
    }

    // ─────────────────────────── 线路 / 站台 ───────────────────────────

    /**
     * PIDS 实际可用的站台 ID。
     * 优先用配置里存的；没配就按 MTR 的「自动检测附近站台」逻辑找最近的站台，
     * 再退一步按所在车站找最近的站台（PIDS 挂在站厅、非站台方块上时）。
     */
    private static Set<Long> resolvePlatformIds(BlockPidsBj.TileEntityBlockPidsBj entity) {
        final Set<Long> stored = entity.getPlatformIds();
        if (!stored.isEmpty()) {
            PLATFORM_CACHE.put(entity.getBlockPos().asLong(), stored);
            return stored;
        }
        final Set<Long> cached = PLATFORM_CACHE.get(entity.getBlockPos().asLong());
        if (cached != null) {
            return cached;
        }
        final long auto = entity.getPlatformId(ClientData.PLATFORMS, ClientData.DATA_CACHE);
        if (auto != 0) {
            return Collections.singleton(auto);
        }
        final Station station = RailwayData.getStation(ClientData.STATIONS, ClientData.DATA_CACHE, entity.getBlockPos());
        if (station != null) {
            Platform best = null;
            int bestDistance = Integer.MAX_VALUE;
            for (final Platform platform : ClientData.DATA_CACHE.requestStationIdToPlatforms(station.id).values()) {
                final int distance = platform.getMidPos().distManhattan(entity.getBlockPos());
                if (distance < bestDistance) {
                    bestDistance = distance;
                    best = platform;
                }
            }
            if (best != null) {
                return Collections.singleton(best.id);
            }
        }
        return Collections.emptySet();
    }

    private static final Map<Long, Set<Long>> PLATFORM_CACHE = new HashMap<>();

    private static Route findRoute(BlockPidsBj.TileEntityBlockPidsBj entity) {
        for (final long platformId : resolvePlatformIds(entity)) {
            for (final Route route : ClientData.ROUTES) {
                if (route.containsPlatformId(platformId)) {
                    return route;
                }
            }
        }
        return null;
    }

    /** 线路号 + 「号线」后缀 + 线路色；三级兜底，任一级能拿到就不显示空徽标。 */
    private static LineInfo lineInfo(BlockPidsBj.TileEntityBlockPidsBj entity) {
        final Route route = findRoute(entity);
        if (route != null) {
            return toLineInfo(route.name, route.color);
        }
        for (final long platformId : resolvePlatformIds(entity)) {
            final List<mtr.client.ClientCache.PlatformRouteDetails> details = ClientData.DATA_CACHE.requestPlatformIdToRoutes(platformId);
            if (details == null) {
                continue;
            }
            for (final mtr.client.ClientCache.PlatformRouteDetails detail : details) {
                if (detail != null) {
                    return toLineInfo(detail.routeName, detail.routeColor);
                }
            }
        }
        // 兜底：从本站在报到车的 routeId 反查线路
        for (final ScheduleEntry entry : allEntries(entity)) {
            final Route fromSchedule = ClientData.DATA_CACHE.routeIdMap.get(entry.routeId);
            if (fromSchedule != null) {
                return toLineInfo(fromSchedule.name, fromSchedule.color);
            }
        }
        return new LineInfo("", "号线", "Line", DEFAULT_LINE_COLOR);
    }

    /** 线路名形如 {@code 1号线} / {@code 机场线||...}：拆出数字与「号线」后缀。 */
    private static LineInfo toLineInfo(final String rawName, final int color) {
        final String raw = rawName == null ? "" : rawName;
        final String[] parts = raw.split("\\|", -1);
        final String cnRaw = Text.translatable(parts[0].trim()).getString().trim();
        final String enRaw = parts.length > 1 ? parts[1].trim() : "";
        final String number = cnRaw.replaceAll("[^0-9A-Za-z]", "").trim();
        final String chinese = cnRaw.replaceAll("[0-9A-Za-z]", "").trim();
        if (number.isEmpty()) {
            // 亦庄线 / 房山线 / 昌平线 这类没有数字的线路：整名当徽标文字
            final String latin = enRaw.isEmpty() ? cnRaw : Text.translatable(enRaw).getString().trim();
            return new LineInfo("", cnRaw, latin, color);
        }
        final String latin = enRaw.isEmpty() ? "Line " + number : Text.translatable(enRaw).getString().trim();
        return new LineInfo(number, chinese.isEmpty() ? "号线" : chinese, latin, color);
    }

    private record LineInfo(String number, String name, String latin, int color) {
    }

    // ─────────────────────────── 到站 ───────────────────────────

    /** 本站所有在报班次（不做时间过滤，首末班也要用）。 */
    private static List<ScheduleEntry> allEntries(BlockPidsBj.TileEntityBlockPidsBj entity) {
        final List<ScheduleEntry> list = new ArrayList<>();
        for (final long platformId : resolvePlatformIds(entity)) {
            final Set<ScheduleEntry> schedules = ClientData.SCHEDULES_FOR_PLATFORM.get(platformId);
            if (schedules != null) {
                list.addAll(schedules);
            }
        }
        list.sort(Comparator.comparingLong(entry -> entry.arrivalMillis));
        return list;
    }

    /** 本站待发的下一班（已过站超过 1 分钟、以及本站终到的车不显示）。 */
    private static List<ScheduleEntry> arrivals(BlockPidsBj.TileEntityBlockPidsBj entity) {
        final long now = System.currentTimeMillis();
        final List<ScheduleEntry> list = new ArrayList<>();
        for (final ScheduleEntry entry : allEntries(entity)) {
            if (entry.arrivalMillis + 60_000L < now) {
                continue;
            }
            final Route route = ClientData.DATA_CACHE.routeIdMap.get(entry.routeId);
            if (route != null && !route.platformIds.isEmpty()
                    && entry.currentStationIndex >= route.platformIds.size() - 1) {
                continue; // 本站终到，不算「本次列车」
            }
            list.add(entry);
        }
        return list;
    }

    private static String[] card(final List<ScheduleEntry> entries, int index) {
        if (index >= entries.size()) {
            return new String[]{"本次列车", "--", "分钟", "终点站", "--", ""};
        }
        final ScheduleEntry entry = entries.get(index);
        final String cars = entry.trainCars > 0 ? entry.trainCars + "编组" : "";
        final long remainingMs = entry.arrivalMillis - System.currentTimeMillis();
        // 到站 60 秒内（含已经到点/过点）：不再显示分钟数，改画「即将到达」。
        if (remainingMs <= 60_000L) {
            return new String[]{"本次列车", BjPidsPainter.IMMINENT,
                    Text.translatable("gui.use.pids.arriving").getString(), "终点站", destinationOf(entry), cars};
        }
        // 向上取整：1 分 10 秒显示 2 分钟（天津版同样是「够 1 分钟就算 1 分钟」）。
        final long minutes = (long) Math.ceil(remainingMs / 60000.0D);
        return new String[]{"本次列车", String.valueOf(minutes), "分钟", "终点站",
                destinationOf(entry), cars};
    }

    /**
     * 「仅显示首末车」的两行数据：{@code {首班车, HH:mm, 终点站}} / {@code {末班车, HH:mm, 终点站}}。
     *
     * <p>时间取自玩家在 MTR 车辆段里配置的当日发车表：{@code Depot.departures} 是
     * 「当天 0 点起的毫秒数」列表，随 Depot 数据一起同步到客户端，是 MTR 3.6 里唯一一份
     * 真正覆盖整天的时刻数据。{@code ClientData.SCHEDULES_FOR_PLATFORM} 只包含当前正在模拟
     * 的列车的那一两趟行程（几分钟到一两个小时），用它取最早/最晚会把「首班车」显示成
     * 下午的某一班车 —— 这正是原来数据不对的原因。</p>
     *
     * <p>没有可用的车辆段发车表时整行显示 {@code --}：宁可空着，也不拿「已知最早/最晚」冒充首末班。</p>
     */

    /** UTC 当日毫秒 -> 本地当日毫秒（与 TJM 一致）。 */
    private static long toLocalMillisOfDay(long utcMillisOfDay) {
        final long offset = java.util.TimeZone.getDefault().getOffset(System.currentTimeMillis());
        return ((utcMillisOfDay + offset) % 86_400_000L + 86_400_000L) % 86_400_000L;
    }

    /** 用 UTC 时区格式化「本地当日毫秒」，避免二次时移。 */
    private static String formatMillisOfDay(int millisOfDay) {
        final java.text.SimpleDateFormat format = new java.text.SimpleDateFormat("HH:mm", java.util.Locale.ROOT);
        format.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));
        return format.format(new java.util.Date(millisOfDay));
    }

    private static String[][] firstLastRows(BlockPidsBj.TileEntityBlockPidsBj entity) {
        final Route route = findRoute(entity);
        final String destination = route == null ? "--" : terminalDestination(route, resolvePlatformIds(entity));
        final int[] bounds = route == null ? null : depotDepartureBounds(route);
        return new String[][]{
                firstLastRow("首班车", bounds == null ? -1 : bounds[0], destination),
                firstLastRow("末班车", bounds == null ? -1 : bounds[1], destination)
        };
    }

    /** 该线路所有「实时发车」车辆段的当日发车表里最早与最晚的一班（毫秒/天）。 */
    private static int[] depotDepartureBounds(final Route route) {
        int first = -1;
        int last = -1;
        for (final Depot depot : ClientData.DEPOTS) {
            if (depot == null || !depot.routeIds.contains(route.id)) {
                continue;
            }
            for (final int departure : depot.departures) {
                final int millisOfDay = (int) toLocalMillisOfDay(Math.floorMod(departure, 86_400_000));
                if (first < 0 || millisOfDay < first) {
                    first = millisOfDay;
                }
                if (millisOfDay > last) {
                    last = millisOfDay;
                }
            }
        }
        return first < 0 ? null : new int[]{first, last};
    }

    /**
     * 该站台的列车开往的终点站。MTR 的 {@link Route} 是单向的，站台在
     * {@code route.platformIds} 里位置之后的最后一站就是它这个方向的终点站
     * （环线用 MTR 自己的「顺时针 / 逆时针」文案）。
     */
    private static String terminalDestination(final Route route, final Set<Long> platformIds) {
        int index = 0;
        for (int i = 0; i < route.platformIds.size(); i++) {
            if (platformIds.contains(route.platformIds.get(i).platformId)) {
                index = i;
                break;
            }
        }
        try {
            String destination = ClientData.DATA_CACHE.getFormattedRouteDestination(route, index, "");
            final int bar = destination.indexOf('|');
            if (bar >= 0) {
                destination = destination.substring(0, bar);
            }
            destination = destination.trim();
            return destination.isEmpty() ? "--" : destination;
        } catch (Exception e) {
            return "--";
        }
    }

    private static String[] firstLastRow(final String label, final int millisOfDay, final String destination) {
        if (millisOfDay < 0) {
            return new String[]{label, "--", "--"};
        }
        final String time = String.format(Locale.ROOT, "%02d:%02d", (millisOfDay / 3_600_000) % 24, (millisOfDay / 60_000) % 60);
        return new String[]{label, time, destination};
    }

    private static String destinationOf(final ScheduleEntry entry) {
        final Route route = ClientData.DATA_CACHE.routeIdMap.get(entry.routeId);
        if (route == null) {
            return "--";
        }
        try {
            // 与 MTR 自身 PIDS 一致：用班次的站序，而不是列表下标；目的地可能带「|」分行
            String destination = ClientData.DATA_CACHE.getFormattedRouteDestination(route, entry.currentStationIndex, "");
            final int bar = destination.indexOf('|');
            if (bar >= 0) {
                destination = destination.substring(0, bar);
            }
            destination = destination.trim();
            return destination.isEmpty() ? "--" : destination;
        } catch (Exception e) {
            return "--";
        }
    }

    // ─────────────────────────── 滚动条 / 广告 ───────────────────────────

    private static final float MQ_X = 736F;
    private static final float MQ_Y = 650F;
    private static final float MQ_W = 1184F;
    private static final float MQ_H = 234F;
    /** 走字屏相对背板的 Z 偏移，避免与背板共面导致深度冲突 */
    private static final float MQ_Z = -0.1F;
    /** 滚动速度：像素/游戏刻（20 tick/s 下约 60 px/s，与天津版一致）。 */
    private static final float MQ_SPEED_PX_PER_TICK = 3F;
    /** 字号按条带高度定：0.47 × 234 ≈ 110px（原来 70px 太小）。 */
    private static final int MQ_FONT_SIZE = Math.round(MQ_H * 0.47F);
    private final boolean rotate90;
    private final boolean doubleSided;

    /**
     * 每块牌子的走字条状态（对齐天津版 {@code ScrollingText} 的有状态做法）：
     * 用 {@link MTRClient#getGameTick()} 驱动而非墙钟，换文案/换页时把 ticksOffset 归零；
     * 状态只放在客户端渲染器里，绝不进公共 TileEntity，避免服务端类校验崩服。
     */
    private static final class MarqueeState {
        private String message = null;
        private ResourceLocation texture = null;
        private int stripH = 0;
        private float ticksOffset = MTRClient.getGameTick();

        void changeImage(final String message) {
            if (!message.equals(this.message)) {
                this.message = message;
                this.texture = BjPidsTextures.marquee(message, (int) MQ_W, MQ_FONT_SIZE);
                this.stripH = BjPidsTextures.heightOf(this.texture);
                this.ticksOffset = MTRClient.getGameTick();
            }
        }
    }

    private static final Map<net.minecraft.core.BlockPos, MarqueeState> MARQUEE_STATES = new HashMap<>();
    /** 一张广告至少停留 60 tick（3 秒），避免文案极短时一帧一换。 */
    private static final float MIN_AD_TICKS = 60F;

    /** 滚动条：文字自下而上平移，只画落在条带内的那一截（方向保持竖向，不随天津版横滚）。 */
    private void drawMarquee(final PoseStack matrices, final MultiBufferSource vertexConsumers,
                             final Direction facing, final BlockPidsBj.TileEntityBlockPidsBj entity) {
        final String message = marqueeMessage(entity);
        final MarqueeState state = MARQUEE_STATES.computeIfAbsent(entity.getBlockPos().immutable(), key -> new MarqueeState());
        state.changeImage(message);
        if (state.texture == null || state.stripH <= 0) {
            return;
        }

        final float elapsedTicks = MTRClient.getGameTick() - state.ticksOffset;
        final float totalScroll = state.stripH + MQ_H;
        final float cycleTicks = Math.max(MIN_AD_TICKS, totalScroll / MQ_SPEED_PX_PER_TICK);
        // 滚完一轮（并满足最短停留）才翻到下一张广告，换页后从 0 重新计时
        if (elapsedTicks >= cycleTicks) {
            state.ticksOffset = MTRClient.getGameTick();
            nextSlide(entity, currentCategory(entity));
            return;
        }

        final float scroll = Math.min(elapsedTicks * MQ_SPEED_PX_PER_TICK, totalScroll);
        // 条带顶边：scroll=0 时整条在条带底边之外（从下往上进场），scroll 增大则整体上移
        final float y0 = MQ_Y + MQ_H - scroll;
        // 只画落在 [MQ_Y, MQ_Y + MQ_H] 里的那一截，避免文字盖到广告区/边框上
        final float top = Math.max(MQ_Y, y0);
        final float bottom = Math.min(MQ_Y + MQ_H, y0 + state.stripH);
        if (bottom <= top) {
            return;
        }
        final float v1 = (top - y0) / state.stripH;
        final float v2 = (bottom - y0) / state.stripH;
        final VertexConsumer consumer = vertexConsumers.getBuffer(MoreRenderLayers.getLight(state.texture, true));
        IDrawing.drawTexture(matrices, consumer, MQ_X, top, MQ_Z, MQ_X + MQ_W, bottom, MQ_Z,
                0, v1, 1, v2, facing, 0xFFFFFFFF, MAX_LIGHT_GLOWING);
    }

    /**
     * 翻到下一张广告：同一类别内顺延，这一类播完就回到第一张，
     * 若在配置里选了多个类别，则同时轮到下一个类别（与天津版 {@code nextSlide} 一致）。
     */
    private static void nextSlide(final BlockPidsBj.TileEntityBlockPidsBj entity, final BlockPidsBj.Category category) {
        if (category == null || category.isEmpty()) {
            return;
        }
        final int advertisementIndex = Math.max(0, entity.getAdvertisementIndex());
        if (advertisementIndex + 1 < category.size()) {
            entity.setAdvertisementIndex(advertisementIndex + 1);
            return;
        }
        entity.setAdvertisementIndex(0);
        final BlockPidsBj.LongAdderList selected = entity.getCategories();
        if (selected.size() > 1) {
            final int categoryIndex = Math.floorMod(entity.getCategoryIndex(), selected.size());
            entity.setCategoryIndex((categoryIndex + 1) % selected.size());
        }
    }

    private static final float AD_X = 736F;
    private static final float AD_Y = 0F;
    private static final float AD_W = 1184F;
    private static final float AD_H = 642F;
    /** 广告面相对背板的 Z 偏移，避免与背板共面导致深度冲突（表现为噪点/摩尔纹） */
    private static final float AD_Z = -0.1F;

    /** 右侧广告区：有广告就整张铺满，没有则留底板原样。 */
    private void drawAdvertisement(final PoseStack matrices, final MultiBufferSource vertexConsumers,
                                   final Direction facing, final BlockPidsBj.TileEntityBlockPidsBj entity) {
        final BlockPidsBj.Advertisement advertisement = resolveAdvertisement(entity);
        if (advertisement == null) {
            return;
        }
        // 资源包里没有这张图时返回 null：宁可不画，也不要用未注册贴图画成黑紫
        final ResourceLocation texture = BjPidsAds.textureFor(advertisement);
        if (texture == null) {
            return;
        }
        final VertexConsumer consumer = vertexConsumers.getBuffer(MoreRenderLayers.getLight(texture, false));
        IDrawing.drawTexture(matrices, consumer, AD_X, AD_Y, AD_Z, AD_X + AD_W, AD_Y + AD_H, AD_Z,
                0, 0, 1, 1, facing, 0xFFFFFFFF, MAX_LIGHT_GLOWING);
    }

    private static BlockPidsBj.Advertisement resolveAdvertisement(final BlockPidsBj.TileEntityBlockPidsBj entity) {
        final BlockPidsBj.Category category = currentCategory(entity);
        if (category == null || category.isEmpty()) {
            entity.advertisement = null;
            return null;
        }
        // 以存下来的类别 + 广告下标为准；对象只做缓存，换了选择/同步了 NBT 就重新取
        final int index = Math.floorMod(entity.getAdvertisementIndex(), category.size());
        final BlockPidsBj.Advertisement stored = category.get(index);
        if (entity.advertisement != stored) {
            entity.advertisement = stored;
        }
        return stored;
    }

    private static BlockPidsBj.Category currentCategory(final BlockPidsBj.TileEntityBlockPidsBj entity) {
        try {
            final BlockPidsBj.LongAdderList selected = entity.getCategories();
            if (BlockPidsBj.CATEGORIES.isEmpty() || selected.isEmpty()) {
                return null;
            }
            // 存档里的下标可能越界（服务端换了资源包/删了类别），夹到合法范围
            final int index = Math.floorMod(entity.getCategoryIndex(), selected.size());
            return BlockPidsBj.CATEGORIES.get(selected.getLong(index));
        } catch (Exception e) {
            return null;
        }
    }

    private static String marqueeMessage(final BlockPidsBj.TileEntityBlockPidsBj entity) {
        final BlockPidsBj.Advertisement advertisement = resolveAdvertisement(entity);
        if (advertisement != null && advertisement.text() != null) {
            final String text = advertisement.text().getString().trim();
            if (!text.isEmpty()) {
                return text;
            }
        }
        return Text.translatable("gui.use.pids_welcome").getString();
    }

    /** 单面版：只画朝向面。 */
    public static class Single extends RenderPidsBj<BlockPidsBjSingle.TileEntityBlockPidsBjSingle> {
        public Single(net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context context) {
            super(context, false, false);
        }
    }
}
