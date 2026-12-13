package younin.use.block;

import mtr.client.ClientData;
import mtr.data.RailwayData;
import mtr.data.Route;
import mtr.data.Station;
import mtr.mappings.BlockEntityClientSerializableMapper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import younin.use.UseBlockEntityTypes;
import younin.use.UseItems;
import younin.use.screen.TimetableConfigScreen;

import org.jetbrains.annotations.Nullable;

/**
 * 列车时刻表（北京）：贴墙 1×1 方块，朝向玩家放置。
 *
 * <p>线路来源：方块实体里存手动选中的线路 id（刷子右键打开配置界面选择）；
 * 若为 0（未选），渲染时自动取方块位置最近的站台的线路。</p>
 *
 * <p>到站时刻 = 车辆段发车时刻 + 配置界面手填的「本站距始发站运行分钟数」。
 * MTR 的区间运行时分只在服务端，纯客户端玩家拿不到，所以这一项交给玩家手填，
 * 随方块实体同步，单人与服务器环境一致。</p>
 *
 * <p>显示内容（站名、终点、线路名、线路色、班次）全部取自 MTR 客户端数据，
 * 版式见 {@code client/TimetableCanvas}。</p>
 */
public class BlockTimetableBj extends HorizontalDirectionalBlock implements EntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;

    /** 手填运行分钟数的上限（一天 1440 分，留余量避免无意义的巨大值）。 */
    public static final int MAX_RUN_MINUTES = 1440;

    public BlockTimetableBj() {
        super(Properties.of().strength(1.0F).noOcclusion());
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    private static VoxelShape shape(Direction facing) {
        switch (facing) {
            case SOUTH: return Block.box(0, 0, 15, 16, 16, 16);
            case EAST: return Block.box(15, 0, 0, 16, 16, 16);
            case WEST: return Block.box(0, 0, 0, 1, 16, 16);
            default: return Block.box(0, 0, 0, 16, 16, 1);
        }
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return shape(state.getValue(FACING));
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        final Direction face = context.getClickedFace();
        if (face.getAxis().isVertical()) {
            return null;
        }
        final Direction facing = face.getOpposite();
        final BlockPos wall = context.getClickedPos().relative(facing);
        if (context.getLevel().getBlockState(wall).isAir()) {
            return null;
        }
        return defaultBlockState().setValue(FACING, facing);
    }

    private static boolean supported(BlockGetter world, BlockPos pos, Direction facing) {
        return !world.getBlockState(pos.relative(facing)).isAir();
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState newState, LevelAccessor world, BlockPos pos, BlockPos posFrom) {
        final Direction facing = state.getValue(FACING);
        return direction == facing && !supported(world, pos, facing) ? Blocks.AIR.defaultBlockState() : state;
    }

    @Override
    public InteractionResult use(BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!player.getItemInHand(hand).is(mtr.Items.BRUSH.get())) {
            return InteractionResult.PASS;
        }
        if (world.isClientSide) {
            // 配置界面本身就是客户端读写方块实体 + 发包，纯客户端玩家也能用
            net.minecraft.client.Minecraft.getInstance().setScreen(new TimetableConfigScreen(pos));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Tile(pos, state);
    }

    /**
     * 线路 id（0 = 自动）+ 手填的「本站距始发站运行分钟数」。
     *
     * <p>运行时分不由 MTR 提供：区间数据（{@code Depot.platformTimes}）只在服务端，
     * 且纯客户端玩家本来就拿不到，所以改成在配置界面手填，随方块实体一起同步。</p>
     */
    public static class Tile extends BlockEntityClientSerializableMapper {
        private long routeId = 0L;
        /** 车辆段发车 → 车到本站的分钟数；0 表示不偏移。 */
        private int runMinutes = 0;

        public Tile(BlockPos pos, BlockState state) {
            super(UseBlockEntityTypes.TIMETABLE_BJ.get(), pos, state);
        }

        public long getRouteId() {
            return routeId;
        }

        public int getRunMinutes() {
            return runMinutes;
        }

        /** 一次写入线路与运行时分，只同步一次。 */
        public void applyConfig(long routeId, int runMinutes) {
            // 线路 id 不能夹到 0 以上：MTR 的 id 是随机 long，负数很常见，
            // 夹一次就把「手动选的线路」变成「自动」，表现为选了路线退出再进就没了。
            this.routeId = routeId;
            this.runMinutes = Math.max(0, Math.min(MAX_RUN_MINUTES, runMinutes));
            setChanged();
            // 把改动同步给追踪该区块的客户端，否则渲染器读到的仍是旧值
            syncData();
        }

        @Override
        public void readCompoundTag(CompoundTag tag) {
            super.readCompoundTag(tag);
            this.routeId = tag.getLong("route_id");
            this.runMinutes = Math.max(0, Math.min(MAX_RUN_MINUTES, tag.getInt("run_min")));
        }

        @Override
        public void writeCompoundTag(CompoundTag tag) {
            super.writeCompoundTag(tag);
            tag.putLong("route_id", routeId);
            tag.putInt("run_min", runMinutes);
        }
    }

    // ── 客户端：最近站台 / 线路 ──────────────────────────────────

    /** 取方块位置最近的站台（供渲染器与配置界面共用）。 */
    @Nullable
    public static Station nearestStation(Level world, BlockPos pos) {
        if (ClientData.STATIONS == null || ClientData.DATA_CACHE == null) {
            return null;
        }
        return RailwayData.getStation(ClientData.STATIONS, ClientData.DATA_CACHE, pos);
    }

    /** 自动线路：优先取最近站台经过的第一条线路。 */
    @Nullable
    public static Route autoRoute(Level world, BlockPos pos) {
        final Station station = nearestStation(world, pos);
        if (station == null || ClientData.DATA_CACHE == null) {
            return null;
        }
        final var routes = ClientData.DATA_CACHE.stationIdToRoutes.get(station.id);
        if (routes == null || routes.isEmpty()) {
            return null;
        }
        final long firstId = routes.keySet().iterator().next();
        for (final Route route : ClientData.ROUTES) {
            if (route.id == firstId) {
                return route;
            }
        }
        return null;
    }
}
