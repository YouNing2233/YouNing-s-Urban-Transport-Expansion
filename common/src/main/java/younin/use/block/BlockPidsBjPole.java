package younin.use.block;

import mtr.block.BlockRailwaySignPole;
import mtr.block.IBlock;
import mtr.mappings.Text;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * @author ZiYueCommentary
 * @since beta-1
 */

public class BlockPidsBjPole extends BlockRailwaySignPole
{
    public static final IntegerProperty TYPE = IntegerProperty.create("type", 0, 4);

    public BlockPidsBjPole() {
        this(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).requiresCorrectToolForDrops().strength(1).noOcclusion());
    }

    public BlockPidsBjPole(Properties settings) {
        super(settings);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable BlockGetter world, List<Component> tooltip, TooltipFlag options) {
        tooltip.add(Text.translatable("tooltip.use.pids_bj_pole").withStyle(ChatFormatting.GRAY));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(TYPE, FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        final BlockState stateBelow = ctx.getLevel().getBlockState(ctx.getClickedPos().below());
        if (isBlock(stateBelow.getBlock())) {
            return placeWithState(stateBelow);
        } else if (stateBelow.isFaceSturdy(ctx.getLevel(), ctx.getClickedPos().below(), Direction.UP)) {
            return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection());
        } else {
            return null;
        }
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter blockGetter, BlockPos pos, CollisionContext collisionContext) {
        final Direction facing = IBlock.getStatePropertySafe(state, FACING);
        return switch (IBlock.getStatePropertySafe(state, TYPE)) {
            case 0 -> IBlock.getVoxelShapeByDirection(3, 0, 7.5, 4, 16, 8.5, facing);
            case 1 -> IBlock.getVoxelShapeByDirection(15, 0, 7.5, 16, 16, 8.5, facing);
            case 2 -> IBlock.getVoxelShapeByDirection(11, 0, 7.5, 12, 16, 8.5, facing);
            case 3 -> IBlock.getVoxelShapeByDirection(7, 0, 7.5, 8, 16, 8.5, facing);
            case 4 -> IBlock.getVoxelShapeByDirection(7.5, 0, 7.5, 8.5, 16, 8.5, facing);
            default -> Shapes.block();
        };
    }

    @Override
    protected BlockState placeWithState(BlockState stateBelow) {
        final Block block = stateBelow.getBlock();
        final Direction facing = IBlock.getStatePropertySafe(stateBelow, FACING);
        final int type;
        if (block instanceof BlockPidsBj) {
            type = 4;
        } else if (block instanceof BlockPidsBjPole) {
            type = IBlock.getStatePropertySafe(stateBelow, TYPE);
        } else {
            type = 4;
        }
        return defaultBlockState().setValue(FACING, facing).setValue(TYPE, type);
    }

    @Override
    protected boolean isBlock(Block block) {
        return block instanceof BlockPidsBj || block instanceof BlockPidsBjPole;
    }
}
