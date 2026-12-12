package younin.use.block;

import mtr.block.BlockPSDTop;
import mtr.mappings.BlockEntityMapper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockState;
import younin.use.UseBlockEntityTypes;
import younin.use.UseItems;

/**
 * 北京款吊板（屏蔽门上方灯箱面板）。
 *
 * <p>直接继承 MTR 的 {@link BlockPSDTop}，方块状态（air_left / air_right / persistent /
 * propagate_property / facing）与 blockstate 全部沿用 MTR 原生定义，不新增属性，
 * 与 TJM 的 BlockPSDTopTianjin 同一做法。</p>
 */
public class BlockPSDTopBeijing extends BlockPSDTop
{
    @Override
    public Item asItem() {
        return UseItems.PSD_TOP_BEIJING_ITEM.get();
    }

    @Override
    public BlockEntityMapper createBlockEntity(BlockPos pos, BlockState state) {
        return new TileEntityPSDTopBeijing(pos, state);
    }

    public static class TileEntityPSDTopBeijing extends BlockPSDTop.TileEntityPSDTop
    {
        public TileEntityPSDTopBeijing(BlockPos pos, BlockState state) {
            super(UseBlockEntityTypes.PSD_TOP_BEIJING.get(), pos, state);
        }
    }
}
