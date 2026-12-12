package younin.use.block;

import mtr.block.BlockPSDTop;
import mtr.mappings.BlockEntityMapper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockState;
import younin.use.BlockEntityTypes;
import younin.use.ItemList;
import younin.use.block.flag.BlockFlagAPGBeijingTRT;

/**
 * Beijing TRT (Line 1) APG glass panel (half-height).
 *
 * @author ZiYueCommentary
 * @see mtr.block.BlockAPGGlass
 * @see younin.use.item.ItemPSDAPGBeijingBase
 * @see younin.use.render.RenderAPGGlassBeijingTRT
 * @since 1.1.6 - Ported from 4.0
 */
public class BlockAPGGlassBeijingTRT extends BlockAPGGlassBeijing implements BlockFlagAPGBeijingTRT
{
    @Override
    public Item asItem() {
        return ItemList.APG_GLASS_TIANJIN_TRT.get();
    }

    @Override
    public BlockEntityMapper createBlockEntity(BlockPos pos, BlockState state) {
        return new TileEntityAPGGlassBeijingTRT(pos, state);
    }

    public static class TileEntityAPGGlassBeijingTRT extends BlockPSDTop.TileEntityRouteBase
    {
        public TileEntityAPGGlassBeijingTRT(BlockPos pos, BlockState state) {
            super(BlockEntityTypes.APG_GLASS_TIANJIN_TRT_TILE_ENTITY.get(), pos, state);
        }
    }
}
