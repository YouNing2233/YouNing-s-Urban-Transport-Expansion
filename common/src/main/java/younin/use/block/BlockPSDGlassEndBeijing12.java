package younin.use.block;

import net.minecraft.world.item.Item;
import younin.use.UseItems;

/**
 * 高站台门玻璃端（北京、12 号线）。
 *
 * <p>以 {@link BlockPSDGlassEndBeijing}（普通北京玻璃端）为模板新建的独立方块：结构与普通玻璃端完全一致，
 * 只是注册名、物品不同；放置时上方自动铺「12 号线专用吊板」（恒显示北京 PSD 灯箱款线路图）。
 * 普通北京玻璃端及其上方吊板不受影响。</p>
 */
public class BlockPSDGlassEndBeijing12 extends BlockPSDGlassEndBeijing
{
    @Override
    public Item asItem() {
        return UseItems.PSD_GLASS_END_BEIJING_12_ITEM.get();
    }
}
