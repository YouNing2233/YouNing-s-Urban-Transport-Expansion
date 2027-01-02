package younin.use.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import mtr.block.BlockRouteSignBase;
import mtr.block.BlockStationNameBase;
import mtr.client.ClientData;
import mtr.client.IDrawing;
import mtr.data.IGui;
import mtr.data.Platform;
import mtr.data.RailwayData;
import mtr.data.Route;
import mtr.data.Station;
import mtr.mappings.BlockEntityRendererMapper;
import mtr.mappings.UtilitiesClient;
import mtr.render.MoreRenderLayers;
import mtr.render.RenderTrains;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import younin.use.block.BlockRouteSignBj;
import younin.use.client.BeijingRouteCanvas;
import younin.use.client.BeijingRouteTextures;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 北京竖版路线牌渲染器（照片样式，独立于旧 S1 版式）。
 *
 * <p>牌面几何与 {@link RenderRouteSignBj} / MTR 原版 {@code RenderRouteSign} 完全一致，
 * 但整块牌面（顶栏 + 线路图）是一张连续的竖版贴图（{@link BeijingRouteCanvas}），
 * 按 UPPER/LOWER 两个方块实体把纹理上下切开各画一段，世界空间中首尾相接。</p>
 *
 * <p>数据全部来自 MTR 客户端缓存（与旧路线牌相同的站台解析、方向、换乘线路与颜色逻辑），
 * 但站数不设固定上限，整条线路全部传入画布，由画布自行压缩行距/字号。</p>
 */
public class RenderRouteSignVerticalBj extends BlockEntityRendererMapper<BlockRouteSignBase.TileEntityRouteSignBase> implements IGui {

    private static final float SIDE = 2.5F / 16;
    private static final float BOTTOM = 10.5F / 16;
    private static final float TOP_EDGE = 15.5F / 16;
    private static final float DRAW_Z = 0.43125F;

    /** 整张牌面（顶栏 + 线路图）的贴图高度在世界中占位；上/下半格按此比例切 UV。 */
    private static final float PANEL_HEIGHT = TOP_EDGE + 1 - BOTTOM;
    private static final float TEXTURE_BREAK = TOP_EDGE / PANEL_HEIGHT;

    public RenderRouteSignVerticalBj(BlockEntityRendererProvider.Context context) {
        super(context.getBlockEntityRenderDispatcher());
    }

    @Override
    public void render(BlockRouteSignBase.TileEntityRouteSignBase entity, float tickDelta, PoseStack matrices,
                       MultiBufferSource vertexConsumers, int light, int overlay) {
        final BlockGetter world = entity.getLevel();
        if (world == null) {
            return;
        }
        final BlockPos pos = entity.getBlockPos();
        final BlockState state = world.getBlockState(pos);
        final Direction facing = mtr.block.IBlock.getStatePropertySafe(state, BlockStationNameBase.FACING);
        if (RenderTrains.shouldNotRender(pos, RenderTrains.maxTrainRenderDistance, null)) {
            return;
        }

        long selectedId = entity.getPlatformId();
        if (selectedId == 0 && entity instanceof BlockRouteSignBj.TileBase tileBase) {
            final BlockPos otherPos = tileBase.siblingPos();
            if (world.getBlockEntity(otherPos) instanceof BlockRouteSignBj.TileBase otherTile) {
                selectedId = otherTile.getPlatformId();
            }
        }
        Platform platform = selectedId == 0 ? null : ClientData.DATA_CACHE.platformIdMap.get(selectedId);
        Station station = platform == null ? null : ClientData.DATA_CACHE.platformIdToStation.get(selectedId);

        final Station stationAtPos = RailwayData.getStation(ClientData.STATIONS, ClientData.DATA_CACHE, pos);
        final Map<Long, Platform> platformsAtPos = stationAtPos == null ? null
                : ClientData.DATA_CACHE.requestStationIdToPlatforms(stationAtPos.id);

        Route route = RenderRouteSignBj.findRoute(platform);
        if (route == null && platformsAtPos != null) {
            for (final Map.Entry<Long, Platform> entry : platformsAtPos.entrySet()) {
                route = RenderRouteSignBj.findRoute(entry.getValue());
                if (route != null) {
                    platform = entry.getValue();
                    station = stationAtPos;
                    break;
                }
            }
        }
        if (route == null && stationAtPos != null) {
            station = stationAtPos;
        }
        if (platform == null || station == null || route == null || route.platformIds.isEmpty()) {
            return;
        }

        int currentIndex = route.getPlatformIdIndex(platform.id);
        if (currentIndex < 0) {
            currentIndex = 0;
            for (int i = 0; i < route.platformIds.size(); i++) {
                final Station s = ClientData.DATA_CACHE.platformIdToStation.get(route.platformIds.get(i).platformId);
                if (s != null && s.id == station.id) {
                    currentIndex = i;
                    break;
                }
            }
        }

        final int arrowDirection = mtr.block.IBlock.getStatePropertySafe(state, BlockRouteSignBase.ARROW_DIRECTION);
        final boolean forward = (arrowDirection & 0b01) == 0;

        final BeijingRouteCanvas.Line line = toLine(route);
        final List<BeijingRouteCanvas.Stop> stops = buildStops(route, currentIndex, forward);
        if (stops.isEmpty()) {
            return;
        }

        final boolean isTop = mtr.block.IBlock.getStatePropertySafe(state, mtr.block.IBlock.HALF) == DoubleBlockHalf.UPPER;
        matrices.pushPose();
        matrices.translate(0.5, 0, 0.5);
        UtilitiesClient.rotateYDegrees(matrices, -facing.toYRot());
        matrices.translate(-0.5, 0, DRAW_Z);

        final VertexConsumer vc = vertexConsumers.getBuffer(MoreRenderLayers.getExterior(
                BeijingRouteTextures.texture(platform.id, stops, line, arrowDirection)));
        if (isTop) {
            IDrawing.drawTexture(matrices, vc, 1 - SIDE, TOP_EDGE, 0, SIDE, 0, 0,
                    0, 0, 1, TEXTURE_BREAK, facing.getOpposite(), -1, light);
        } else {
            IDrawing.drawTexture(matrices, vc, 1 - SIDE, 1, 0, SIDE, BOTTOM, 0,
                    0, TEXTURE_BREAK, 1, 1, facing.getOpposite(), -1, light);
        }

        matrices.popPose();
    }

    /** 整条线路全部站点（牌面最上方 = 行进方向终点，往下经过当前站到已过站），不截窗。 */
    private static List<BeijingRouteCanvas.Stop> buildStops(Route route, int currentIndex, boolean forward) {
        final List<Route.RoutePlatform> platforms = route.platformIds;
        final List<BeijingRouteCanvas.Stop> result = new ArrayList<>();
        long lastStationId = -1;
        for (int k = 0; k < platforms.size(); k++) {
            final int index = forward ? k : platforms.size() - 1 - k;
            final long platformId = platforms.get(index).platformId;
            final Station station = ClientData.DATA_CACHE.platformIdToStation.get(platformId);
            if (station == null) {
                continue;
            }
            if (!result.isEmpty() && lastStationId == station.id) {
                if (index == currentIndex) {
                    result.remove(result.size() - 1);
                } else {
                    continue;
                }
            }
            final String[] name = RenderRouteSignBj.splitName(station.name);
            final List<BeijingRouteCanvas.Line> transfers = new ArrayList<>();
            for (final Route other : RenderRouteSignBj.otherRoutes(platformId, route)) {
                final String[] parts = other.name.split("\\|");
                final String raw = RenderRouteSignBj.stripDirection(parts.length > 0 ? parts[0] : "");
                final String number = raw.replaceAll("[^0-9A-Za-z]", "");
                final String cn = number.isEmpty() || raw.length() != number.length() ? raw : number + "号线";
                final String enRaw = parts.length > 1 ? RenderRouteSignBj.stripDirection(parts[1]) : "";
                final String en = !enRaw.isEmpty() ? enRaw : (number.isEmpty() ? "" : "Line " + number);
                boolean duplicate = false;
                for (final BeijingRouteCanvas.Line existing : transfers) {
                    if (existing.cn().equals(cn)) {
                        duplicate = true;
                        break;
                    }
                }
                if (!duplicate) {
                    transfers.add(new BeijingRouteCanvas.Line(cn, en, other.color & 0x00FFFFFF));
                }
            }
            result.add(new BeijingRouteCanvas.Stop(name[0], name.length > 1 ? name[1] : "",
                    transfers, index == currentIndex));
            lastStationId = station.id;
        }
        return result;
    }

    private static BeijingRouteCanvas.Line toLine(Route route) {
        final String[] parts = route.name.split("\\|");
        final String raw = parts.length > 0 ? parts[0] : "";
        final String number = raw.replaceAll("[^0-9A-Za-z]", "");
        final String suffix = raw.replaceAll("[0-9A-Za-z]", "");
        final String latin = parts.length > 1 ? parts[1] : ("Line " + number);
        return new BeijingRouteCanvas.Line(number.isEmpty() ? raw : number + suffix, latin, route.color);
    }

    @Override
    public boolean shouldRenderOffScreen(BlockRouteSignBase.TileEntityRouteSignBase blockEntity) {
        return true;
    }
}
