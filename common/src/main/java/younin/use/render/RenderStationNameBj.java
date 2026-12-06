package younin.use.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import mtr.client.ClientData;
import mtr.client.IDrawing;
import mtr.data.IGui;
import mtr.data.RailwayData;
import mtr.data.Route;
import mtr.data.Station;
import mtr.mappings.BlockEntityRendererMapper;
import mtr.mappings.Text;
import mtr.render.MoreRenderLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import younin.use.block.BlockStationNameBj;
import younin.use.client.BjSignPainter;
import younin.use.client.BjSignTextures;

import java.util.ArrayList;
import java.util.List;

/**
 * 站名（出入口、北京）：整块牌子烘焙成一张贴图，每格按 1/total 的 UV 切片绘制，
 * 与天津版（RenderStationNameEntranceTianjin）保持同样的排版与变换。
 * 移植自 ZiYueCommentary 的 Tianjin-Metro（MIT）。
 */
public class RenderStationNameBj extends BlockEntityRendererMapper<BlockStationNameBj.Tile> implements IGui {

    private static final float SMALL_OFFSET = 0.001F;

    public RenderStationNameBj(net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context context) {
        super(context.getBlockEntityRenderDispatcher());
    }

    @Override
    public void render(BlockStationNameBj.Tile entity, float tickDelta, PoseStack matrices, MultiBufferSource vertexConsumers, int light, int overlay) {
        final Level level = entity.getLevel();
        if (level == null) {
            return;
        }
        final BlockPos pos = entity.getBlockPos();
        final BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof BlockStationNameBj block)) {
            return;
        }
        final Direction facing = state.getValue(BlockStationNameBj.FACING);

        final int left = length(level, pos, facing, false);
        final int right = length(level, pos, facing, true);
        final int total = Math.max(1, left + right - 1);

        final Station station = RailwayData.getStation(ClientData.STATIONS, ClientData.DATA_CACHE, pos);
        final String cn = station == null ? Text.translatable("gui.mtr.untitled").getString() : Text.translatable(station.name).getString();
        final String en = station == null ? "" : englishName(station.name);

        final List<BlockStationNameBj.Style> styleList = new ArrayList<>();
        styleList.add(block.style);
        final List<BjSignPainter.Line> lines = new ArrayList<>();
        for (final Route route : ClientData.ROUTES) {
            boolean hit = false;
            for (final mtr.data.Platform platform : ClientData.PLATFORMS) {
                if (platform.containsPos(pos) && route.containsPlatformId(platform.id)) {
                    hit = true;
                    break;
                }
            }
            if (hit) {
                lines.add(new BjSignPainter.Line(routeNumber(route.name), routeEnglish(route.name), route.color));
            }
        }
        final String key = block.style + "|" + block.pinyin + "|" + total + "|" + cn + "|" + en + "|" + lines;
        final ResourceLocation texture = BjSignTextures.of(key, BjSignPainter.paint(block.style, block.pinyin, total, cn, en, lines));

        final float u0 = (float) (left - 1) / total;
        final float u1 = (float) left / total;

        matrices.pushPose();
        matrices.translate(0.5, 0.5, 0.5);
        matrices.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
        matrices.mulPose(Axis.ZP.rotationDegrees(180));
        matrices.translate(0, 0, 0.5F - SMALL_OFFSET);
        IDrawing.drawTexture(matrices, vertexConsumers.getBuffer(MoreRenderLayers.getLight(texture, true)),
                -0.5F, -0.5F, 0F, 0.5F, 0.5F, 0F, u0, 0F, u1, 1F,
                facing, 0xFFFFFFFF, MAX_LIGHT_GLOWING);
        matrices.popPose();
    }

    private static int length(Level level, BlockPos pos, Direction facing, boolean clockwise) {
        int length = 1;
        final BlockState origin = level.getBlockState(pos);
        while (true) {
            final BlockState other = level.getBlockState(pos.relative(clockwise ? facing.getClockWise() : facing.getCounterClockWise(), length));
            if (other.getBlock() == origin.getBlock() && other.getValue(BlockStationNameBj.FACING) == facing) {
                length++;
            } else {
                return length;
            }
        }
    }

    private static String englishName(String name) {
        final String[] parts = name.split("\\|");
        return parts.length > 1 ? parts[1].trim() + " Station" : "";
    }

    private static String routeNumber(String name) {
        final String cjk = name.split("\\|")[0];
        final StringBuilder digits = new StringBuilder();
        for (final char c : cjk.toCharArray()) {
            if (Character.isDigit(c) || Character.isLetter(c)) {
                digits.append(c);
            }
        }
        return digits.length() > 0 ? digits.toString() : cjk;
    }

    private static String routeEnglish(String name) {
        final String[] parts = name.split("\\|");
        return parts.length > 1 ? parts[1].trim() : "";
    }
}
