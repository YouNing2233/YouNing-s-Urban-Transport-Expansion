package younin.use.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * 不锈钢座椅（北京）：纯装饰方块，无方块实体、无交互。
 *
 * <p>模型三轴等比放大：宽占满 1 格（16 单位），深 0.87 格、高 1.054 格（16.87 单位，略高出 1 格）。
 * 4 向水平朝向，放置时朝向玩家；碰撞箱/选中框贴合模型。</p>
 */
public class BlockSeatSteelBj extends HorizontalDirectionalBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;

    /** 南北朝向：宽占 x 全格，深 z 1.04..14.96。 */
    private static final VoxelShape SHAPE_NS = Block.box(0, 0, 1.04, 16, 16.87, 14.96);
    /** 东西朝向：宽占 z 全格，深 x 1.04..14.96。 */
    private static final VoxelShape SHAPE_EW = Block.box(1.04, 0, 0, 14.96, 16.87, 16);

    public BlockSeatSteelBj() {
        super(Properties.of().strength(1.0F).sound(SoundType.METAL).noOcclusion());
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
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

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }
}
