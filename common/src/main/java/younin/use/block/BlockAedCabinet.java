package younin.use.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * AED 自动体外除颤器（北京）：纯装饰方块，无方块实体、无交互。
 *
 * <p>模型 0.56 × 1.72 × 0.38 格（正面朝南），单方块向上伸出 1.72 格；
 * 放置时要求上方为空气/可替换，上方被占则自动掉落。
 * 玻璃为半透明贴图，整块走 translucent 渲染层（见 {@code UseClient}）。</p>
 */
public class BlockAedCabinet extends HorizontalDirectionalBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;

    /** 模型 x/z 对称，4 向共用同一碰撞箱：x 3.52..12.48（宽 0.56）、z 4.96..11.04（深 0.38）、高 1.72 格。 */
    private static final VoxelShape SHAPE = Block.box(3.52, 0, 4.96, 12.48, 27.52, 11.04);

    public BlockAedCabinet() {
        super(Properties.of().strength(1.0F).sound(SoundType.METAL).noOcclusion());
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        // 柜体高出 1 格：上方必须可替换，否则拒绝放置（避免穿模）
        if (!context.getLevel().getBlockState(context.getClickedPos().above()).canBeReplaced()) {
            return null;
        }
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState,
                                  LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        // 上方被方块占据时柜子无处容身：掉落并移除
        if (direction == Direction.UP && !neighborState.canBeReplaced()) {
            if (level instanceof ServerLevel serverLevel) {
                Block.dropResources(state, serverLevel, pos);
            }
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }
}
