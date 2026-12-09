package younin.use.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import mtr.client.IDrawing;
import mtr.mappings.BlockEntityRendererMapper;
import mtr.render.MoreRenderLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import younin.use.block.BlockDisplayWall;
import younin.use.client.DisplayWallTextures;

import static mtr.render.RenderTrains.MAX_LIGHT_GLOWING;

/**
 * 显示屏（出入口、墙上）：底色 + 2 px 黑边 + 文字从下往上滚动（12 秒/行）。
 * 连块时按所在位置切 UV，两张文字图上下衔接并裁剪到面板范围。
 */
public class RenderDisplayWall extends BlockEntityRendererMapper<BlockDisplayWall.Tile> {

    private static final float SMALL_OFFSET = 0.001F;
    private static final float PANEL_HALF_HEIGHT = 0.25F;   // 0.5 格高
    private static final long CYCLE_MS = 12000L;

    public RenderDisplayWall(net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context context) {
        super(context.getBlockEntityRenderDispatcher());
    }

    @Override
    public void render(BlockDisplayWall.Tile entity, float tickDelta, PoseStack matrices, MultiBufferSource vertexConsumers, int light, int overlay) {
        final Level level = entity.getLevel();
        if (level == null) {
            return;
        }
        final BlockPos pos = entity.getBlockPos();
        final BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof BlockDisplayWall)) {
            return;
        }
        final Direction facing = state.getValue(BlockDisplayWall.FACING);
        final int left = length(level, pos, facing, false);
        final int right = length(level, pos, facing, true);
        final int total = Math.max(1, left + right - 1);
        final float u0 = (float) (left - 1) / total;
        final float u1 = (float) left / total;

        final ResourceLocation texture = DisplayWallTextures.of(entity.getText(), entity.getTextColor(), total);

        matrices.pushPose();
        matrices.translate(0.5, 0.5, 0.5);
        matrices.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
        matrices.mulPose(Axis.ZP.rotationDegrees(180));
        matrices.translate(0, 0, 0.5F - SMALL_OFFSET);

        // 底色 + 黑色边框：直接按面板范围画整张不透明图
        IDrawing.drawTexture(matrices, vertexConsumers.getBuffer(MoreRenderLayers.getLight(DisplayWallTextures.blank(), false)),
                -0.5F, -PANEL_HALF_HEIGHT, 0F, 0.5F, PANEL_HALF_HEIGHT, 0F,
                u0, 0F, u1, 1F, facing, entity.getBgColor(), MAX_LIGHT_GLOWING);

        // 文字：两张图上下衔接，按周期上移并裁剪
        final float progress = (float) ((System.currentTimeMillis() % CYCLE_MS) / (double) CYCLE_MS);
        final float offset = progress * PANEL_HALF_HEIGHT * 2F;
        for (int copy = 0; copy < 2; copy++) {
            final float baseY = PANEL_HALF_HEIGHT - offset - copy * PANEL_HALF_HEIGHT * 2F;
            drawClipped(matrices, vertexConsumers, texture, facing, u0, u1, baseY);
        }
        matrices.popPose();
    }

    /** 把一张 1:1 的文字图放在 [baseY - 半高, baseY + 半高]，超出面板的部分按比例裁掉。 */
    private static void drawClipped(PoseStack matrices, MultiBufferSource vertexConsumers, ResourceLocation texture,
                                    Direction facing, float u0, float u1, float baseY) {
        final float top = Math.min(PANEL_HALF_HEIGHT, baseY + PANEL_HALF_HEIGHT);
        final float bottom = Math.max(-PANEL_HALF_HEIGHT, baseY - PANEL_HALF_HEIGHT);
        if (top <= bottom) {
            return;
        }
        final float full = PANEL_HALF_HEIGHT * 2F;
        final float v0 = (baseY + PANEL_HALF_HEIGHT - top) / full;
        final float v1 = (baseY + PANEL_HALF_HEIGHT - bottom) / full;
        IDrawing.drawTexture(matrices, vertexConsumers.getBuffer(MoreRenderLayers.getLight(texture, true)),
                -0.5F, bottom, 0F, 0.5F, top, 0F, u0, v0, u1, v1,
                facing, 0xFFFFFFFF, MAX_LIGHT_GLOWING);
    }

    private static int length(Level level, BlockPos pos, Direction facing, boolean clockwise) {
        int count = 1;
        final BlockState origin = level.getBlockState(pos);
        while (true) {
            final BlockState other = level.getBlockState(pos.relative(clockwise ? facing.getClockWise() : facing.getCounterClockWise(), count));
            if (other.getBlock() == origin.getBlock() && other.getValue(BlockDisplayWall.FACING) == facing) {
                count++;
            } else {
                return count;
            }
        }
    }
}
