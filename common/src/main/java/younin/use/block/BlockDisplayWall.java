package younin.use.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** 显示屏（出入口、墙上）。2 格长 × 0.5 格高，贴墙薄片。 */
public class BlockDisplayWall extends HorizontalDirectionalBlock implements EntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;

    public static final String DEFAULT_TEXT = "\u6b22\u8fce\u4e58\u5750\u5317\u4eac\u5730\u94c1";
    public static final int DEFAULT_TEXT_COLOR = 0xFFFFFFFF;
    public static final int DEFAULT_BG_COLOR = 0xFF33363A;

    public BlockDisplayWall() {
        super(Properties.of().strength(1.0F).noOcclusion());
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    private static VoxelShape shape(Direction facing) {
        switch (facing) {
            case SOUTH: return Block.box(0, 4, 15, 16, 12, 16);
            case EAST: return Block.box(15, 4, 0, 16, 12, 16);
            case WEST: return Block.box(0, 4, 0, 1, 12, 16);
            default: return Block.box(0, 4, 0, 16, 12, 1);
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
        if (context.getLevel().getBlockState(context.getClickedPos().relative(facing)).isAir()) {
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
    public net.minecraft.world.InteractionResult use(BlockState state, net.minecraft.world.level.Level level, BlockPos pos,
                                                     net.minecraft.world.entity.player.Player player,
                                                     net.minecraft.world.InteractionHand hand,
                                                     net.minecraft.world.phys.BlockHitResult hit) {
        if (level.isClientSide) {
            net.minecraft.client.Minecraft.getInstance().setScreen(new younin.use.client.DisplayWallScreen(pos));
            return net.minecraft.world.InteractionResult.SUCCESS;
        }
        return net.minecraft.world.InteractionResult.PASS;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Tile(pos, state);
    }

    public static class Tile extends mtr.mappings.BlockEntityClientSerializableMapper {
        private String text = DEFAULT_TEXT;
        private int textColor = DEFAULT_TEXT_COLOR;
        private int bgColor = DEFAULT_BG_COLOR;

        public Tile(BlockPos pos, BlockState state) {
            super(younin.use.UseBlockEntityTypes.DISPLAY_WALL.get(), pos, state);
        }

        public String getText() { return text; }
        public int getTextColor() { return textColor; }
        public int getBgColor() { return bgColor; }

        /** 客户端本地写入（不广播），用于配置界面即时预览。 */
        public void setDataClient(String text, int textColor, int bgColor) {
            this.text = text == null || text.isEmpty() ? DEFAULT_TEXT : text;
            this.textColor = textColor;
            this.bgColor = bgColor;
            setChanged();
        }

        public void setData(String text, int textColor, int bgColor) {
            this.text = text == null || text.isEmpty() ? DEFAULT_TEXT : text;
            this.textColor = textColor;
            this.bgColor = bgColor;
            setChanged();
            syncData();
        }

        @Override
        public void writeCompoundTag(CompoundTag tag) {
            tag.putString("Text", text);
            tag.putInt("TextColor", textColor);
            tag.putInt("BgColor", bgColor);
        }

        @Override
        public void readCompoundTag(CompoundTag tag) {
            text = tag.contains("Text") ? tag.getString("Text") : DEFAULT_TEXT;
            textColor = tag.contains("TextColor") ? tag.getInt("TextColor") : DEFAULT_TEXT_COLOR;
            bgColor = tag.contains("BgColor") ? tag.getInt("BgColor") : DEFAULT_BG_COLOR;
        }
    }
}
