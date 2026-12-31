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
import net.minecraft.network.chat.Component;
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
                final String stationName = cn(station != null ? station.name : platform.name);

                final List<String> nextStations = new ArrayList<>();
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
                            final String nextName = cn(next.name);
                            if (!nextStations.contains(nextName)) {
                                nextStations.add(nextName);
                            }
                        }
                    }
                }
                final String sub = colors.isEmpty()
                        ? Component.translatable("gui.use.station_name.terminus").getString()
                        : Component.translatable("gui.use.station_name.next_station", String.join(" / ", nextStations)).getString();

                texture = StationNameTextures.get(platformId, stationName, sub, colors);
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

    /** MTR 站名/线路名是「中文||English」双语串，牌面只显示中文段。 */
    private static String cn(String raw) {
        if (raw == null) {
            return "";
        }
        final int bar = raw.indexOf("||");
        if (bar >= 0) {
            return raw.substring(0, bar);
        }
        final int single = raw.indexOf('|');
        return single >= 0 ? raw.substring(0, single) : raw;
    }
}
