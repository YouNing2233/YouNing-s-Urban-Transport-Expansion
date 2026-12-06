package younin.use.block;

import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;

/**
 * 北京地铁标志牌（薄片，可四向贴放）。
 */
public class BlockLogo extends HorizontalDirectionalBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;

    public BlockLogo() {
        super(Properties.of().strength(1.0F).noOcclusion());
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        final Direction face = context.getClickedFace();
        if (face.getAxis().isVertical()) {
            return null;
        }
        return defaultBlockState().setValue(FACING, face.getOpposite());
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        switch (state.getValue(FACING)) {
            case SOUTH:
                return Block.box(0, 0, 15.9D, 16, 16, 16);
            case EAST:
                return Block.box(15.9D, 0, 0, 16, 16, 16);
            case WEST:
                return Block.box(0, 0, 0, 0.1D, 16, 16);
            default:
                return Block.box(0, 0, 0, 16, 16, 0.1D);
        }
    }
}
