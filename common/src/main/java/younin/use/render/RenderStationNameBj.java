package younin.use.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import mtr.MTR;
import mtr.client.ClientCache;
import mtr.client.ClientData;
import mtr.client.IDrawing;
import mtr.data.IGui;
import mtr.data.RailwayData;
import mtr.data.Station;
import mtr.mappings.BlockEntityRendererMapper;
import mtr.mappings.Text;
import mtr.mappings.UtilitiesClient;
import mtr.render.MoreRenderLayers;
import mtr.render.RenderTrains;
import mtr.render.StoredMatrixTransformations;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import younin.use.block.BlockStationNameBj;
import younin.use.client.BjSignCanvas;
import younin.use.client.BjSignPainter;
import younin.use.client.BjSignTextures;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 站名（出入口、北京）：整块牌子烘焙成一张贴图，每格按 1/total 的 UV 切片绘制。
 * 站名与线路全部取自 MTR 的客户端数据（站名 → 站；线路 → {@link ClientCache#stationIdToRoutes}）。
 */
public class RenderStationNameBj extends BlockEntityRendererMapper<BlockStationNameBj.Tile> implements IGui {

    /** 牌子高度（格），TJM 的站名牌是半格高、竖直居中。 */
    private static final float SIGN_HEIGHT = 0.5F;
    private static final float SMALL_OFFSET = 0.001F;
    /** 侧面包边厚度（1px）：让牌面有厚度、贴合墙面/柱面，内缩表面也不再显得悬空。 */
    private static final float PLATE_DEPTH = 0.0625F;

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

        // 牌面始终贴墙：优先用 FACING（指向墙）；若该侧是空气（链式放置时点在邻牌侧面、
        // 朝向指错），扫描四周水平邻块，把有实体方块的一侧当作墙面，牌面垂直贴上去。
        Direction wall = facing;
        if (level.getBlockState(pos.relative(wall)).isAir()) {
            for (final Direction d : Direction.Plane.HORIZONTAL) {
                if (!level.getBlockState(pos.relative(d)).isAir()) {
                    wall = d;
                    break;
                }
            }
        }
        // lambda 里要用 effectively final 的变量
        final Direction wallDir = wall;

        final int left = length(level, pos, facing, false);
        final int right = length(level, pos, facing, true);
        final int total = Math.max(1, left + right - 1);

        final Station station = RailwayData.getStation(ClientData.STATIONS, ClientData.DATA_CACHE, pos);
        final String[] stationName = splitName(station == null ? "" : station.name);
        final String cn = cnLine(stationName[0]);
        final String en = enLine(stationName, block.pinyin, cn);
        final List<BjSignCanvas.Badge> badges = station == null ? new ArrayList<>() : badges(station);

        final String key = block.style + "|" + block.pinyin + "|" + total + "|" + cn + "|" + en + "|" + badges;
        final ResourceLocation texture = BjSignTextures.of(key, BjSignPainter.paint(block.style, block.pinyin, total, cn, en, badges));

        final float u0 = (float) (left - 1) / total;
        final float u1 = (float) left / total;

        matrices.pushPose();
        matrices.translate(0.5, 0.5, 0.5);
        matrices.mulPose(Axis.YP.rotationDegrees(-wall.toYRot()));
        matrices.mulPose(Axis.ZP.rotationDegrees(180));
        // 牌面前脸向外突出 PLATE_DEPTH，留出侧面包边的空间
        matrices.translate(0, 0, 0.5F - PLATE_DEPTH);
        IDrawing.drawTexture(matrices, vertexConsumers.getBuffer(MoreRenderLayers.getLight(texture, true)),
                -0.5F, -SIGN_HEIGHT / 2F, 0F, 0.5F, SIGN_HEIGHT / 2F, 0F, u0, 0F, u1, 1F,
                wall, 0xFFFFFFFF, MAX_LIGHT_GLOWING);
        matrices.popPose();

        // 侧面包边：白色薄边从牌面前脸延伸到墙面，看起来是有厚度的实板
        final StoredMatrixTransformations stored = new StoredMatrixTransformations();
        stored.add(m -> {
            m.translate(0.5 + pos.getX(), 0.5 + pos.getY(), 0.5 + pos.getZ());
            UtilitiesClient.rotateYDegrees(m, -wallDir.toYRot());
            UtilitiesClient.rotateZDegrees(m, 180);
            m.translate(0, 0, 0.5F - PLATE_DEPTH);
        });
        RenderTrains.scheduleRender(new ResourceLocation(MTR.MOD_ID, "textures/block/white.png"), false,
                RenderTrains.QueuedRenderLayer.LIGHT, (m, vc) -> {
                    stored.transform(m);
                    final int edge = 0xFFFFFFFF;
                    final float hw = 0.5F, hh = SIGN_HEIGHT / 2F, d = PLATE_DEPTH;
                    // 左右侧边
                    IDrawing.drawTexture(m, vc, -hw, -hh, 0, -hw, hh, d, 0, 0, 1, 1, wallDir, edge, MAX_LIGHT_GLOWING);
                    IDrawing.drawTexture(m, vc, hw, -hh, 0, hw, hh, d, 0, 0, 1, 1, wallDir, edge, MAX_LIGHT_GLOWING);
                    // 上下侧边
                    IDrawing.drawTexture(m, vc, -hw, hh, 0, hw, hh, d, 0, 0, 1, 1, wallDir, edge, MAX_LIGHT_GLOWING);
                    IDrawing.drawTexture(m, vc, -hw, -hh, 0, hw, -hh, d, 0, 0, 1, 1, wallDir, edge, MAX_LIGHT_GLOWING);
                });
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

    // ─────────────────────────────── 站名 ───────────────────────────────

    /** 把 MTR 的「中文|English」站名拆开并解析翻译键。 */
    private static String[] splitName(String name) {
        final String[] parts = name.split("\\|", -1);
        final String cn = Text.translatable(parts[0].trim()).getString().trim();
        final String en = parts.length > 1 ? Text.translatable(parts[1].trim()).getString().trim() : "";
        return new String[]{cn, en};
    }

    /** 中文行：北京出入口站牌写作「团结湖站」。 */
    private static String cnLine(String cn) {
        if (cn.isEmpty()) {
            return Text.translatable("gui.mtr.untitled").getString();
        }
        return cn.endsWith("站") ? cn : cn + "站";
    }

    /** 英文行：普通版「Tuanjiehu Station」，拼音版「Tuanjiehu Zhan」。 */
    private static String enLine(String[] name, boolean pinyin, String cn) {
        String base = name[1].isEmpty() ? name[0] : name[1];
        if (base.isEmpty()) {
            base = cn;
        }
        return base + (pinyin ? " Zhan" : " Station");
    }

    // ─────────────────────────────── 线路 ───────────────────────────────

    /** 本站经过的线路（取自 MTR 客户端的 站 → 线路 表）。 */
    private static List<BjSignCanvas.Badge> badges(Station station) {
        final List<BjSignCanvas.Badge> badges = new ArrayList<>();
        if (ClientData.DATA_CACHE == null) {
            return badges;
        }
        final Map<Integer, ClientCache.ColorNameTuple> routes = ClientData.DATA_CACHE.stationIdToRoutes.get(station.id);
        if (routes == null) {
            return badges;
        }
        for (final ClientCache.ColorNameTuple route : routes.values()) {
            if (route != null) {
                badges.add(toBadge(route));
            }
        }
        badges.sort((a, b) -> {
            final long ka = lineOrder(a.number());
            final long kb = lineOrder(b.number());
            return ka != kb ? Long.compare(ka, kb) : (a.number() + a.suffix()).compareTo(b.number() + b.suffix());
        });
        return badges;
    }

    /** 「3号线|Line 3」→ 数字「3」+ 后缀「号线」+ 拉丁「Line 3」；「亦庄线」这类无数字线路整体作徽标文字。 */
    private static BjSignCanvas.Badge toBadge(ClientCache.ColorNameTuple route) {
        final String[] parts = route.name.split("\\|", -1);
        final String cn = Text.translatable(parts[0].trim()).getString().trim();
        final String en = parts.length > 1 ? Text.translatable(parts[1].trim()).getString().trim() : "";
        int split = 0;
        while (split < cn.length() && isLineNumberChar(cn.charAt(split))) {
            split++;
        }
        final String number = cn.substring(0, split);
        String suffix = cn.substring(split);
        if (suffix.isEmpty() && !number.isEmpty()) {
            suffix = "号线";
        }
        final String latin = en.isEmpty() ? (number.isEmpty() ? "" : "Line " + number) : en;
        return new BjSignCanvas.Badge(number, suffix, latin, route.color);
    }

    private static boolean isLineNumberChar(char c) {
        return (c >= '0' && c <= '9') || (c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z');
    }

    private static long lineOrder(String number) {
        if (number.isEmpty()) {
            return Long.MAX_VALUE;
        }
        for (int i = 0; i < number.length(); i++) {
            if (!Character.isDigit(number.charAt(i))) {
                return Long.MAX_VALUE;
            }
        }
        try {
            return Long.parseLong(number);
        } catch (NumberFormatException e) {
            return Long.MAX_VALUE;
        }
    }
}
