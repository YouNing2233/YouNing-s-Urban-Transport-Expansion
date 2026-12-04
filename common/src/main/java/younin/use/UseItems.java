package younin.use;

import dev.architectury.registry.CreativeTabRegistry;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import younin.use.block.BlockPidsBj;
import younin.use.block.BlockPidsBjSingle;
import younin.use.block.UseEmblem;
import younin.use.item.DispatcherBaton;

public final class UseItems {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Use.MOD_ID, Registries.BLOCK);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Use.MOD_ID, Registries.ITEM);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Use.MOD_ID, Registries.CREATIVE_MODE_TAB);

    public static final RegistrySupplier<CreativeModeTab> MAIN_TAB = TABS.register("main",
            () -> CreativeTabRegistry.create(Component.translatable("itemGroup.use.main"), () -> new ItemStack(UseItems.USE_EMBLEM_ITEM.get())));
    public static final RegistrySupplier<CreativeModeTab> BEIJING_TAB = TABS.register("beijing",
            () -> CreativeTabRegistry.create(Component.translatable("itemGroup.use.beijing"), () -> new ItemStack(UseItems.USE_EMBLEM_ITEM.get())));

    public static final RegistrySupplier<Block> USE_EMBLEM = BLOCKS.register("use_emblem",
            () -> new UseEmblem(BlockBehaviour.Properties.of().strength(3.0F, 6.0F).sound(SoundType.METAL).noOcclusion()));

    public static final RegistrySupplier<Item> USE_EMBLEM_ITEM = ITEMS.register("use_emblem",
            () -> new BlockItem(USE_EMBLEM.get(), new Item.Properties()));

    public static final RegistrySupplier<Block> PIDS_BJ = BLOCKS.register("pids_bj",
            () -> new BlockPidsBj(BlockBehaviour.Properties.of().strength(1.5F).sound(SoundType.METAL).noOcclusion()));

    public static final RegistrySupplier<Block> PIDS_BJ_SINGLE = BLOCKS.register("pids_bj_single",
            () -> new BlockPidsBjSingle(BlockBehaviour.Properties.of().strength(1.5F).sound(SoundType.METAL).noOcclusion()));

    public static final RegistrySupplier<Item> PIDS_BJ_ITEM = ITEMS.register("pids_bj",
            () -> new BlockItem(PIDS_BJ.get(), new Item.Properties()));

    public static final RegistrySupplier<Item> PIDS_BJ_SINGLE_ITEM = ITEMS.register("pids_bj_single",
            () -> new BlockItem(PIDS_BJ_SINGLE.get(), new Item.Properties()));

    public static final RegistrySupplier<Item> DISPATCHER_BATON = ITEMS.register("dispatcher_baton",
            () -> new DispatcherBaton(new Item.Properties()));

    // ── 三扇宽屏蔽门 / 三格吊板（按要求暂停注册）────────────────────
    // 代码仍保留在 block/、item/、render/ 下，恢复时把下面注释放开，
    // 并同步放开 UseBlockEntityTypes 与 UseClient 里对应的行。
    //
    // public static final RegistrySupplier<Block> PSD_DOOR_WIDE = BLOCKS.register("psd_door_wide",
    //         BlockPSDDoorWide::new);
    //
    // public static final RegistrySupplier<Block> APG_DOOR_WIDE = BLOCKS.register("apg_door_wide",
    //         BlockAPGDoorWide::new);
    //
    // public static final RegistrySupplier<Item> PSD_DOOR_WIDE_ITEM = ITEMS.register("psd_door_wide",
    //         () -> new ItemWidePsdDoor(PSD_DOOR_WIDE, new Item.Properties().stacksTo(1)));
    //
    // public static final RegistrySupplier<Item> APG_DOOR_WIDE_ITEM = ITEMS.register("apg_door_wide",
    //         () -> new ItemWideApgDoor(APG_DOOR_WIDE, new Item.Properties().stacksTo(1)));
    //
    // public static final RegistrySupplier<Block> PSD_TOP_WIDE = BLOCKS.register("psd_top_wide",
    //         BlockPSDTopWide::new);
    //
    // public static final RegistrySupplier<Item> PSD_TOP_WIDE_ITEM = ITEMS.register("psd_top_wide",
    //         () -> new BlockItem(PSD_TOP_WIDE.get(), new Item.Properties()));

    static {
        CreativeTabRegistry.append(BEIJING_TAB, PIDS_BJ_ITEM.get(), PIDS_BJ_SINGLE_ITEM.get());
    }

    private UseItems() {
    }

    public static void register() {
        BLOCKS.register();
        ITEMS.register();
        TABS.register();
        UseBlockEntityTypes.register();
        CreativeTabRegistry.append(MAIN_TAB, DISPATCHER_BATON.get(), USE_EMBLEM_ITEM.get());
        // CreativeTabRegistry.append(BEIJING_TAB, PSD_DOOR_WIDE_ITEM.get(), APG_DOOR_WIDE_ITEM.get());
    }
}
