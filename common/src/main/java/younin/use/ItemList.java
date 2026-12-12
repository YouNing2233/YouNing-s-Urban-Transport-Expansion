package younin.use;

import mtr.RegistryObject;
import mtr.item.ItemWithCreativeTabBase;
import net.minecraft.world.item.Item;
import younin.use.item.ItemPSDAPGBeijingBase;
import younin.use.item.ItemPSDDoorBeijingWide;

public interface ItemList
{

    RegistryObject<Item> WRENCH = new RegistryObject<>(() -> new ItemWithCreativeTabBase(BeijingMetro.CREATIVE_MODE_TAB, properties -> properties.stacksTo(1)));
    RegistryObject<Item> APG_DOOR_TIANJIN = new RegistryObject<>(() -> new ItemPSDAPGBeijingBase(BlockList.APG_DOOR_TIANJIN));
    RegistryObject<Item> APG_DOOR_TIANJIN_TRT = new RegistryObject<>(() -> new ItemPSDAPGBeijingBase(BlockList.APG_DOOR_TIANJIN_TRT));
    RegistryObject<Item> APG_DOOR_TIANJIN_BMT = new RegistryObject<>(() -> new ItemPSDAPGBeijingBase(BlockList.APG_DOOR_TIANJIN_BMT));
    RegistryObject<Item> APG_DOOR_TIANJIN_JINJING = new RegistryObject<>(() -> new ItemPSDAPGBeijingBase(BlockList.APG_DOOR_TIANJIN_JINJING));
    RegistryObject<Item> APG_DOOR_SINGLE_LEFT = new RegistryObject<>(() -> new ItemPSDAPGBeijingBase(BlockList.APG_DOOR_SINGLE_LEFT));
    RegistryObject<Item> APG_DOOR_SINGLE_RIGHT = new RegistryObject<>(() -> new ItemPSDAPGBeijingBase(BlockList.APG_DOOR_SINGLE_RIGHT));
    RegistryObject<Item> APG_GLASS_TIANJIN = new RegistryObject<>(() -> new ItemPSDAPGBeijingBase(BlockList.APG_GLASS_TIANJIN));
    RegistryObject<Item> APG_GLASS_TIANJIN_TRT = new RegistryObject<>(() -> new ItemPSDAPGBeijingBase(BlockList.APG_GLASS_TIANJIN_TRT));
    RegistryObject<Item> APG_GLASS_TIANJIN_BMT = new RegistryObject<>(() -> new ItemPSDAPGBeijingBase(BlockList.APG_GLASS_TIANJIN_BMT));
    RegistryObject<Item> APG_GLASS_TIANJIN_JINJING = new RegistryObject<>(() -> new ItemPSDAPGBeijingBase(BlockList.APG_GLASS_TIANJIN_JINJING));
    RegistryObject<Item> APG_GLASS_END_TIANJIN = new RegistryObject<>(() -> new ItemPSDAPGBeijingBase(BlockList.APG_GLASS_END_TIANJIN));
    RegistryObject<Item> APG_GLASS_END_TIANJIN_TRT = new RegistryObject<>(() -> new ItemPSDAPGBeijingBase(BlockList.APG_GLASS_END_TIANJIN_TRT));
    RegistryObject<Item> APG_GLASS_END_TIANJIN_BMT = new RegistryObject<>(() -> new ItemPSDAPGBeijingBase(BlockList.APG_GLASS_END_TIANJIN_BMT));
    RegistryObject<Item> APG_GLASS_END_TIANJIN_JINJING = new RegistryObject<>(() -> new ItemPSDAPGBeijingBase(BlockList.APG_GLASS_END_TIANJIN_JINJING));
    RegistryObject<Item> PSD_DOOR_TIANJIN = new RegistryObject<>(() -> new ItemPSDAPGBeijingBase(BlockList.PSD_DOOR_TIANJIN));
    RegistryObject<Item> PSD_DOOR_TIANJIN_BMT = new RegistryObject<>(() -> new ItemPSDAPGBeijingBase(BlockList.PSD_DOOR_TIANJIN_BMT));
    RegistryObject<Item> PSD_DOOR_TIANJIN_JINJING = new RegistryObject<>(() -> new ItemPSDAPGBeijingBase(BlockList.PSD_DOOR_TIANJIN_JINJING));
    RegistryObject<Item> PSD_DOOR_TIANJIN_WIDE = new RegistryObject<>(() -> new ItemPSDDoorBeijingWide(BlockList.PSD_DOOR_TIANJIN_WIDE));
    RegistryObject<Item> APG_DOOR_TIANJIN_WIDE = new RegistryObject<>(() -> new ziyue.use.item.ItemAPGDoorBeijingWide(BlockList.APG_DOOR_TIANJIN_WIDE));
    RegistryObject<Item> PSD_DOOR_SINGLE_LEFT = new RegistryObject<>(() -> new ItemPSDAPGBeijingBase(BlockList.PSD_DOOR_SINGLE_LEFT));
    RegistryObject<Item> PSD_DOOR_SINGLE_RIGHT = new RegistryObject<>(() -> new ItemPSDAPGBeijingBase(BlockList.PSD_DOOR_SINGLE_RIGHT));
    RegistryObject<Item> PSD_GLASS_TIANJIN = new RegistryObject<>(() -> new ItemPSDAPGBeijingBase(BlockList.PSD_GLASS_TIANJIN));
    RegistryObject<Item> PSD_GLASS_TIANJIN_BMT = new RegistryObject<>(() -> new ItemPSDAPGBeijingBase(BlockList.PSD_GLASS_TIANJIN_BMT));
    RegistryObject<Item> PSD_GLASS_TIANJIN_JINJING = new RegistryObject<>(() -> new ItemPSDAPGBeijingBase(BlockList.PSD_GLASS_TIANJIN_JINJING));
    RegistryObject<Item> PSD_GLASS_END_TIANJIN = new RegistryObject<>(() -> new ItemPSDAPGBeijingBase(BlockList.PSD_GLASS_END_TIANJIN));
    RegistryObject<Item> PSD_GLASS_END_TIANJIN_BMT = new RegistryObject<>(() -> new ItemPSDAPGBeijingBase(BlockList.PSD_GLASS_END_TIANJIN_BMT));
    RegistryObject<Item> PSD_GLASS_END_TIANJIN_JINJING = new RegistryObject<>(() -> new ItemPSDAPGBeijingBase(BlockList.PSD_GLASS_END_TIANJIN_JINJING));
}
