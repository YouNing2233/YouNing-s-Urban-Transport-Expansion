package younin.use.block;

import mtr.block.BlockPSDTop;
import mtr.mappings.BlockEntityMapper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockState;
import younin.use.BlockEntityTypes;
import younin.use.ItemList;
import younin.use.block.flag.BlockFlagAPGBeijingJinjing;

/**
 * Beijing Jinjing-line APG glass panel (half-height).
 *
 * @author ZiYueCommentary
 * @see BlockAPGGlassBeijing
 * @see younin.use.item.ItemPSDAPGBeijingBase
 * @see younin.use.render.RenderAPGGlassBeijingJinjing
 * @since 1.1.6 - Ported from 4.0
 */
public class BlockAPGGlassBeijingJinjing extends BlockAPGGlassBeijing implements BlockFlagAPGBeijingJinjing
{
    @Override
    public Item asItem() {
        return ItemList.APG_GLASS_TIANJIN_JINJING.get();
    }

    @Override
    public BlockEntityMapper createBlockEntity(BlockPos pos, BlockState state) {
        return new TileEntityAPGGlassBeijingJinjing(pos, state);
    }

    public static class TileEntityAPGGlassBeijingJinjing extends BlockPSDTop.TileEntityRouteBase
    {
        public TileEntityAPGGlassBeijingJinjing(BlockPos pos, BlockState state) {
            super(BlockEntityTypes.APG_GLASS_TIANJIN_JINJING_TILE_ENTITY.get(), pos, state);
        }
    }
}
