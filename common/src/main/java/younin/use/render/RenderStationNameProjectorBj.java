package younin.use.render;

import com.mojang.blaze3d.vertex.PoseStack;
import mtr.block.IBlock;
import mtr.client.ClientData;
import mtr.client.IDrawing;
import mtr.data.IGui;
import mtr.data.RailwayData;
import mtr.data.Station;
import mtr.mappings.BlockEntityMapper;
import mtr.mappings.BlockEntityRendererMapper;
import mtr.mappings.Text;
import mtr.mappings.UtilitiesClient;
import mtr.render.RenderTrains;
import mtr.render.StoredMatrixTransformations;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import younin.use.block.BlockStationNameProjectorBj;
import younin.use.client.BjProjectorTextures;

import static mtr.data.IGui.ARGB_BLACK;
import static mtr.data.IGui.MAX_LIGHT_GLOWING;

/**
 * 站名投影仪（北京）：从 TJM 移植，纯黑文字、不显示英文，读 MTR 站点数据站名；
 * 牌面只显示站名本身（去掉末尾的「站」字）。
 *
 * <p>两个版本共用本渲染器：{@code line22=false} 用钟齐志莽行书（原版）；
 * {@code line22=true} 用演示春风楷加粗（22 号线版）。</p>
 */
public class RenderStationNameProjectorBj<T extends BlockEntityMapper> extends BlockEntityRendererMapper<T> {

    private final boolean line22;

    public RenderStationNameProjectorBj(BlockEntityRendererProvider.Context context) {
        this(context, false);
    }

    public RenderStationNameProjectorBj(BlockEntityRendererProvider.Context context, boolean line22) {
        super(context.getBlockEntityRenderDispatcher());
        this.line22 = line22;
    }

    @Override
    public void render(T entity, float tickDelta, PoseStack matrices, MultiBufferSource vertexConsumers, int light, int overlay) {
        final Level world = entity.getLevel();
        if (world == null) {
            return;
        }

        final BlockPos pos = entity.getBlockPos();
        final BlockState state = world.getBlockState(pos);
        final Direction facing = IBlock.getStatePropertySafe(state, HorizontalDirectionalBlock.FACING);
        final int scale = IBlock.getStatePropertySafe(state, BlockStationNameProjectorBj.SCALE);

        final StoredMatrixTransformations storedMatrixTransformations = new StoredMatrixTransformations();
        storedMatrixTransformations.add(matricesNew -> {
            matricesNew.translate(0.5 + pos.getX(), 0.5 + pos.getY(), 0.5 + pos.getZ());
            UtilitiesClient.rotateYDegrees(matricesNew, -facing.toYRot());
            UtilitiesClient.rotateZDegrees(matricesNew, 180);
            matricesNew.translate(0, 0, 0.5 - IGui.SMALL_OFFSET);
            matricesNew.scale(scale, scale, scale);
        });

        final Station station = RailwayData.getStation(ClientData.STATIONS, ClientData.DATA_CACHE, pos);
        final String name = stationName(station);
        RenderTrains.scheduleRender(line22 ? BjProjectorTextures.of22(name) : BjProjectorTextures.of(name), false, RenderTrains.QueuedRenderLayer.EXTERIOR, (matricesNew, vertexConsumer) -> {
            storedMatrixTransformations.transform(matricesNew);
            // 用 ARGB_BLACK 作为顶点色：MTR 会把贴图 RGB 与该颜色相乘，
            // 这样即使白字贴图在天空光下也不会被染成浅蓝，强制输出纯黑。
            // 贴图内字高占比由 1/4 提到 1/2，这里把绘制矩形等比减半（10x1 -> 5x0.5），
            // 视觉大小保持不变，但同样的字拿到了双倍源像素，放大后更清晰。
            IDrawing.drawTexture(matricesNew, vertexConsumer, -2.5F, -0.25F, 5, 0.5F, 0, 0, 1, 1, facing, ARGB_BLACK, MAX_LIGHT_GLOWING);
            matricesNew.popPose();
        });
    }

    /** 取 MTR 站名中文部分（去掉「|英文」），并去掉末尾的「站」字只留站名；无数据时用「未命名」。 */
    private static String stationName(Station station) {
        final String raw = station == null ? Text.translatable("gui.mtr.untitled").getString() : station.name;
        final String cn = raw.split("\\|", -1)[0].trim();
        String name = cn.isEmpty() ? Text.translatable("gui.mtr.untitled").getString() : cn;
        while (name.endsWith("站") && name.length() > 1) {
            name = name.substring(0, name.length() - 1).trim();
        }
        return name;
    }
}
