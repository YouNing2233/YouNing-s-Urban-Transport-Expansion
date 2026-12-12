package younin.use.block;

import mtr.block.BlockPSDAPGDoorBase;
import mtr.mappings.BlockEntityMapper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockState;
import younin.use.BlockEntityTypes;
import younin.use.ItemList;
import younin.use.block.flag.BlockFlagAPGBeijingBMT;

/**
 * Beijing BMT-line APG door (half-height).
 *
 * @author ZiYueCommentary
 * @see mtr.block.BlockAPGDoor
 * @see younin.use.item.ItemPSDAPGBeijingBase
 * @since 1.1.6 - Ported from 4.0
 */
public class BlockAPGDoorBeijingBMT extends BlockPSDAPGDoorBase implements BlockFlagAPGBeijingBMT
{
    @Override
    protected boolean isAPG() {
        return true;
    }

    @Override
    public Item asItem() {
        return ItemList.APG_DOOR_TIANJIN_BMT.get();
    }

    @Override
    public BlockEntityMapper createBlockEntity(BlockPos pos, BlockState state) {
        return new TileEntityAPGDoorBeijingBMT(pos, state);
    }

    public static class TileEntityAPGDoorBeijingBMT extends BlockPSDAPGDoorBase.TileEntityPSDAPGDoorBase
    {
        public TileEntityAPGDoorBeijingBMT(BlockPos pos, BlockState state) {
            super(BlockEntityTypes.APG_DOOR_TIANJIN_BMT_TILE_ENTITY.get(), pos, state);
        }
    }
}
