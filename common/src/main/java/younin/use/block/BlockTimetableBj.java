package younin.use.block;

import mtr.client.ClientData;
import mtr.data.Depot;
import mtr.data.Platform;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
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
 * <p>显示内容（站名、终点、线路名、线路色、班次）全部取自 MTR 客户端数据，
 * 版式见 {@code client/TimetableCanvas}。</p>
 */
public class BlockTimetableBj extends HorizontalDirectionalBlock implements EntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;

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
            net.minecraft.client.Minecraft.getInstance().setScreen(new TimetableConfigScreen(pos));
        } else {
            // 刷一下也顺手重算运行时分：改过轨道/车辆段后不用重放方块
            refreshRunTimes(world, pos);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void setPlacedBy(Level world, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(world, pos, state, placer, stack);
        refreshRunTimes(world, pos);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Tile(pos, state);
    }

    /** 线路 id（0 = 自动）+ 服务端算好的逐站运行时分。 */
    public static class Tile extends BlockEntityClientSerializableMapper {
        private long routeId = 0L;
        /** 运行时分对应的线路；与渲染时的线路不符就不用这份数据。 */
        private long runRouteId = 0L;
        /** 从线路始发端（站序 0）到第 i 站的累计秒数。 */
        private int[] runForward = new int[0];
        /** 从线路末端（站序 n-1）到第 i 站的累计秒数（反方向）。 */
        private int[] runBackward = new int[0];

        public Tile(BlockPos pos, BlockState state) {
            super(UseBlockEntityTypes.TIMETABLE_BJ.get(), pos, state);
        }

        public long getRouteId() {
            return routeId;
        }

        public void setRouteId(long routeId) {
            this.routeId = routeId;
            setChanged();
            // 把改动同步给追踪该区块的客户端，否则渲染器读到的仍是旧线路
            syncData();
        }

        public long getRunRouteId() {
            return runRouteId;
        }

        public int[] getRunForward() {
            return runForward;
        }

        public int[] getRunBackward() {
            return runBackward;
        }

        public void setRunTimes(long runRouteId, int[] runForward, int[] runBackward) {
            this.runRouteId = runRouteId;
            this.runForward = runForward == null ? new int[0] : runForward;
            this.runBackward = runBackward == null ? new int[0] : runBackward;
            setChanged();
            syncData();
        }

        /** 该线路第 index 站相对始发端（或反方向末端）的到站偏移秒数；无数据返回 0。 */
        public int runSeconds(long routeId, int index, boolean backward) {
            if (routeId == 0 || routeId != runRouteId || index < 0) {
                return 0;
            }
            final int[] array = backward ? runBackward : runForward;
            return index < array.length ? Math.max(0, array[index]) : 0;
        }

        @Override
        public void readCompoundTag(CompoundTag tag) {
            super.readCompoundTag(tag);
            this.routeId = tag.getLong("route_id");
            this.runRouteId = tag.getLong("run_route");
            this.runForward = tag.getIntArray("run_fwd");
            this.runBackward = tag.getIntArray("run_bwd");
        }

        @Override
        public void writeCompoundTag(CompoundTag tag) {
            super.writeCompoundTag(tag);
            tag.putLong("route_id", routeId);
            tag.putLong("run_route", runRouteId);
            tag.putIntArray("run_fwd", runForward);
            tag.putIntArray("run_bwd", runBackward);
        }
    }

    // ── 服务端：逐站累计运行时分 ─────────────────────────────────

    /**
     * 用服务端的 {@code Depot.platformTimes}（区间运行 tick）累加出「始发端 → 第 i 站」的秒数。
     *
     * <p>这份数据 MTR 不会下发客户端（{@code Depot} 的网络包里只有 departures），所以只能在
     * 服务端算好塞进方块实体 NBT，再由渲染器用「车辆段发车时刻 + 偏移」还原成到站时刻。</p>
     */
    public static void refreshRunTimes(Level world, BlockPos pos) {
        if (world == null || world.isClientSide) {
            return;
        }
        final BlockEntity blockEntity = world.getBlockEntity(pos);
        if (!(blockEntity instanceof Tile tile)) {
            return;
        }
        final RailwayData data = RailwayData.getInstance(world);
        if (data == null || data.routes == null) {
            tile.setRunTimes(0, null, null);
            return;
        }
        final Route route = tile.getRouteId() == 0 ? autoRouteServer(data, pos) : routeByIdServer(data, tile.getRouteId());
        if (route == null || route.platformIds.size() < 2) {
            tile.setRunTimes(0, null, null);
            return;
        }
        final int size = route.platformIds.size();
        final int[] forward = new int[size];
        final int[] backward = new int[size];
        for (int i = 1; i < size; i++) {
            final long previous = route.platformIds.get(i - 1).platformId;
            final long current = route.platformIds.get(i).platformId;
            final int seconds = segmentSeconds(data, route.id, previous, current);
            forward[i] = forward[i - 1] + seconds;
            backward[size - 1 - i] = backward[size - i] + seconds;
        }
        tile.setRunTimes(route.id, forward, backward);
    }

    /** 区间运行时分：MTR 存的是 tick，除以 20 得到秒；取所有服务该线路的车辆段里最大的一个。 */
    private static int segmentSeconds(RailwayData data, long routeId, long previousPlatformId, long currentPlatformId) {
        float best = 0F;
        if (data.depots != null) {
            for (final Depot depot : data.depots) {
                if (depot == null || !depot.routeIds.contains(routeId)) {
                    continue;
                }
                final java.util.Map<Long, Float> legs = depot.platformTimes.get(previousPlatformId);
                if (legs == null) {
                    continue;
                }
                final Float ticks = legs.get(currentPlatformId);
                if (ticks != null && ticks > best) {
                    best = ticks;
                }
            }
        }
        return Math.round(best / 20F);
    }

    @Nullable
    private static Route routeByIdServer(RailwayData data, long routeId) {
        if (data.routes == null) {
            return null;
        }
        for (final Route route : data.routes) {
            if (route.id == routeId) {
                return route;
            }
        }
        return null;
    }

    /** 自动线线路（服务端版）：最近站台所属的第一条线路。 */
    @Nullable
    private static Route autoRouteServer(RailwayData data, BlockPos pos) {
        if (data.platforms == null || data.dataCache == null || data.routes == null) {
            return null;
        }
        long platformId = RailwayData.getClosePlatformId(data.platforms, data.dataCache, pos);
        if (platformId == 0) {
            final Platform platform = RailwayData.getPlatformByPos(data.platforms, pos);
            platformId = platform == null ? 0 : platform.id;
        }
        if (platformId == 0) {
            return null;
        }
        for (final Route route : data.routes) {
            if (route.containsPlatformId(platformId)) {
                return route;
            }
        }
        return null;
    }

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
