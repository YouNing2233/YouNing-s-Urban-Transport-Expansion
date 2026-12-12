package younin.use.block;

import mtr.mappings.BlockEntityMapper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import younin.use.BlockEntityTypes;

/**
 * Line 2 flavour of the header-mounted PIDS: same block, same behaviour, different board drawing.
 *
 * @author __Lingxii__ (Architectury multi-platform port)
 * @see BlockPIDSBeijingPsdTop
 */
public class BlockPIDSBeijing2PsdTop extends BlockPIDSBeijingPsdTop {

    public BlockPIDSBeijing2PsdTop() {
        super();
    }

    @Override
    public BlockEntityMapper createBlockEntity(BlockPos pos, BlockState state) {
        return new TileEntityBlockPIDSBeijing2PsdTop(pos, state);
    }

    public static class TileEntityBlockPIDSBeijing2PsdTop extends TileEntityBlockPIDSBeijingPsdTop {

        public TileEntityBlockPIDSBeijing2PsdTop(BlockPos pos, BlockState state) {
            super(BlockEntityTypes.PIDS_TIANJIN_2_PSD_TOP_TILE_ENTITY.get(), pos, state);
        }

        protected TileEntityBlockPIDSBeijing2PsdTop(BlockEntityType<?> type, BlockPos pos, BlockState state) {
            super(type, pos, state);
        }
    }
}
