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

/**
 * 北京地铁 PIDS 渲染器：整屏一张烘焙贴图。
 * 移植自天津地铁 MTR3 适配版（ZiYueCommentary，MIT）的 PIDS 渲染结构。
 */
public class RenderPidsBj<T extends BlockPidsBj.TileEntityPidsBj> extends BlockEntityRendererMapper<T> implements IGui {
    private static final float CANVAS_W = 1920F;
    private static final float CANVAS_H = 885F;
    private static final float PX_PER_BLOCK = 1920F / 0.9375F;

    public RenderPidsBj(net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher dispatcher) {
        super(dispatcher);
    }

    @Override
    public void render(T entity, float tickDelta, PoseStack matrices, MultiBufferSource vertexConsumers, int light, int overlay) {
        if (!BlockPidsBj.canStoreData(entity.getLevel(), entity.getBlockPos())) {
            return;
        }

        final Direction facing = IBlock.getStatePropertySafe(entity.getLevel().getBlockState(entity.getBlockPos()), BlockPidsBj.FACING);
        final ResourceLocation texture = BjPidsTextures.of(entity.getBlockPos().asLong() + "/" + System.currentTimeMillis() / 5000L,
                BjPidsPainter.paintNormal("2026年1月1日", "00:00", "", "",
                new String[][]{{"本次列车", "0", "分钟", "终点站", "", ""}, {"本次列车", "0", "分钟", "终点站", "", ""}},
                "", "欢迎乘坐北京地铁"));

        matrices.pushPose();
        matrices.translate(0.5, 0.85, 0.5);
        matrices.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-facing.toYRot()));
        matrices.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(180));
        matrices.translate(-0.478, 0, -0.478);
        matrices.scale(1F / PX_PER_BLOCK, 1F / PX_PER_BLOCK, 1F / PX_PER_BLOCK);

        final VertexConsumer consumer = vertexConsumers.getBuffer(MoreRenderLayers.getLight(texture, true));
        IDrawing.drawTexture(matrices, consumer, 0, 0, 0, CANVAS_W, CANVAS_H, 0, 0, 0, 1, 1, facing, 0xFFFFFFFF, MAX_LIGHT_GLOWING);
        matrices.popPose();
    }

    /** 单面版：只画朝向面。 */
    public static class Single extends RenderPidsBj<BlockPidsBjSingle.TileEntityPidsBjSingle> {
        public Single(net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher dispatcher) {
            super(dispatcher);
        }
    }
}
