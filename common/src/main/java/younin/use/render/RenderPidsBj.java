package younin.use.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import mtr.block.IBlock;
import mtr.client.IDrawing;
import mtr.data.IGui;
import mtr.mappings.BlockEntityRendererMapper;
import mtr.render.MoreRenderLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import younin.use.block.BlockPidsBj;
import younin.use.block.BlockPidsBjSingle;
import younin.use.client.BjPidsPainter;
import younin.use.client.BjPidsTextures;
import net.minecraft.core.BlockPos;

/**
 * 北京地铁 PIDS 渲染器：整屏一张烘焙贴图。
 * 移植自天津地铁 MTR3 适配版（ZiYueCommentary，MIT）的 PIDS 渲染结构。
 */
public class RenderPidsBj<T extends BlockPidsBj.TileEntityBlockPidsBj> extends BlockEntityRendererMapper<T> implements IGui {
    private static final float CANVAS_W = 1920F;
    private static final float CANVAS_H = 885F;
    private static final float PX_PER_BLOCK = 1920F / (251F / 128F); // 与天津版同尺寸：画布 251px = 1.96 格

    public RenderPidsBj(net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context context) {
        this(context, true);
    }

    protected RenderPidsBj(net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context context, final boolean rotate90) {
        super(context.getBlockEntityRenderDispatcher());
        this.rotate90 = rotate90;
    }

    @Override
    public void render(T entity, float tickDelta, PoseStack matrices, MultiBufferSource vertexConsumers, int light, int overlay) {
        if (BlockPidsBj.CATEGORIES.isEmpty()) {
            younin.use.client.BjPidsAds.load(net.minecraft.client.Minecraft.getInstance().getResourceManager());
        }

        if (entity.getLevel() == null
                || !(entity.getLevel().getBlockState(entity.getBlockPos()).getBlock() instanceof younin.use.block.BlockPidsBj block)
                || !block.canStoreData(entity.getLevel(), entity.getBlockPos())) {
            return;
        }

        final Direction facing = IBlock.getStatePropertySafe(entity.getLevel().getBlockState(entity.getBlockPos()), BlockPidsBj.FACING);
        final java.util.List<mtr.data.ScheduleEntry> entries = arrivals(entity);
        final String lineNumber = lineNumber(entity);
        final String lineName = lineName(entity);
        final String[][] cards = new String[][]{card(entries, 0), card(entries, 1)};
        final ResourceLocation texture = BjPidsTextures.of(
                entity.getBlockPos().asLong() + "/" + lineNumber + "/" + lineColor(entity) + "/" + (entries.isEmpty() ? "" : entries.get(0).arrivalMillis / 60000L),
                BjPidsPainter.paintNormal(
                        new java.text.SimpleDateFormat("yyyy年M月d日", java.util.Locale.CHINA).format(new java.util.Date()),
                        new java.text.SimpleDateFormat("HH:mm", java.util.Locale.ROOT).format(new java.util.Date()),
                        lineNumber, lineName, lineColor(entity), cards, "", ""));

        matrices.pushPose();
        matrices.translate(0.5, 0.85, 0.5);
        matrices.mulPose(com.mojang.math.Axis.YP.rotationDegrees((rotate90 ? 90F : 0F) - facing.toYRot()));
        matrices.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(180));
        matrices.translate(-0.478, 0, -0.478);
        matrices.scale(1F / PX_PER_BLOCK, 1F / PX_PER_BLOCK, 1F / PX_PER_BLOCK);
        matrices.mulPose(com.mojang.math.Axis.XP.rotationDegrees(22.5F)); // 面板本身后仰 22.5°，屏幕需同角度
        matrices.translate(0, 0.05, 0);

        final VertexConsumer consumer = vertexConsumers.getBuffer(MoreRenderLayers.getLight(texture, true));
        IDrawing.drawTexture(matrices, consumer, 0, 0, 0, CANVAS_W, CANVAS_H, 0, 0, 0, 1, 1, facing, 0xFFFFFFFF, MAX_LIGHT_GLOWING);
        drawAdvertisement(matrices, vertexConsumers, facing, entity);
        drawMarquee(matrices, vertexConsumers, facing, entity);
        matrices.popPose();
    }

    private static java.util.List<mtr.data.ScheduleEntry> arrivals(BlockPidsBj.TileEntityBlockPidsBj entity) {
        final java.util.List<mtr.data.ScheduleEntry> list = new java.util.ArrayList<>();
        final java.util.Set<Long> platformIds = entity.getPlatformIds();
        final java.util.Map<Long, java.util.Set<mtr.data.ScheduleEntry>> all = mtr.client.ClientData.SCHEDULES_FOR_PLATFORM;
        final long now = System.currentTimeMillis();
        for (final java.util.Map.Entry<Long, java.util.Set<mtr.data.ScheduleEntry>> e : all.entrySet()) {
            if (!platformIds.contains(e.getKey())) {
                continue;
            }
            for (final mtr.data.ScheduleEntry entry : e.getValue()) {
                if (entry.arrivalMillis >= now) {
                    list.add(entry);
                }
            }
        }
        list.sort(java.util.Comparator.comparingLong(entry -> entry.arrivalMillis));
        return list;
    }

    private static mtr.data.Route route(BlockPidsBj.TileEntityBlockPidsBj entity) {
        final java.util.Set<Long> platformIds = entity.getPlatformIds();
        for (final mtr.data.Route route : mtr.client.ClientData.ROUTES) {
            for (final long platformId : platformIds) {
                if (route.containsPlatformId(platformId)) {
                    return route;
                }
            }
        }
        return null;
    }

    private static final float MQ_X = 736F;
    private static final float MQ_Y = 650F;
    private static final float MQ_W = 1184F;
    private static final float MQ_H = 234F;
    private static final float MQ_STRIP_H = 68F;
    private static final long MQ_PERIOD_MS = 8000L;
    private final boolean rotate90;

    private static final int MQ_FONT_SIZE = 70;
    private static final float MQ_SPEED_PX_PER_S = 30F;

    /** 滚动条：文字自下而上平移，两段拼接循环。 */

    private static BlockPidsBj.Advertisement resolveAdvertisement(final BlockPidsBj.TileEntityBlockPidsBj entity) {
        if (entity.advertisement != null) {
            return entity.advertisement;
        }
        final BlockPidsBj.Category category = currentCategory(entity);
        if (category == null || category.isEmpty()) {
            return null;
        }
        final int index = Math.max(0, entity.getAdvertisementIndex()) % category.size();
        entity.advertisement = category.get(index);
        return entity.advertisement;
    }

    private static BlockPidsBj.Category currentCategory(final BlockPidsBj.TileEntityBlockPidsBj entity) {
        try {
            if (BlockPidsBj.CATEGORIES.isEmpty() || entity.getCategories().isEmpty()) {
                return null;
            }
            return BlockPidsBj.CATEGORIES.get(entity.getCategories().getLong(entity.getCategoryIndex()));
        } catch (Exception e) {
            return null;
        }
    }

    private void drawMarquee(final com.mojang.blaze3d.vertex.PoseStack matrices, final MultiBufferSource vertexConsumers,
                             final Direction facing, final BlockPidsBj.TileEntityBlockPidsBj entity) {
        final String message = marqueeMessage(entity);
        final ResourceLocation texture = BjPidsTextures.marquee(message, MQ_FONT_SIZE);
        final com.mojang.blaze3d.vertex.VertexConsumer consumer =
                vertexConsumers.getBuffer(MoreRenderLayers.getLight(texture, true));
        final BlockPidsBj.Category category = currentCategory(entity);
        if (category != null && category.size() > 1) {
            final long cycleNow = System.currentTimeMillis() / Math.max(1L, (long) ((BjPidsTextures.heightOf(texture) + MQ_H) / MQ_SPEED_PX_PER_S * 1000F));
            final long[] last = LAST_CYCLE.computeIfAbsent(entity.getBlockPos().immutable(), key -> new long[]{cycleNow});
            if (last[0] != cycleNow) {
                last[0] = cycleNow;
                final int next = (entity.getAdvertisementIndex() + 1) % category.size();
                entity.setAdvertisementIndex(next);
                entity.advertisement = category.get(next);
            }
        }
        final int stripH = BjPidsTextures.heightOf(texture);
        final long cycleMs = Math.max(1L, (long) ((stripH + MQ_H) / MQ_SPEED_PX_PER_S * 1000F));
        final float progress = (System.currentTimeMillis() % cycleMs) / (float) cycleMs;
        final float scroll = progress * (stripH + MQ_H);
        final float y0 = MQ_Y + MQ_H - scroll;
        IDrawing.drawTexture(matrices, consumer, MQ_X, y0, 0, MQ_X + MQ_W, y0 + stripH, 0,
                0, 0, 1, 1, facing, 0xFFFFFFFF, MAX_LIGHT_GLOWING);
    }

    private static final java.util.Map<net.minecraft.core.BlockPos, long[]> LAST_CYCLE = new java.util.HashMap<>();

    private static final float AD_X = 736F;
    private static final float AD_Y = 0F;
    private static final float AD_W = 1184F;
    private static final float AD_H = 642F;

    /** 右侧广告区：有广告就整张铺满，没有则留底板原样。 */
    private void drawAdvertisement(final com.mojang.blaze3d.vertex.PoseStack matrices,
                                   final MultiBufferSource vertexConsumers, final Direction facing,
                                   final BlockPidsBj.TileEntityBlockPidsBj entity) {
        final BlockPidsBj.Advertisement advertisement = resolveAdvertisement(entity);
        if (advertisement == null || advertisement.image() == null) {
            return;
        }
        final VertexConsumer consumer = vertexConsumers.getBuffer(MoreRenderLayers.getLight(advertisement.image(), false));
        IDrawing.drawTexture(matrices, consumer, AD_X, AD_Y, 0, AD_X + AD_W, AD_Y + AD_H, 0,
                0, 0, 1, 1, facing, 0xFFFFFFFF, MAX_LIGHT_GLOWING);
    }

    private static String marqueeMessage(final BlockPidsBj.TileEntityBlockPidsBj entity) {
        final BlockPidsBj.Advertisement advertisement = resolveAdvertisement(entity);
        if (advertisement != null && advertisement.text() != null) {
            final String text = advertisement.text().getString().trim();
            if (!text.isEmpty()) {
                return text;
            }
        }
        return mtr.mappings.Text.translatable("gui.use.pids_welcome").getString();
    }

    private static int lineColor(BlockPidsBj.TileEntityBlockPidsBj entity) {
        for (final mtr.data.Route route : mtr.client.ClientData.ROUTES) {
            for (final long platformId : entity.getPlatformIds()) {
                if (route.containsPlatformId(platformId)) {
                    return route.color;
                }
            }
        }
        return 0x00A0E9;
    }

    private static String lineNumber(BlockPidsBj.TileEntityBlockPidsBj entity) {
        final mtr.data.Route route = route(entity);
        return route == null || route.name == null ? "" : route.name.replaceAll("[^0-9]", "");
    }

    private static String lineName(BlockPidsBj.TileEntityBlockPidsBj entity) {
        final mtr.data.Route route = route(entity);
        if (route == null) {
            return "号线";
        }
        final String name = mtr.mappings.Text.translatable(route.name == null ? "" : route.name).getString();
        final String trimmed = name == null ? "" : name.trim();
        return trimmed.isEmpty() ? "号线" : trimmed;
    }

    private static String[] card(java.util.List<mtr.data.ScheduleEntry> entries, int index) {
        if (index >= entries.size()) {
            return new String[]{"本次列车", "--", "分钟", "终点站", "--", ""};
        }
        final mtr.data.ScheduleEntry entry = entries.get(index);
        final long minutes = Math.max(0, (entry.arrivalMillis - System.currentTimeMillis()) / 60000L);
        final mtr.data.Route route = mtr.client.ClientData.DATA_CACHE.routeIdMap.get(entry.routeId);
        String destination = "";
        if (route != null) {
            try {
                final int platformIndex = index;
                destination = mtr.client.ClientData.DATA_CACHE.getFormattedRouteDestination(route, entry.currentStationIndex, "").split("\\|")[0];
            } catch (Exception ignored) {
            }
        }
        return new String[]{"本次列车", String.valueOf(minutes), "分钟", "终点站", destination, entry.trainCars + "编组"};
    }

    /** 单面版：只画朝向面。 */
    public static class Single extends RenderPidsBj<BlockPidsBjSingle.TileEntityBlockPidsBjSingle> {
        public Single(net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context context) {
            super(context, false);
            super(context);
        }
    }
}
