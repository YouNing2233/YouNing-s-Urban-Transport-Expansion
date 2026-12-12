package younin.use.block;

import mtr.block.BlockPSDAPGDoorBase;
import mtr.mappings.BlockEntityMapper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockState;
import younin.use.UseBlockEntityTypes;
import younin.use.UseItems;
import younin.use.block.flag.BlockFlagPSDBeijing;

/**
 * 高站台门（北京、8 号线）。
 *
 * <p>与 {@link BlockPSDDoorBeijing}（1 号线款）结构完全一致，区别只是注册名与物品，
 * 以便在创造模式栏里作为独立的一扇门出现。门体检贴图沿用 MTR 的通用命名
 * （{@code psd_door_bottom_left.png} 等），所以外观与现有北京门相同。</p>
 */
public class BlockPSDDoorBeijing8 extends BlockPSDAPGDoorBase implements BlockFlagPSDBeijing
{
    @Override
    public Item asItem() {
        return UseItems.PSD_DOOR_BEIJING_8_ITEM.get();
    }

    @Override
    public BlockEntityMapper createBlockEntity(BlockPos pos, BlockState state) {
        return new TileEntityPSDDoorBeijing8(pos, state);
    }

    public static class TileEntityPSDDoorBeijing8 extends BlockPSDAPGDoorBase.TileEntityPSDAPGDoorBase
    {
        public TileEntityPSDDoorBeijing8(BlockPos pos, BlockState state) {
            super(UseBlockEntityTypes.PSD_DOOR_BEIJING_8.get(), pos, state);
        }
    }
}
