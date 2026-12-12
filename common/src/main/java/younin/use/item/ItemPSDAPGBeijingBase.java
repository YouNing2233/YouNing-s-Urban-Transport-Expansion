package younin.use.item;

import mtr.block.BlockPSDAPGDoorBase;
import mtr.block.IBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/** 北京高站台门/玻璃/玻璃端的放置物品（门 2 格高，玻璃与端头各 1 格）。 */
public class ItemPSDAPGBeijingBase extends BlockItem
{
    public ItemPSDAPGBeijingBase(Block block) {
        super(block, new net.minecraft.world.item.Item.Properties());
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        final Level world = context.getLevel();
        final BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
        if (!world.getBlockState(pos).canBeReplaced()) {
            return InteractionResult.FAIL;
        }
        final Direction facing = context.getHorizontalDirection().getOpposite();
        final Block block = getBlock();
        if (block instanceof BlockPSDAPGDoorBase) {
            BlockState lower = block.defaultBlockState()
                    .setValue(BlockPSDAPGDoorBase.FACING, facing)
                    .setValue(BlockPSDAPGDoorBase.HALF, DoubleBlockHalf.LOWER)
                    .setValue(BlockPSDAPGDoorBase.SIDE, BlockPSDAPGDoorBase.EnumSide.LEFT)
                    .setValue(BlockPSDAPGDoorBase.END, false)
                    .setValue(BlockPSDAPGDoorBase.UNLOCKED, false);
            BlockState upper = lower.setValue(BlockPSDAPGDoorBase.HALF, DoubleBlockHalf.UPPER);
            world.setBlockAndUpdate(pos, lower);
            world.setBlockAndUpdate(pos.above(), upper);
        } else {
            world.setBlockAndUpdate(pos, block.defaultBlockState());
        }
        return InteractionResult.SUCCESS;
    }
}
