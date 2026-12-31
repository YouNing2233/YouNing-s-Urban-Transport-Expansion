package younin.use.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import mtr.block.BlockRouteSignBase;
import mtr.block.BlockStationNameBase;
import mtr.block.IBlock;
import mtr.client.ClientData;
import mtr.client.IDrawing;
import mtr.data.IGui;
import mtr.data.Platform;
import mtr.data.Route;
import mtr.data.Station;
import mtr.mappings.BlockEntityRendererMapper;
import mtr.render.MoreRenderLayers;
import mtr.render.RenderTrains;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import younin.use.block.BlockStationNameBj22;
import younin.use.client.StationNameTextures;

import java.util.ArrayList;
import java.util.List;

/**
 * 站名牌（北京、22号线）渲染器：照搬天津站名牌——只在 LEFT 半格把 1.5 格宽 × 1 格高的
 * 动态贴图画在正面（跨两格）。
 *
 * <p>数据：platformId（刷子选站台）→ 经过该站台的非隐藏线路（按颜色排序、非终点方向）→
 * 站名 = 站台所属站；色条 = 各线路色；下方文字 = 「下一站 XXX」/「终点站」。</p>
 */
public class RenderStationNameBj22 extends BlockEntityRendererMapper<BlockRouteSignBase.TileEntityRouteSignBase> implements IGui {

    private static final float SMALL_OFFSET = 0.001F;
    private static final String CIRCULAR_MARKER = "temp_circular_marker";

    public RenderStationNameBj22(BlockEntityRendererProvider.Context context) {
        super(context.getBlockEntityRenderDispatcher());
    }

    @Override
    public void render(BlockRouteSignBase.TileEntityRouteSignBase entity, float tickDelta, PoseStack matrices,
                       MultiBufferSource vertexConsumers, int light, int overlay) {
        if (!(entity instanceof BlockStationNameBj22.Tile tile)) {
            return;
        }
        final Level level = entity.getLevel();
        if (level == null) {
            return;
        }
        final BlockPos pos = entity.getBlockPos();
        final BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof BlockStationNameBj22)) {
            return;
        }
        if (IBlock.getStatePropertySafe(state, IBlock.SIDE) == IBlock.EnumSide.RIGHT) {
            return;
        }
        if (RenderTrains.shouldNotRender(pos, RenderTrains.maxTrainRenderDistance, null)) {
            return;
        }
        final Direction facing = IBlock.getStatePropertySafe(state, BlockStationNameBase.FACING);

        long platformId = tile.getPlatformId();
        if (platformId == 0) {
            final var other = level.getBlockEntity(tile.partnerPos());
            if (other instanceof BlockStationNameBj22.Tile otherTile) {
                platformId = otherTile.getPlatformId();
            }
        }
        // 未选择站台 / 数据未就绪时不能直接 return：方块模型是 air，什么都不画就会变成
        // 「有碰撞箱但透明」的隐形方块。这里改为画一张占位牌面，选好站台后再换成真实内容。
        ResourceLocation texture = null;
        if (platformId != 0 && ClientData.DATA_CACHE != null) {
            final Station station = ClientData.DATA_CACHE.platformIdToStation.get(platformId);
            final Platform platform = ClientData.DATA_CACHE.platformIdMap.get(platformId);
            if (station != null || platform != null) {
                final String[] namePair = bilingual(station != null ? station.name : platform.name);

                final List<String> nextCn = new ArrayList<>();
                final List<String> nextEn = new ArrayList<>();
                final List<Integer> colors = new ArrayList<>();
                if (ClientData.ROUTES != null) {
                    final List<Route> routes = new ArrayList<>();
                    for (final Route route : ClientData.ROUTES) {
                        if (route != null && !route.isHidden && route.containsPlatformId(platformId)) {
                            routes.add(route);
                        }
                    }
                    routes.sort((a, b) -> a.color == b.color ? a.compareTo(b) : a.color - b.color);
                    for (final Route route : routes) {
                        final int index = route.getPlatformIdIndex(platformId);
                        if (index < 0 || index >= route.platformIds.size() - 1) {
                            continue;
                        }
                        colors.add(route.color);
                        final Station next = ClientData.DATA_CACHE.platformIdToStation.get(route.platformIds.get(index + 1).platformId);
                        if (next != null && !next.name.isEmpty()) {
                            final String[] nextPair = bilingual(next.name);
                            if (!nextPair[0].isEmpty()) {
                                if (!nextCn.contains(nextPair[0])) {
                                    nextCn.add(nextPair[0]);
                                    if (!nextPair[1].isEmpty() && !nextEn.contains(nextPair[1])) {
                                        nextEn.add(nextPair[1]);
                                    }
                                }
                            } else if (!nextPair[1].isEmpty() && !nextEn.contains(nextPair[1])) {
                                nextEn.add(nextPair[1]);
                            }
                        }
                    }
                }
                // 中英双语与天津原版一致：中文大题 + 英文小题（由画布分行绘制）
                final String subCn;
                final String subEn;
                if (colors.isEmpty()) {
                    subCn = TERMINUS_CN;
                    subEn = TERMINUS_EN;
                } else {
                    subCn = nextCn.isEmpty() ? "" : NEXT_CN + String.join(" / ", nextCn);
                    subEn = nextEn.isEmpty() ? "" : NEXT_EN + String.join(" / ", nextEn);
                }

                texture = StationNameTextures.get(platformId, namePair[0], namePair[1], subCn, subEn, colors);
            }
        }
        if (texture == null) {
            texture = StationNameTextures.placeholder();
        }

        matrices.pushPose();
        matrices.translate(0.5, 1.0, 0.5);
        matrices.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
        matrices.mulPose(Axis.ZP.rotationDegrees(180));
        matrices.translate(-0.25, 0, 0.43F + SMALL_OFFSET * 2);
        final VertexConsumer vc = vertexConsumers.getBuffer(MoreRenderLayers.getExteriorTranslucent(texture));
        IDrawing.drawTexture(matrices, vc, 0, 0, 1.5F, 1F, 0, 0, 1, 1, facing, 0xFFFFFFFF, light);
        matrices.popPose();
    }

    /** 说明文字固定双语（不随客户端语言变化）：中文大题在上、英文小题在下。 */
    private static final String NEXT_CN = "下一站 ";
    private static final String NEXT_EN = "Next Station ";
    private static final String TERMINUS_CN = "终点站";
    private static final String TERMINUS_EN = "Terminal Station";

    /** MTR 站名/线路名是「中文|English」双语串，拆成 {中文, 英文}；没有英文段时英文为空。 */
    private static String[] bilingual(String raw) {
        if (raw == null) {
            return new String[]{"", ""};
        }
        String cn = "";
        String en = "";
        for (final String part : raw.split("\\|")) {
            final String piece = part.trim();
            if (piece.isEmpty()) {
                continue;
            }
            if (cn.isEmpty()) {
                cn = piece;
            } else if (en.isEmpty()) {
                en = piece;
            }
        }
        if (en.equals("上行") || en.equals("下行")) {
            en = "";
        }
        return new String[]{cn, en};
    }
}
