package younin.use.block;

import mtr.block.BlockAPGGlassEnd;
import net.minecraft.world.item.Item;
import younin.use.ItemList;
import younin.use.block.flag.BlockFlagAPGBeijingTRT;

/**
 * Beijing TRT (Line 1) APG glass end panel (half-height).
 *
 * @author ZiYueCommentary
 * @see mtr.block.BlockAPGGlassEnd
 * @see younin.use.item.ItemPSDAPGBeijingBase
 * @since 1.1.6 - Ported from 4.0
 */
public class BlockAPGGlassEndBeijingTRT extends BlockAPGGlassEnd implements BlockFlagAPGBeijingTRT
{
    @Override
    protected boolean isAPG() {
        return true;
    }

    @Override
    public Item asItem() {
        return ItemList.APG_GLASS_END_TIANJIN_TRT.get();
    }
}
