package younin.use.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** 站名（出入口、北京）。贴墙薄片，横向并排会自动连成一条长牌。 */
public class BlockStationNameBj extends HorizontalDirectionalBlock implements EntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;

    public enum Style { BLACK_BIG, NAVY_CHIPS, BLACK_CHIPS }

    private final Style style;
    private final boolean pinyin;

    public BlockStationNameBj(Style style, boolean pinyin) {
        super(Properties.of().strength(1.0F).noOcclusion());
        this.style = style;
        this.pinyin = pinyin;
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
    }

    public Style getStyle() {
        return style;
    }

    public boolean isPinyin() {
        return pinyin;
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
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Tile(pos, state);
    }

    public static class Tile extends BlockEntity {
        public Tile(BlockPos pos, BlockState state) {
            super(TypeHolder.TYPE, pos, state);
        }

        public Tile(BlockEntityType<?> type, BlockPos pos, BlockState state) {
            super(type, pos, state);
        }
    }

    /** 占位：真正的类型在 UseBlockEntityTypes 里赋值。 */
    private static final class TypeHolder {
        private static BlockEntityType<BlockStationNameBj.Tile> TYPE;
    }

    public static void bindType(BlockEntityType<BlockStationNameBj.Tile> type) {
        TypeHolder.TYPE = type;
    }
}
