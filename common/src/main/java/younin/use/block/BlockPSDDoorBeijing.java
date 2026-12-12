package younin.use.block;

import mtr.block.BlockPSDAPGDoorBase;
import mtr.mappings.BlockEntityMapper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockState;
import younin.use.BlockEntityTypes;
import younin.use.ItemList;
import younin.use.block.flag.BlockFlagPSDBeijing;

/**
 * Beijing PSD door (default / TRT style).
 *
 * @author ZiYueCommentary
 * @see mtr.block.BlockPSDDoor
 * @see younin.use.item.ItemPSDAPGBeijingBase
 * @since 1.1.6 - Ported from 4.0
 */
public class BlockPSDDoorBeijing extends BlockPSDAPGDoorBase implements BlockFlagPSDBeijing
{
    @Override
    public Item asItem() {
        return ItemList.PSD_DOOR_TIANJIN.get();
    }

    @Override
    public BlockEntityMapper createBlockEntity(BlockPos pos, BlockState state) {
        return new TileEntityPSDDoorBeijing(pos, state);
    }

    public static class TileEntityPSDDoorBeijing extends BlockPSDAPGDoorBase.TileEntityPSDAPGDoorBase
    {
        public TileEntityPSDDoorBeijing(BlockPos pos, BlockState state) {
            super(BlockEntityTypes.PSD_DOOR_TIANJIN_TILE_ENTITY.get(), pos, state);
        }
    }
}
