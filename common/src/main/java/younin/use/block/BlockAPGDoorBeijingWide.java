package younin.use.block;

import mtr.mappings.BlockEntityMapper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockState;
import younin.use.BlockEntityTypes;
import younin.use.ItemList;
import younin.use.block.flag.BlockFlagAPGBeijing;

/**
 * Wide Beijing APG door (half-height) made of three leaves.
 *
 * <p>Same behaviour as {@link BlockPSDDoorBeijingWide}: three leaves form a doorway and the
 * wrench switches which side opens. Only the height differs (half-height APG instead of PSD).</p>
 *
 * @author ZiYueCommentary
 * @since 1.1.8
 */
public class BlockAPGDoorBeijingWide extends BlockPSDDoorBeijingWide implements BlockFlagAPGBeijing
{
    @Override
    protected boolean isAPG() {
        return true;
    }

    @Override
    public Item asItem() {
        return ItemList.APG_DOOR_TIANJIN_WIDE.get();
    }

    @Override
    public BlockEntityMapper createBlockEntity(BlockPos pos, BlockState state) {
        return new TileEntityAPGDoorBeijingWide(pos, state);
    }

    public static class TileEntityAPGDoorBeijingWide extends BlockPSDDoorBeijingWide.TileEntityPSDDoorBeijingWide
    {
        public TileEntityAPGDoorBeijingWide(BlockPos pos, BlockState state) {
            super(BlockEntityTypes.APG_DOOR_TIANJIN_WIDE_TILE_ENTITY.get(), pos, state);
        }
    }
}
