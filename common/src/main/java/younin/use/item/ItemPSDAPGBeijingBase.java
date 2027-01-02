package younin.use.item;

import dev.architectury.registry.registries.RegistrySupplier;
import mtr.block.BlockPSDAPGDoorBase;
import mtr.block.BlockPSDAPGGlassBase;
import mtr.block.IBlock;
import mtr.item.ItemPSDAPGBase;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

import static mtr.block.IBlock.HALF;
import static mtr.block.IBlock.SIDE;
import static mtr.block.IBlock.SIDE_EXTENDED;

/**
 * Places a 2-block-high PSD part (door / glass / glass end), following MTR's
 * {@code ItemPSDAPGBase} and TJM's {@code ItemPSDAPGTianjinBase}.
 */
public class ItemPSDAPGBeijingBase extends Item implements IBlock
{
    private final RegistrySupplier<Block> blockSupplier;

    public ItemPSDAPGBeijingBase(RegistrySupplier<Block> blockSupplier) {
        super(new Item.Properties());
        this.blockSupplier = blockSupplier;
    }

    public Block getBlock() {
        return blockSupplier.get();
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        final Block block = getBlock();
        final boolean isDoor = block instanceof BlockPSDAPGDoorBase;
        final boolean isGlassEnd = block instanceof mtr.block.BlockPSDAPGGlassEndBase;
        final int horizontalBlocks = isDoor ? 2 : 1;

        if (ItemPSDAPGBase.blocksNotReplaceable(context, horizontalBlocks, 3, block)) {
            return InteractionResult.FAIL;
        }

        final Level world = context.getLevel();
        final Direction playerFacing = context.getHorizontalDirection();
        final BlockPos pos = context.getClickedPos().relative(context.getClickedFace());

        for (int x = 0; x < horizontalBlocks; x++) {
            final BlockPos newPos = pos.relative(playerFacing.getClockWise(), x);
            for (int y = 0; y < 2; y++) {
                BlockState state = block.defaultBlockState()
                        .setValue(mtr.block.BlockPSDAPGBase.FACING, playerFacing)
                        .setValue(HALF, y == 1 ? DoubleBlockHalf.UPPER : DoubleBlockHalf.LOWER);
                if (isDoor) {
                    state = state.setValue(SIDE, x == 0 ? EnumSide.LEFT : EnumSide.RIGHT);
                } else if (!isGlassEnd) {
                    state = state.setValue(SIDE_EXTENDED, EnumSide.SINGLE);
                }
                world.setBlockAndUpdate(newPos.above(y), state);
            }

            // 照抄 TJM：门 / 玻璃 / 玻璃端之上自动铺一格吊板（不是独立物品）。
            // 12 号线门（门上方恒站名牌）与 12 号线玻璃（上方恒 12 号线线路图）铺 12 号线专用吊板（刷子无效）；
            // 其余（含 12 号线玻璃端，与 MTR 一致：玻璃端上方吊板不显示内容）仍铺普通北京吊板。
            final BlockPos topPos = newPos.above(2);
            final BlockState topState = younin.use.block.BlockPSDTopBeijing.getActualState(world, topPos);
            if (block instanceof younin.use.block.BlockPSDDoorBeijing8 || block instanceof younin.use.block.BlockPSDGlassBeijing12) {
                // 换用专用吊板：PERSISTENT 保持 none（整格模型）；内容由渲染器按下方方块固定（门=站名牌 / 玻璃=12 号线线路图）
                BlockState special = younin.use.UseItems.PSD_TOP_STATION_NAME_BEIJING_8.get().defaultBlockState()
                        .setValue(mtr.block.BlockPSDTop.PERSISTENT, mtr.block.BlockPSDTop.EnumPersistent.NONE);
                special = special.setValue(mtr.block.BlockPSDTop.FACING,
                        mtr.block.IBlock.getStatePropertySafe(topState, mtr.block.BlockPSDTop.FACING));
                special = special.setValue(mtr.block.BlockPSDTop.SIDE_EXTENDED,
                        mtr.block.IBlock.getStatePropertySafe(topState, mtr.block.BlockPSDTop.SIDE_EXTENDED));
                special = special.setValue(mtr.block.BlockPSDTop.AIR_LEFT,
                        mtr.block.IBlock.getStatePropertySafe(topState, mtr.block.BlockPSDTop.AIR_LEFT));
                special = special.setValue(mtr.block.BlockPSDTop.AIR_RIGHT,
                        mtr.block.IBlock.getStatePropertySafe(topState, mtr.block.BlockPSDTop.AIR_RIGHT));
                world.setBlockAndUpdate(topPos, special);
            } else {
                world.setBlockAndUpdate(topPos, topState);
            }
        }

        context.getItemInHand().shrink(1);
        return InteractionResult.SUCCESS;
    }
}
