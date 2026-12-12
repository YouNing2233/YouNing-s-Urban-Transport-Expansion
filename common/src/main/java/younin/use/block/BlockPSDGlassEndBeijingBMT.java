package younin.use.block;

import mtr.block.BlockPSDAPGGlassEndBase;
import net.minecraft.world.item.Item;
import younin.use.ItemList;
import younin.use.block.flag.BlockFlagPSDBeijingBMT;

/**
 * Beijing BMT-line PSD glass end panel.
 *
 * @author ZiYueCommentary
 * @see mtr.block.BlockPSDGlassEnd
 * @see younin.use.item.ItemPSDAPGBeijingBase
 * @since 1.1.6 - Ported from 4.0
 */
public class BlockPSDGlassEndBeijingBMT extends BlockPSDAPGGlassEndBase implements BlockFlagPSDBeijingBMT
{
    @Override
    public Item asItem() {
        return ItemList.PSD_GLASS_END_TIANJIN_BMT.get();
    }
}
