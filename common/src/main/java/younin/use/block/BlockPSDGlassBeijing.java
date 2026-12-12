package younin.use.block;

import mtr.block.BlockPSDAPGGlassBase;
import net.minecraft.world.item.Item;
import younin.use.UseItems;
import younin.use.block.flag.BlockFlagPSDBeijing;

public class BlockPSDGlassBeijing extends BlockPSDAPGGlassBase implements BlockFlagPSDBeijing
{
    @Override
    public Item asItem() {
        return UseItems.PSD_GLASS_BEIJING_ITEM.get();
    }
}
