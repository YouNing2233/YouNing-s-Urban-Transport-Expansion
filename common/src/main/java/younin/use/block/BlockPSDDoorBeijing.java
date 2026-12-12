package younin.use.block;

import mtr.block.BlockPSDAPGDoorBase;
import mtr.mappings.BlockEntityMapper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockState;
import younin.use.UseBlockEntityTypes;
import younin.use.UseItems;
import younin.use.block.flag.BlockFlagPSDBeijing;

public class BlockPSDDoorBeijing extends BlockPSDAPGDoorBase implements BlockFlagPSDBeijing
{
    public BlockPSDDoorBeijing(net.minecraft.world.level.block.state.BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    public Item asItem() {
        return UseItems.PSD_DOOR_BEIJING_ITEM.get();
    }

    @Override
    public BlockEntityMapper createBlockEntity(BlockPos pos, BlockState state) {
        return new TileEntityPSDDoorBeijing(pos, state);
    }

    public static class TileEntityPSDDoorBeijing extends BlockPSDAPGDoorBase.TileEntityPSDAPGDoorBase
    {
        public TileEntityPSDDoorBeijing(BlockPos pos, BlockState state) {
            super(UseBlockEntityTypes.PSD_DOOR_BEIJING.get(), pos, state);
        }
    }
}
