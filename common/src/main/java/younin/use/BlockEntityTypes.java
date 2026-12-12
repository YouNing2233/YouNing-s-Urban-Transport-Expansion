package younin.use;

import mtr.RegistryObject;
import mtr.mappings.RegistryUtilities;
import net.minecraft.world.level.block.entity.BlockEntityType;
import younin.use.block.*;

public interface BlockEntityTypes
{

    RegistryObject<BlockEntityType<BlockAPGDoorBeijing.TileEntityAPGDoorBeijing>> APG_DOOR_TIANJIN_TILE_ENTITY = new RegistryObject<>(() -> RegistryUtilities.getBlockEntityType(BlockAPGDoorBeijing.TileEntityAPGDoorBeijing::new, BlockList.APG_DOOR_TIANJIN.get()));
    RegistryObject<BlockEntityType<BlockAPGDoorBeijingTRT.TileEntityAPGDoorBeijingTRT>> APG_DOOR_TIANJIN_TRT_TILE_ENTITY = new RegistryObject<>(() -> RegistryUtilities.getBlockEntityType(BlockAPGDoorBeijingTRT.TileEntityAPGDoorBeijingTRT::new, BlockList.APG_DOOR_TIANJIN_TRT.get()));
    RegistryObject<BlockEntityType<BlockAPGDoorBeijingBMT.TileEntityAPGDoorBeijingBMT>> APG_DOOR_TIANJIN_BMT_TILE_ENTITY = new RegistryObject<>(() -> RegistryUtilities.getBlockEntityType(BlockAPGDoorBeijingBMT.TileEntityAPGDoorBeijingBMT::new, BlockList.APG_DOOR_TIANJIN_BMT.get()));
    RegistryObject<BlockEntityType<BlockAPGDoorBeijingJinjing.TileEntityAPGDoorBeijingJinjing>> APG_DOOR_TIANJIN_JINJING_TILE_ENTITY = new RegistryObject<>(() -> RegistryUtilities.getBlockEntityType(BlockAPGDoorBeijingJinjing.TileEntityAPGDoorBeijingJinjing::new, BlockList.APG_DOOR_TIANJIN_JINJING.get()));
    RegistryObject<BlockEntityType<BlockAPGDoorSingle.TileEntityAPGDoorSingle>> APG_DOOR_SINGLE_LEFT_TILE_ENTITY = new RegistryObject<>(() -> RegistryUtilities.getBlockEntityType((pos, state) -> new BlockAPGDoorSingle.TileEntityAPGDoorSingle(pos, state, true), BlockList.APG_DOOR_SINGLE_LEFT.get()));
    RegistryObject<BlockEntityType<BlockAPGDoorSingle.TileEntityAPGDoorSingle>> APG_DOOR_SINGLE_RIGHT_TILE_ENTITY = new RegistryObject<>(() -> RegistryUtilities.getBlockEntityType((pos, state) -> new BlockAPGDoorSingle.TileEntityAPGDoorSingle(pos, state, false), BlockList.APG_DOOR_SINGLE_RIGHT.get()));
    RegistryObject<BlockEntityType<BlockAPGGlassBeijingTRT.TileEntityAPGGlassBeijingTRT>> APG_GLASS_TIANJIN_TRT_TILE_ENTITY = new RegistryObject<>(() -> RegistryUtilities.getBlockEntityType(BlockAPGGlassBeijingTRT.TileEntityAPGGlassBeijingTRT::new, BlockList.APG_GLASS_TIANJIN_TRT.get()));
    RegistryObject<BlockEntityType<BlockAPGGlassBeijingBMT.TileEntityAPGGlassBeijingBMT>> APG_GLASS_TIANJIN_BMT_TILE_ENTITY = new RegistryObject<>(() -> RegistryUtilities.getBlockEntityType(BlockAPGGlassBeijingBMT.TileEntityAPGGlassBeijingBMT::new, BlockList.APG_GLASS_TIANJIN_BMT.get()));
    RegistryObject<BlockEntityType<BlockAPGGlassBeijingJinjing.TileEntityAPGGlassBeijingJinjing>> APG_GLASS_TIANJIN_JINJING_TILE_ENTITY = new RegistryObject<>(() -> RegistryUtilities.getBlockEntityType(BlockAPGGlassBeijingJinjing.TileEntityAPGGlassBeijingJinjing::new, BlockList.APG_GLASS_TIANJIN_JINJING.get()));
    RegistryObject<BlockEntityType<BlockPSDDoorBeijing.TileEntityPSDDoorBeijing>> PSD_DOOR_TIANJIN_TILE_ENTITY = new RegistryObject<>(() -> RegistryUtilities.getBlockEntityType(BlockPSDDoorBeijing.TileEntityPSDDoorBeijing::new, BlockList.PSD_DOOR_TIANJIN.get()));
    RegistryObject<BlockEntityType<BlockPSDDoorBeijingBMT.TileEntityPSDDoorBeijingBMT>> PSD_DOOR_TIANJIN_BMT_TILE_ENTITY = new RegistryObject<>(() -> RegistryUtilities.getBlockEntityType(BlockPSDDoorBeijingBMT.TileEntityPSDDoorBeijingBMT::new, BlockList.PSD_DOOR_TIANJIN_BMT.get()));
    RegistryObject<BlockEntityType<BlockPSDDoorBeijingJinjing.TileEntityPSDDoorBeijingJinjing>> PSD_DOOR_TIANJIN_JINJING_TILE_ENTITY = new RegistryObject<>(() -> RegistryUtilities.getBlockEntityType(BlockPSDDoorBeijingJinjing.TileEntityPSDDoorBeijingJinjing::new, BlockList.PSD_DOOR_TIANJIN_JINJING.get()));
    RegistryObject<BlockEntityType<BlockPSDDoorBeijingWide.TileEntityPSDDoorBeijingWide>> PSD_DOOR_TIANJIN_WIDE_TILE_ENTITY = new RegistryObject<>(() -> RegistryUtilities.getBlockEntityType(BlockPSDDoorBeijingWide.TileEntityPSDDoorBeijingWide::new, BlockList.PSD_DOOR_TIANJIN_WIDE.get()));
    RegistryObject<BlockEntityType<BlockAPGDoorBeijingWide.TileEntityAPGDoorBeijingWide>> APG_DOOR_TIANJIN_WIDE_TILE_ENTITY = new RegistryObject<>(() -> RegistryUtilities.getBlockEntityType(BlockAPGDoorBeijingWide.TileEntityAPGDoorBeijingWide::new, BlockList.APG_DOOR_TIANJIN_WIDE.get()));
    RegistryObject<BlockEntityType<BlockPSDDoorSingle.TileEntityPSDDoorSingle>> PSD_DOOR_SINGLE_LEFT_TILE_ENTITY = new RegistryObject<>(() -> RegistryUtilities.getBlockEntityType((pos, state) -> new BlockPSDDoorSingle.TileEntityPSDDoorSingle(pos, state, true), BlockList.PSD_DOOR_SINGLE_LEFT.get()));
    RegistryObject<BlockEntityType<BlockPSDDoorSingle.TileEntityPSDDoorSingle>> PSD_DOOR_SINGLE_RIGHT_TILE_ENTITY = new RegistryObject<>(() -> RegistryUtilities.getBlockEntityType((pos, state) -> new BlockPSDDoorSingle.TileEntityPSDDoorSingle(pos, state, false), BlockList.PSD_DOOR_SINGLE_RIGHT.get()));
    RegistryObject<BlockEntityType<BlockPSDTopBeijing.TileEntityPSDTopBeijing>> PSD_TOP_TIANJIN_TILE_ENTITY = new RegistryObject<>(() -> RegistryUtilities.getBlockEntityType((pos, state) -> new BlockPSDTopBeijing.TileEntityPSDTopBeijing(pos, state, false), BlockList.PSD_TOP_TIANJIN.get()));
    RegistryObject<BlockEntityType<BlockPSDTopBeijing.TileEntityPSDTopBeijing>> PSD_TOP_TIANJIN_JINJING_TILE_ENTITY = new RegistryObject<>(() -> RegistryUtilities.getBlockEntityType((pos, state) -> new BlockPSDTopBeijing.TileEntityPSDTopBeijing(pos, state, true), BlockList.PSD_TOP_TIANJIN_JINJING.get()));
    RegistryObject<BlockEntityType<BlockPSDTopBeijingWide.TileEntityPSDTopBeijingWide>> PSD_TOP_TIANJIN_WIDE_TILE_ENTITY = new RegistryObject<>(() -> RegistryUtilities.getBlockEntityType(BlockPSDTopBeijingWide.TileEntityPSDTopBeijingWide::new, BlockList.PSD_TOP_TIANJIN_WIDE.get()));
    RegistryObject<BlockEntityType<BlockPSDTopBeijingBMT.TileEntityPSDTopBeijingBMT>> PSD_TOP_TIANJIN_BMT_TILE_ENTITY = new RegistryObject<>(() -> RegistryUtilities.getBlockEntityType(BlockPSDTopBeijingBMT.TileEntityPSDTopBeijingBMT::new, BlockList.PSD_TOP_TIANJIN_BMT.get()));
}
