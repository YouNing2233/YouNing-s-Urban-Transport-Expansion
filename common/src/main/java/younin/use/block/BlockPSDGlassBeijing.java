package younin.use.block;

import mtr.block.BlockPSDAPGGlassBase;
import net.minecraft.world.item.Item;
import younin.use.ItemList;
import younin.use.block.flag.BlockFlagPSDBeijing;

/**
 * Beijing PSD glass panel (default / TRT style).
 *
 * @author ZiYueCommentary
 * @see mtr.block.BlockPSDGlass
 * @see younin.use.item.ItemPSDAPGBeijingBase
 * @since 1.1.6 - Ported from 4.0
 */
public class BlockPSDGlassBeijing extends BlockPSDAPGGlassBase implements BlockFlagPSDBeijing
{
    @Override
    public Item asItem() {
        return ItemList.PSD_GLASS_TIANJIN.get();
    }
}
