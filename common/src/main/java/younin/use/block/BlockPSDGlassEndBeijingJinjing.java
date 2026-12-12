package younin.use.block;

import net.minecraft.world.item.Item;
import younin.use.ItemList;
import younin.use.block.flag.BlockFlagPSDBeijingJinjing;

/**
 * Beijing Jinjing-line PSD glass end panel.
 *
 * @author ZiYueCommentary
 * @see BlockPSDGlassEndBeijing
 * @see younin.use.item.ItemPSDAPGBeijingBase
 * @since 1.1.6 - Ported from 4.0
 */
public class BlockPSDGlassEndBeijingJinjing extends BlockPSDGlassEndBeijing implements BlockFlagPSDBeijingJinjing
{
    @Override
    public Item asItem() {
        return ItemList.PSD_GLASS_END_TIANJIN_JINJING.get();
    }
}
