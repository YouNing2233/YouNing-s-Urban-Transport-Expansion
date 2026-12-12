package younin.use.block;

import mtr.block.BlockPSDAPGDoorBase;
import mtr.mappings.BlockEntityMapper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockState;
import younin.use.BlockEntityTypes;
import younin.use.ItemList;
import younin.use.block.flag.BlockFlagPSDBeijingJinjing;

/**
 * Beijing Jinjing-line PSD door.
 *
 * @author ZiYueCommentary
 * @see BlockPSDDoorBeijing
 * @see younin.use.item.ItemPSDAPGBeijingBase
 * @since 1.1.6 - Ported from 4.0
 */
public class BlockPSDDoorBeijingJinjing extends BlockPSDDoorBeijing implements BlockFlagPSDBeijingJinjing
{
    @Override
    public Item asItem() {
        return ItemList.PSD_DOOR_TIANJIN_JINJING.get();
    }

    @Override
    public BlockEntityMapper createBlockEntity(BlockPos pos, BlockState state) {
        return new TileEntityPSDDoorBeijingJinjing(pos, state);
    }

    public static class TileEntityPSDDoorBeijingJinjing extends BlockPSDAPGDoorBase.TileEntityPSDAPGDoorBase
    {
        public TileEntityPSDDoorBeijingJinjing(BlockPos pos, BlockState state) {
            super(BlockEntityTypes.PSD_DOOR_TIANJIN_JINJING_TILE_ENTITY.get(), pos, state);
        }
    }
}
