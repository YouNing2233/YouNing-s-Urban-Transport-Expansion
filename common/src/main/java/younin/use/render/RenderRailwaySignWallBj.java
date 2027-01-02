package younin.use.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import mtr.MTR;
import mtr.block.BlockStationNameBase;
import mtr.block.IBlock;
import mtr.client.CustomResources;
import mtr.client.IDrawing;
import mtr.data.IGui;
import mtr.mappings.BlockEntityRendererMapper;
import mtr.mappings.UtilitiesClient;
import mtr.render.RenderRailwaySign;
import mtr.render.RenderTrains;
import mtr.render.StoredMatrixTransformations;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import younin.use.block.BlockRailwaySignWallBj;

import static mtr.render.RenderRailwaySign.getMaxWidth;
import static mtr.render.RenderRailwaySign.getSign;

/**
 * 指示牌（北京、靠墙）单层/双层牌面渲染器。
 *
 * <p>坐标变换、背景板、逐格绘制流程完全照搬 TJM {@code RenderRailwaySignTianjin} /
 * {@code RenderRailwaySignTianjinDouble}，只把牌面内容绘制换成 MTR 原生
 * {@link RenderRailwaySign#drawSign}（不带天津专属标牌/字体），且不涉及吊杆渲染。</p>
 */
public final class RenderRailwaySignWallBj {

    private RenderRailwaySignWallBj() {
    }

    /** 单层靠墙指示牌渲染器。 */
    public static class Single extends BlockEntityRendererMapper<BlockRailwaySignWallBj.TileSingle> {
        public Single(BlockEntityRendererProvider.Context context) {
            super(context.getBlockEntityRenderDispatcher());
        }

        @Override
        public void render(BlockRailwaySignWallBj.TileSingle entity, float tickDelta, PoseStack matrices,
                           MultiBufferSource vertexConsumers, int light, int overlay) {
            final BlockGetter world = entity.getLevel();
            if (world == null) return;

            final BlockPos pos = entity.getBlockPos();
            final BlockState state = world.getBlockState(pos);
            if (!(state.getBlock() instanceof BlockRailwaySignWallBj block)) return;
            final String[] signIds = entity.getSignIds();
            if (signIds.length != block.length) return;

            final Direction facing = IBlock.getStatePropertySafe(state, BlockStationNameBase.FACING);

            int backgroundColor = 0;
            for (final String signId : signIds) {
                if (signId != null) {
                    final CustomResources.CustomSign sign = getSign(signId);
                    if (sign != null && sign.backgroundColor != 0) {
                        backgroundColor = sign.backgroundColor;
                        break;
                    }
                }
            }

            final StoredMatrixTransformations stored = new StoredMatrixTransformations();
            stored.add(matricesNew -> {
                matricesNew.translate(0.5 + pos.getX(), 0.53125 + pos.getY(), 0.5 + pos.getZ());
                UtilitiesClient.rotateYDegrees(matricesNew, -facing.toYRot());
                UtilitiesClient.rotateZDegrees(matricesNew, 180);
                matricesNew.translate(block.getXStart() / 16F - 0.5, 0, -0.0625 - IGui.SMALL_OFFSET * 2);
            });

            matrices.pushPose();
            matrices.translate(0.5, 0.53125, 0.5);
            UtilitiesClient.rotateYDegrees(matrices, -facing.toYRot());
            UtilitiesClient.rotateZDegrees(matrices, 180);
            matrices.translate(block.getXStart() / 16F - 0.5, 10, -0.0625 - IGui.SMALL_OFFSET * 2);

            final int bg = backgroundColor | IGui.ARGB_BLACK;
            RenderTrains.scheduleRender(new ResourceLocation(MTR.MOD_ID, "textures/block/white.png"), false,
                    RenderTrains.QueuedRenderLayer.LIGHT, (matricesNew, vertexConsumer) -> {
                        stored.transform(matricesNew);
                        IDrawing.drawTexture(matricesNew, vertexConsumer, 0, 0, IGui.SMALL_OFFSET,
                                0.5F * signIds.length, 0.5F, IGui.SMALL_OFFSET, facing, bg, IGui.MAX_LIGHT_GLOWING);
                        if (block.isMounted(state)) {
                            // 靠墙端把底板延伸到方块靠墙边界，使牌面与墙严丝合缝
                            IDrawing.drawTexture(matricesNew, vertexConsumer, -0.5F, 0, IGui.SMALL_OFFSET,
                                    0, 0.5F, IGui.SMALL_OFFSET, facing, bg, IGui.MAX_LIGHT_GLOWING);
                        }
                        matricesNew.popPose();
                    });
            for (int i = 0; i < signIds.length; i++) {
                if (signIds[i] != null) {
                    RenderRailwaySign.drawSign(matrices, vertexConsumers, stored, Minecraft.getInstance().font,
                            pos, signIds[i], 0.5F * i, 0, 0.5F,
                            getMaxWidth(signIds, i, false), getMaxWidth(signIds, i, true),
                            entity.getSelectedIds(), facing, bg, (textureId, x, y, size, flipTexture) ->
                                    RenderTrains.scheduleRender(new ResourceLocation(textureId.toString()), true,
                                            RenderTrains.QueuedRenderLayer.LIGHT_TRANSLUCENT, (matricesNew, vertexConsumer) -> {
                                                stored.transform(matricesNew);
                                                IDrawing.drawTexture(matricesNew, vertexConsumer, x, y, size, size,
                                                        flipTexture ? 1 : 0, 0, flipTexture ? 0 : 1, 1,
                                                        facing, -1, IGui.MAX_LIGHT_GLOWING);
                                                matricesNew.popPose();
                                            }));
                }
            }

            matrices.popPose();
        }

        @Override
        public boolean shouldRenderOffScreen(BlockRailwaySignWallBj.TileSingle entity) {
            return true;
        }
    }

    /** 双层靠墙指示牌渲染器：上下两行各绘一层。 */
    public static class Double extends BlockEntityRendererMapper<BlockRailwaySignWallBj.TileDouble> {
        public Double(BlockEntityRendererProvider.Context context) {
            super(context.getBlockEntityRenderDispatcher());
        }

        @Override
        public void render(BlockRailwaySignWallBj.TileDouble entity, float tickDelta, PoseStack matrices,
                           MultiBufferSource vertexConsumers, int light, int overlay) {
            final BlockGetter world = entity.getLevel();
            if (world == null) return;

            final BlockPos pos = entity.getBlockPos();
            final BlockState state = world.getBlockState(pos);
            if (!(state.getBlock() instanceof BlockRailwaySignWallBj block)) return;
            final String[][] signIds = entity.getSignIds2();
            if (signIds[0].length != block.length) return;

            final Direction facing = IBlock.getStatePropertySafe(state, BlockStationNameBase.FACING);

            final int[] backgroundColor = {0, 0};
            for (int i = 0; i < 2; i++) {
                for (final String signId : signIds[i]) {
                    if (signId != null) {
                        final CustomResources.CustomSign sign = getSign(signId);
                        if (sign != null && sign.backgroundColor != 0) {
                            backgroundColor[i] = sign.backgroundColor;
                            break;
                        }
                    }
                }
            }

            final StoredMatrixTransformations stored = new StoredMatrixTransformations();
            stored.add(matricesNew -> {
                matricesNew.translate(0.5 + pos.getX(), 0.5 + pos.getY(), 0.5 + pos.getZ());
                UtilitiesClient.rotateYDegrees(matricesNew, -facing.toYRot());
                UtilitiesClient.rotateZDegrees(matricesNew, 180);
                matricesNew.translate(block.getXStart() / 16F - 0.5, -0.5, -0.0625 - IGui.SMALL_OFFSET * 2);
            });

            matrices.pushPose();
            matrices.translate(0.5, 0, 0.5);
            UtilitiesClient.rotateYDegrees(matrices, -facing.toYRot());
            UtilitiesClient.rotateZDegrees(matrices, 180);
            matrices.translate(block.getXStart() / 16F - 0.5, 0.5, -0.0625 - IGui.SMALL_OFFSET * 2);

            final int[] bg = {backgroundColor[0] | IGui.ARGB_BLACK, backgroundColor[1] | IGui.ARGB_BLACK};
            RenderTrains.scheduleRender(new ResourceLocation(MTR.MOD_ID, "textures/block/white.png"), false,
                    RenderTrains.QueuedRenderLayer.LIGHT, (matricesNew, vertexConsumer) -> {
                        stored.transform(matricesNew);
                        IDrawing.drawTexture(matricesNew, vertexConsumer, 0, 0, IGui.SMALL_OFFSET,
                                0.5F * signIds[0].length, 0.5F, IGui.SMALL_OFFSET, facing, bg[0], IGui.MAX_LIGHT_GLOWING);
                        IDrawing.drawTexture(matricesNew, vertexConsumer, 0, 0.5F, IGui.SMALL_OFFSET,
                                0.5F * signIds[1].length, 1F, IGui.SMALL_OFFSET, facing, bg[1], IGui.MAX_LIGHT_GLOWING);
                        if (block.isMounted(state)) {
                            // 靠墙端把底板延伸到方块靠墙边界，使牌面与墙严丝合缝（上下两行各补一条）
                            IDrawing.drawTexture(matricesNew, vertexConsumer, -0.5F, 0, IGui.SMALL_OFFSET,
                                    0, 0.5F, IGui.SMALL_OFFSET, facing, bg[0], IGui.MAX_LIGHT_GLOWING);
                            IDrawing.drawTexture(matricesNew, vertexConsumer, -0.5F, 0.5F, IGui.SMALL_OFFSET,
                                    0, 1F, IGui.SMALL_OFFSET, facing, bg[1], IGui.MAX_LIGHT_GLOWING);
                        }
                        matricesNew.popPose();
                    });
            for (int i = 0; i < 2; i++) {
                for (int j = 0; j < signIds[i].length; j++) {
                    if (signIds[i][j] != null) {
                        RenderRailwaySign.drawSign(matrices, vertexConsumers, stored, Minecraft.getInstance().font,
                                pos, signIds[i][j], 0.5F * j, 0.5F * i, 0.5F,
                                getMaxWidth(signIds[i], j, false), getMaxWidth(signIds[i], j, true),
                                entity.getSelectedIdsList().get(i), facing, bg[i], (textureId, x, y, size, flipTexture) ->
                                        RenderTrains.scheduleRender(new ResourceLocation(textureId.toString()), true,
                                                RenderTrains.QueuedRenderLayer.LIGHT_TRANSLUCENT, (matricesNew, vertexConsumer) -> {
                                                    stored.transform(matricesNew);
                                                    IDrawing.drawTexture(matricesNew, vertexConsumer, x, y, size, size,
                                                            flipTexture ? 1 : 0, 0, flipTexture ? 0 : 1, 1,
                                                            facing, -1, IGui.MAX_LIGHT_GLOWING);
                                                    matricesNew.popPose();
                                                }));
                    }
                }
            }

            matrices.popPose();
        }

        @Override
        public boolean shouldRenderOffScreen(BlockRailwaySignWallBj.TileDouble entity) {
            return true;
        }
    }
}
