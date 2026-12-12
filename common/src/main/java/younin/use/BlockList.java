package younin.use;

import mtr.Blocks;
import mtr.RegistryObject;
import mtr.block.BlockPlatform;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import younin.use.block.*;
import younin.use.block.base.StairBlock;

public interface BlockList
{

    RegistryObject<Block> APG_DOOR_TIANJIN_BMT = new RegistryObject<>(BlockAPGDoorBeijingBMT::new);
    RegistryObject<Block> APG_GLASS_TIANJIN_BMT = new RegistryObject<>(BlockAPGGlassBeijingBMT::new);
    RegistryObject<Block> PSD_TOP_TIANJIN = new RegistryObject<>(() -> new BlockPSDTopBeijing(false));
    RegistryObject<Block> PSD_TOP_TIANJIN_JINJING = new RegistryObject<>(() -> new BlockPSDTopBeijing(true));
    RegistryObject<Block> PSD_TOP_TIANJIN_WIDE = new RegistryObject<>(BlockPSDTopBeijingWide::new);
    RegistryObject<Block> PSD_TOP_TIANJIN_BMT = new RegistryObject<>(BlockPSDTopBeijingBMT::new);
}
