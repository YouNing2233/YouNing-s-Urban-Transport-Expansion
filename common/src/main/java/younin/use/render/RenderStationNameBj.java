package younin.use.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import mtr.client.ClientData;
import mtr.data.IGui;
import mtr.data.RailwayData;
import mtr.data.Route;
import mtr.data.Station;
import mtr.mappings.BlockEntityRendererMapper;
import mtr.mappings.Text;
import mtr.render.MoreRenderLayers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import younin.use.Use;
import younin.use.block.BlockStationNameBj;

import java.util.ArrayList;
import java.util.List;

/** 站名（出入口、北京）：index 0 画 logo + 站名，其后每格画一条线路。 */
public class RenderStationNameBj extends BlockEntityRendererMapper<BlockStationNameBj.Tile> implements IGui {

    private static final ResourceLocation LOGO = new ResourceLocation(Use.MOD_ID, "textures/block/logo_white.png");
    private static final int BLACK = 0xFF000000;
    private static final int NAVY = 0xFF2B3A5E;
    private static final int WHITE = 0xFFFFFFFF;

    private final BlockEntityRenderDispatcher dispatcher;

    public RenderStationNameBj(net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context context) {
        super(context.getBlockEntityRenderDispatcher());
        this.dispatcher = context.getBlockEntityRenderDispatcher();
    }

    @Override
    public void render(BlockStationNameBj.Tile entity, float tickDelta, PoseStack matrices, MultiBufferSource vertexConsumers, int light, int overlay) {
        final Level level = entity.getLevel();
        final BlockState state = entity.getBlockState();
        if (level == null || !(state.getBlock() instanceof BlockStationNameBj block)) {
            return;
        }
        final Direction facing = state.getValue(BlockStationNameBj.FACING);
        final BlockPos pos = entity.getBlockPos();

        int index = 0;
        for (int i = 1; i <= 16; i++) {
            final BlockState other = level.getBlockState(pos.relative(facing.getClockWise(), i));
            if (!(other.getBlock() instanceof BlockStationNameBj) || other.getValue(BlockStationNameBj.FACING) != facing) {
                break;
            }
            index++;
        }
        int after = 0;
        for (int i = 1; i <= 16; i++) {
            final BlockState other = level.getBlockState(pos.relative(facing.getCounterClockWise(), i));
            if (!(other.getBlock() instanceof BlockStationNameBj) || other.getValue(BlockStationNameBj.FACING) != facing) {
                break;
            }
            after++;
        }
        final int total = index + after + 1;

        final Station station = RailwayData.getStation(ClientData.STATIONS, ClientData.DATA_CACHE, pos);
        final List<Route> routes = new ArrayList<>();
        if (station != null) {
            for (final Route route : ClientData.ROUTES) {
                for (final java.util.Map.Entry<Long, Station> entry : ClientData.DATA_CACHE.platformIdToStation.entrySet()) {
                    if (entry.getValue() != null && entry.getValue().id == station.id && route.containsPlatformId(entry.getKey())) {
                        routes.add(route);
                        break;
                    }
                }
            }
        }

        final int bg = block.getStyle() == BlockStationNameBj.Style.NAVY_CHIPS ? NAVY : BLACK;
        final Font font = Minecraft.getInstance().font;
        final MultiBufferSource.BufferSource immediate = Minecraft.getInstance().renderBuffers().bufferSource();

        matrices.pushPose();
        matrices.translate(0.5, 0.5, 0.5);
        matrices.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
        matrices.mulPose(Axis.ZP.rotationDegrees(180));
        matrices.translate(-0.5, -0.5, -0.5 + 1F / 32F);

        final var consumer = vertexConsumers.getBuffer(MoreRenderLayers.getLight(LOGO, true));
        if (index == 0) {
            mtr.client.IDrawing.drawTexture(matrices, vertexConsumers.getBuffer(MoreRenderLayers.getLight(new ResourceLocation("mtr", "textures/block/white.png"), false)),
                0, 0, 0, 1, 1, 0, 0, 0, 1, 1, facing, bg, MAX_LIGHT_GLOWING);
            mtr.client.IDrawing.drawTexture(matrices, consumer, 0.04F, 0.14F, 0, 0.28F, 0.86F, 0, 0, 0, 1, 1, facing, WHITE, MAX_LIGHT_GLOWING);
            final String cn = station == null ? "" : Text.translatable(station.name).getString();
            final String en = block.isPinyin() ? toPinyin(cn) + " Zhan" : (station == null ? "" : station.name.split("\\|").length > 1 ? station.name.split("\\|")[1] + " Station" : toPinyin(cn) + " Station");
            younin.use.client.IDrawingExtends.drawStringWithFont(matrices, font, immediate, cn, HorizontalAlignment.CENTER, VerticalAlignment.CENTER, 0.62F, 0.36F, 0.52F, 0.34F, 0.12F, WHITE, false, MAX_LIGHT_GLOWING, null);
            younin.use.client.IDrawingExtends.drawStringWithFont(matrices, font, immediate, en, HorizontalAlignment.CENTER, VerticalAlignment.CENTER, 0.62F, 0.72F, 0.52F, 0.22F, 0.2F, WHITE, false, MAX_LIGHT_GLOWING, null);
        } else {
            mtr.client.IDrawing.drawTexture(matrices, vertexConsumers.getBuffer(MoreRenderLayers.getLight(new ResourceLocation("mtr", "textures/block/white.png"), false)),
                0, 0, 0, 1, 1, 0, 0, 0, 1, 1, facing, bg, MAX_LIGHT_GLOWING);
            final int lineIndex = index - 1;
            if (lineIndex < routes.size()) {
                final Route route = routes.get(lineIndex);
                final int color = route.color | 0xFF000000;
                final String number = route.name == null ? "" : Text.translatable(route.name).getString().replaceAll("[^0-9SA]", "");
                if (block.getStyle() == BlockStationNameBj.Style.BLACK_BIG) {
                    mtr.client.IDrawing.drawTexture(matrices, vertexConsumers.getBuffer(MoreRenderLayers.getLight(new ResourceLocation("mtr", "textures/block/white.png"), false)),
                        0.2F, 0.55F, 0, 0.8F, 0.72F, 0, 0, 0, 1, 1, facing, color, MAX_LIGHT_GLOWING);
                    younin.use.client.IDrawingExtends.drawStringWithFont(matrices, font, immediate, number, HorizontalAlignment.CENTER, VerticalAlignment.CENTER, 0.5F, 0.3F, 0.6F, 0.42F, 0.1F, WHITE, false, MAX_LIGHT_GLOWING, null);
                } else {
                    mtr.client.IDrawing.drawTexture(matrices, vertexConsumers.getBuffer(MoreRenderLayers.getLight(new ResourceLocation("mtr", "textures/block/white.png"), false)),
                        0.14F, 0.3F, 0, 0.86F, 0.7F, 0, 0, 0, 1, 1, facing, color, MAX_LIGHT_GLOWING);
                    younin.use.client.IDrawingExtends.drawStringWithFont(matrices, font, immediate, number + "号线", HorizontalAlignment.CENTER, VerticalAlignment.CENTER, 0.5F, 0.38F, 0.66F, 0.3F, 0.14F, WHITE, false, MAX_LIGHT_GLOWING, null);
                    younin.use.client.IDrawingExtends.drawStringWithFont(matrices, font, immediate, "Line " + number, HorizontalAlignment.CENTER, VerticalAlignment.CENTER, 0.5F, 0.62F, 0.66F, 0.18F, 0.24F, WHITE, false, MAX_LIGHT_GLOWING, null);
                }
            }
        }

        matrices.popPose();
    }

    private static String toPinyin(String cn) {
        return cn.replace("站", "").replaceAll("\\|.*", "");
    }
}
