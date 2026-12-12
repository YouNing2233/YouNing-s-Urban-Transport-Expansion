package younin.use.block;

import mtr.block.BlockPSDAPGDoorBase;
import mtr.mappings.BlockEntityMapper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockState;
import younin.use.BlockEntityTypes;
import younin.use.ItemList;
import younin.use.block.flag.BlockFlagAPGBeijing;

/**
 * Beijing APG door (half-height, default / TRT style).
 *
 * @author ZiYueCommentary
 * @see mtr.block.BlockAPGDoor
 * @see younin.use.item.ItemPSDAPGBeijingBase
 * @since 1.1.6 - Ported from 4.0
 */
public class BlockAPGDoorBeijing extends BlockPSDAPGDoorBase implements BlockFlagAPGBeijing
{
    @Override
    protected boolean isAPG() {
        return true;
    }

    @Override
    public Item asItem() {
        return ItemList.APG_DOOR_TIANJIN.get();
    }

    @Override
    public BlockEntityMapper createBlockEntity(BlockPos pos, BlockState state) {
        return new TileEntityAPGDoorBeijing(pos, state);
    }

    public static class TileEntityAPGDoorBeijing extends BlockPSDAPGDoorBase.TileEntityPSDAPGDoorBase
    {
        public TileEntityAPGDoorBeijing(BlockPos pos, BlockState state) {
            super(BlockEntityTypes.APG_DOOR_TIANJIN_TILE_ENTITY.get(), pos, state);
        }
    }
}
