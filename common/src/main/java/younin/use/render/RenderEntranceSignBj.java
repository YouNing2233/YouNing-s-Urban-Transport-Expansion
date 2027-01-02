package younin.use.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import mtr.block.IBlock;
import mtr.client.ClientCache;
import mtr.client.ClientData;
import mtr.client.IDrawing;
import mtr.data.IGui;
import mtr.data.RailwayData;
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
import younin.use.block.BlockEntranceSignBj;
import younin.use.client.EntranceSignCanvas;
import younin.use.client.EntranceSignTextures;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 出入口站牌（北京）渲染器：单格贴墙正方形牌面。
 *
 * <p>站名 / 线路 / 线路颜色全部实时取自方块所在位置对应的 MTR 车站数据
 * （{@link RailwayData#getStation} + {@code ClientData.DATA_CACHE.getAllRoutesIncludingConnectingStations}），
 * 出口字母/数字取自方块实体；牌面贴图由 {@link EntranceSignCanvas} 动态烘焙并缓存。</p>
 */
public class RenderEntranceSignBj extends BlockEntityRendererMapper<BlockEntranceSignBj.Tile> implements IGui {

    private static final float SMALL_OFFSET = 0.001F;

    public RenderEntranceSignBj(BlockEntityRendererProvider.Context context) {
        super(context.getBlockEntityRenderDispatcher());
    }

    @Override
    public void render(BlockEntranceSignBj.Tile entity, float tickDelta, PoseStack matrices,
                       MultiBufferSource vertexConsumers, int light, int overlay) {
        final Level level = entity.getLevel();
        if (level == null) {
            return;
        }
        final BlockPos pos = entity.getBlockPos();
        final BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof BlockEntranceSignBj)) {
            return;
        }
        if (RenderTrains.shouldNotRender(pos, RenderTrains.maxTrainRenderDistance, null)) {
            return;
        }
        final Direction facing = IBlock.getStatePropertySafe(state, BlockEntranceSignBj.FACING);
        final String exit = entity.getExit();

        // 牌面始终贴墙：优先用 FACING（指向墙）；若该侧是空气（旧版本按玩家视角放置、
        // 或链式放置导致朝向指错），扫描四周水平邻块，把有实体方块的一侧当作墙面。
        Direction wall = facing;
        if (level.getBlockState(pos.relative(wall)).isAir()) {
            for (final Direction d : Direction.Plane.HORIZONTAL) {
                if (!level.getBlockState(pos.relative(d)).isAir()) {
                    wall = d;
                    break;
                }
            }
        }

        ResourceLocation texture = null;
        if (ClientData.DATA_CACHE != null) {
            final Station station = RailwayData.getStation(ClientData.STATIONS, ClientData.DATA_CACHE, pos);
            if (station != null) {
                final String[] name = bilingual(station.name);
                final List<EntranceSignCanvas.Line> lines = lines(station);
                if (!name[0].isEmpty() || !lines.isEmpty()) {
                    texture = EntranceSignTextures.get(name[0], name[1], lines, exit);
                }
            }
        }
        if (texture == null) {
            texture = EntranceSignTextures.placeholder(exit);
        }

        matrices.pushPose();
        matrices.translate(0.5, 1.0, 0.5);
        matrices.mulPose(Axis.YP.rotationDegrees(-wall.toYRot()));
        matrices.mulPose(Axis.ZP.rotationDegrees(180));
        // 0.5 - SMALL_OFFSET：牌面正好贴在墙侧块面上（此前 0.43 会留出 1px 缝隙）
        matrices.translate(-0.5, 0, 0.5F - SMALL_OFFSET);
        final VertexConsumer consumer = vertexConsumers.getBuffer(MoreRenderLayers.getExterior(texture));
        IDrawing.drawTexture(matrices, consumer, 0, 0, 1F, 1F, 0, 0, 1, 1, wall, 0xFFFFFFFF, light);
        matrices.popPose();
    }

    /** 该车站经过的线路（含换乘站连接线路）：中文/英文名拆开，按名称排序去重。 */
    private static List<EntranceSignCanvas.Line> lines(Station station) {
        final List<EntranceSignCanvas.Line> result = new ArrayList<>();
        if (ClientData.DATA_CACHE == null) {
            return result;
        }
        final Map<Integer, ClientCache.ColorNameTuple> routes =
                ClientData.DATA_CACHE.getAllRoutesIncludingConnectingStations(station);
        if (routes == null) {
            return result;
        }
        final List<ClientCache.ColorNameTuple> sorted = new ArrayList<>();
        for (final ClientCache.ColorNameTuple tuple : routes.values()) {
            if (tuple != null && tuple.name != null && !tuple.name.isEmpty()) {
                sorted.add(tuple);
            }
        }
        sorted.sort(Comparator.comparing(t -> t.name));
        final Set<String> seen = new HashSet<>();
        for (final ClientCache.ColorNameTuple tuple : sorted) {
            final String[] pair = bilingual(tuple.name);
            if (pair[0].isEmpty() && pair[1].isEmpty()) {
                continue;
            }
            if (!seen.add(pair[0] + '\u0000' + tuple.color)) {
                continue;
            }
            result.add(new EntranceSignCanvas.Line(pair[0], pair[1], tuple.color));
        }
        return result;
    }

    /** MTR 名称是「中文|English」双语串，拆成 {中文, 英文}。 */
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
