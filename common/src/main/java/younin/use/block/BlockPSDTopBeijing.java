package younin.use.block;

import mtr.block.BlockPSDTop;
import net.minecraft.world.item.Item;
import younin.use.UseItems;

/**
 * 北京款吊板（屏蔽门上方灯箱面板）。
 *
 * <p>直接继承 MTR 的 {@link BlockPSDTop}：方块状态（air_left / air_right / persistent /
 * propagate_property / facing）、方块实体（{@link BlockPSDTop.TileEntityPSDTop}）与渲染器
 * 全部沿用 MTR 原生实现，只把物品换成北京款。blockstate 见
 * {@code assets/use/blockstates/psd_top_beijing.json}（模型路径已指向 use:block/psd_top_*）。</p>
 */
public class BlockPSDTopBeijing extends BlockPSDTop
{
    @Override
    public Item asItem() {
        return UseItems.PSD_TOP_BEIJING_ITEM.get();
    }
}
