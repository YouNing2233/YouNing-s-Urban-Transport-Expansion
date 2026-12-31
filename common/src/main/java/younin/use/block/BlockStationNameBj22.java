package younin.use.block;

import mtr.block.BlockRouteSignBase;
import mtr.block.BlockStationNameBase;
import mtr.block.IBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import younin.use.UseBlockEntityTypes;
import younin.use.packet.UsePackets;

/**
 * 站名牌（北京、22号线）：照搬天津地铁「站名牌（天津）」的左右双格贴墙薄板。
 *
 * <p>每格板宽 12/16，两格拼成 1.5 格宽的牌面；只有 LEFT 半格渲染动态贴图（跨两格绘制）。
 * 刷子右键打开站台选择界面，选中的站台 id 存进方块实体并同步左右两半格；
 * 渲染时按站台所属线路取站名 / 下一站（或终点站）/ 线路色条。</p>
 */
public class BlockStationNameBj22 extends Block implements EntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final EnumProperty<IBlock.EnumSide> SIDE = IBlock.SIDE;

    public BlockStationNameBj22() {
        super(Properties.of().requiresCorrectToolForDrops().strength(2).lightLevel(state -> 10).noOcclusion());
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(SIDE, IBlock.EnumSide.LEFT));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, SIDE);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        final Direction direction = ctx.getHorizontalDirection();
        final BlockState state = defaultBlockState().setValue(FACING, direction).setValue(SIDE, IBlock.EnumSide.LEFT);
        if (IBlock.isReplaceable(ctx, direction.getClockWise(), 2)) {
            ctx.getLevel().setBlock(ctx.getClickedPos().relative(direction.getClockWise()),
                    state.setValue(SIDE, IBlock.EnumSide.RIGHT), 3);
            return state;
        }
        return null;
    }

    @Override
    public void playerWillDestroy(Level world, BlockPos pos, BlockState state, Player player) {
        final Direction facing = IBlock.getStatePropertySafe(state, BlockStationNameBase.FACING);
        final IBlock.EnumSide side = IBlock.getStatePropertySafe(state, IBlock.SIDE);
        final BlockPos otherPos = pos.relative(side == IBlock.EnumSide.LEFT ? facing.getClockWise() : facing.getCounterClockWise());
        if (world.getBlockState(otherPos).getBlock() == this) {
            IBlock.onBreakCreative(world, player, otherPos);
        }
        super.playerWillDestroy(world, pos, state, player);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        final Direction direction = IBlock.getStatePropertySafe(state, FACING);
        if (IBlock.getStatePropertySafe(state, SIDE) == IBlock.EnumSide.LEFT) {
            return IBlock.getVoxelShapeByDirection(4, 0, 0, 16, 16, 1, direction);
        }
        return IBlock.getVoxelShapeByDirection(0, 0, 0, 12, 16, 1, direction);
    }

    @Override
    public InteractionResult use(BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!player.getItemInHand(hand).is(mtr.Items.BRUSH.get())) {
            return InteractionResult.PASS;
        }
        // 同天津原版：服务端校验刷子并下发「打开选择界面」包，客户端收到后再开界面
        if (player instanceof ServerPlayer serverPlayer) {
            final BlockEntity entity = world.getBlockEntity(pos);
            if (entity instanceof Tile tile) {
                tile.syncData();
                UsePackets.openStationNameScreen(serverPlayer, pos, tile.getPlatformId());
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Tile(pos, state);
    }

    /** 左右两半格共用同一个 platformId：双键 NBT + 伙伴半格同步（与路线牌持久化加固一致）。 */
    public static class Tile extends BlockRouteSignBase.TileEntityRouteSignBase {
        private static final String KEY_OWN = "use_platform_id";
        private long ownPlatformId;

        public Tile(BlockPos pos, BlockState state) {
            super(UseBlockEntityTypes.STATION_NAME_BJ_22.get(), pos, state);
        }

        /** 同一方块另一半格的位置：LEFT 取顺时针，RIGHT 取逆时针。 */
        public BlockPos partnerPos() {
            final BlockState state = getBlockState();
            final Direction facing = IBlock.getStatePropertySafe(state, BlockStationNameBase.FACING);
            final IBlock.EnumSide side = IBlock.getStatePropertySafe(state, IBlock.SIDE);
            return worldPosition.relative(side == IBlock.EnumSide.LEFT ? facing.getClockWise() : facing.getCounterClockWise());
        }

        @Override
        public long getPlatformId() {
            final long id = super.getPlatformId();
            return id != 0 ? id : ownPlatformId;
        }

        @Override
        public void setPlatformId(long platformId) {
            ownPlatformId = platformId;
            super.setPlatformId(platformId);
            if (level != null) {
                syncData();
                final BlockEntity other = level.getBlockEntity(partnerPos());
                if (other instanceof Tile otherTile && otherTile != this) {
                    if (otherTile.getPlatformId() != platformId) {
                        otherTile.setPlatformId(platformId);
                    } else {
                        otherTile.ownPlatformId = platformId;
                        otherTile.syncData();
                    }
                }
            }
        }

        @Override
        public void readCompoundTag(CompoundTag tag) {
            super.readCompoundTag(tag);
            ownPlatformId = tag.contains(KEY_OWN) ? tag.getLong(KEY_OWN) : super.getPlatformId();
            if (super.getPlatformId() == 0 && ownPlatformId != 0) {
                super.setPlatformId(ownPlatformId);
            }
        }

        @Override
        public void writeCompoundTag(CompoundTag tag) {
            super.writeCompoundTag(tag);
            tag.putLong(KEY_OWN, getPlatformId());
        }
    }
}
