package younin.use.block;

import mtr.block.BlockPSDAPGDoorBase;
import mtr.mappings.BlockEntityMapper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockState;
import younin.use.BlockEntityTypes;
import younin.use.ItemList;
import younin.use.block.flag.BlockFlagAPGBeijingJinjing;

/**
 * Beijing Jinjing-line APG door (half-height).
 *
 * @author ZiYueCommentary
 * @see BlockAPGDoorBeijing
 * @see younin.use.item.ItemPSDAPGBeijingBase
 * @since 1.1.6 - Ported from 4.0
 */
public class BlockAPGDoorBeijingJinjing extends BlockAPGDoorBeijing implements BlockFlagAPGBeijingJinjing
{
    @Override
    public Item asItem() {
        return ItemList.APG_DOOR_TIANJIN_JINJING.get();
    }

    @Override
    public BlockEntityMapper createBlockEntity(BlockPos pos, BlockState state) {
        return new TileEntityAPGDoorBeijingJinjing(pos, state);
    }

    public static class TileEntityAPGDoorBeijingJinjing extends BlockPSDAPGDoorBase.TileEntityPSDAPGDoorBase
    {
        public TileEntityAPGDoorBeijingJinjing(BlockPos pos, BlockState state) {
            super(BlockEntityTypes.APG_DOOR_TIANJIN_JINJING_TILE_ENTITY.get(), pos, state);
        }
    }
}
