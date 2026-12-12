package younin.use.block;

import mtr.block.BlockPSDAPGGlassEndBase;
import net.minecraft.world.item.Item;
import younin.use.UseItems;
import younin.use.block.flag.BlockFlagPSDBeijing;

public class BlockPSDGlassEndBeijing extends BlockPSDAPGGlassEndBase implements BlockFlagPSDBeijing
{
    public BlockPSDGlassEndBeijing(net.minecraft.world.level.block.state.BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    public Item asItem() {
        return UseItems.PSD_GLASS_END_BEIJING_ITEM.get();
    }
}
