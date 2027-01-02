package younin.use.block;

import mtr.block.IBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * 不锈钢座椅（北京）：纯装饰方块，无方块实体、无交互。
 *
 * <p>三格宽 × 一格深的长凳，由 3 个同方块（PART 0/1/2）沿长边拼接而成：
 * 放置时点在中间那格，自动向两侧各补一格；拆任意一段整条一起消失。
 * 长度按 3 格（48 单位）拉长，深度保持真实尺寸（深 0.42 格），高度略放大到 0.6 格，
 * 模型取自 pbench_delivery（platform_bench.bbmodel），按 x 三等分切为 3 个模型。</p>
 */
public class BlockSeatSteelBj extends HorizontalDirectionalBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    /** 长凳三段：0 左、1 中、2 右（沿 facing.getCounterClockWise() 方向递增）。 */
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 2);

    /** 南北朝向（长边沿 x）：深度 z 4.64..11.36，高 9.6（0.6 格）。 */
    private static final VoxelShape SHAPE_NS = Block.box(0, 0, 4.64, 16, 9.6, 11.36);
    /** 东西朝向（长边沿 z）：深度 x 4.64..11.36，高 9.6（0.6 格）。 */
    private static final VoxelShape SHAPE_EW = Block.box(4.64, 0, 0, 11.36, 9.6, 16);

    public BlockSeatSteelBj() {
        super(Properties.of().strength(1.0F).sound(SoundType.METAL).noOcclusion());
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(PART, 1));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART);
    }

    private static VoxelShape shape(Direction facing) {
        return facing == Direction.NORTH || facing == Direction.SOUTH ? SHAPE_NS : SHAPE_EW;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return shape(state.getValue(FACING));
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return shape(state.getValue(FACING));
    }

    /** 长凳三段递增方向：与 blockstate 模型旋转对应（facing=S→东、W→南、N→西、E→北）。 */
    private static Direction offsetDir(Direction facing) {
        return facing.getCounterClockWise();
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        final Direction facing = context.getHorizontalDirection().getOpposite();
        final BlockPos pos = context.getClickedPos();
        final Level world = context.getLevel();
        final Direction offset = offsetDir(facing);
        if (!world.getBlockState(pos.relative(offset)).canBeReplaced(context)
                || !world.getBlockState(pos.relative(offset.getOpposite())).canBeReplaced(context)) {
            return null;
        }
        return defaultBlockState().setValue(FACING, facing).setValue(PART, 1);
    }

    @Override
    public void setPlacedBy(Level world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (world.isClientSide) {
            return;
        }
        final Direction offset = offsetDir(state.getValue(FACING));
        world.setBlockAndUpdate(pos.relative(offset, -1), state.setValue(PART, 0));
        world.setBlockAndUpdate(pos.relative(offset, 1), state.setValue(PART, 2));
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState newState, LevelAccessor world, BlockPos pos, BlockPos posFrom) {
        final Direction facing = state.getValue(FACING);
        final Direction offset = offsetDir(facing);
        final int part = state.getValue(PART);
        final int expected;
        if (direction == offset) {
            expected = part + 1;
        } else if (direction == offset.getOpposite()) {
            expected = part - 1;
        } else {
            return state;
        }
        if (expected < 0 || expected > 2) {
            return state;
        }
        if (!newState.is(this) || newState.getValue(PART) != expected || newState.getValue(FACING) != facing) {
            return Blocks.AIR.defaultBlockState();
        }
        return state;
    }

    @Override
    public void playerWillDestroy(Level world, BlockPos pos, BlockState state, net.minecraft.world.entity.player.Player player) {
        if (!world.isClientSide) {
            final Direction offset = offsetDir(state.getValue(FACING));
            final int part = state.getValue(PART);
            for (int p = 0; p < 3; p++) {
                if (p == part) {
                    continue;
                }
                final BlockPos other = pos.relative(offset, p - part);
                if (world.getBlockState(other).is(this)) {
                    IBlock.onBreakCreative(world, player, other);
                }
            }
        }
        super.playerWillDestroy(world, pos, state, player);
    }
}
