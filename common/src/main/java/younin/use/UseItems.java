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
import younin.use.block.BlockLogo;
import younin.use.block.BlockPidsBj;
import younin.use.block.BlockPidsBjSingle;
import younin.use.block.BlockPidsBjPole;
import younin.use.block.BlockStationNameBj;
import younin.use.block.UseEmblem;

public final class UseItems {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Use.MOD_ID, Registries.BLOCK);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Use.MOD_ID, Registries.ITEM);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Use.MOD_ID, Registries.CREATIVE_MODE_TAB);

    public static final RegistrySupplier<CreativeModeTab> BEIJING_TAB = TABS.register("beijing",
            () -> CreativeTabRegistry.create(Component.translatable("itemGroup.use.beijing"), () -> new ItemStack(UseItems.LOGO_ITEM.get())));

    /** 指示牌（北京）独立页签：避免 46 个长度/单双层变体把「北京地铁」页签挤乱。 */
    public static final RegistrySupplier<CreativeModeTab> SIGN_TAB = TABS.register("railway_signs",
            () -> CreativeTabRegistry.create(Component.translatable("itemGroup.use.railway_signs"), () -> new ItemStack(UseItems.RAILWAY_SIGN_WALL_BJ_4_EVEN_ITEM.get())));



    public static final RegistrySupplier<Block> LOGO_BJ_FLAT = BLOCKS.register("logo_bj_flat",
            () -> new younin.use.block.BlockLogoBjFlat(BlockBehaviour.Properties.of().strength(0.5F)
                    .sound(SoundType.METAL).noOcclusion()));

    public static final RegistrySupplier<Item> LOGO_BJ_FLAT_ITEM = ITEMS.register("logo_bj_flat",
            () -> new BlockItem(LOGO_BJ_FLAT.get(), new Item.Properties()));

    public static final RegistrySupplier<Block> LOGO = BLOCKS.register("logo", BlockLogo::new);

    public static final RegistrySupplier<Item> LOGO_ITEM = ITEMS.register("logo",
            () -> new BlockItem(LOGO.get(), new Item.Properties()));

    public static final RegistrySupplier<Block> STATION_NAME_ENTRANCE_BJ = BLOCKS.register("station_name_entrance_bj",
            () -> new BlockStationNameBj(BlockStationNameBj.Style.BLACK_BIG, false));

    public static final RegistrySupplier<Item> STATION_NAME_ENTRANCE_BJ_ITEM = ITEMS.register("station_name_entrance_bj",
            () -> new younin.use.item.ItemStationNameBj(STATION_NAME_ENTRANCE_BJ.get(), new Item.Properties()));

    public static final RegistrySupplier<Block> STATION_NAME_ENTRANCE_BJ_PINYIN = BLOCKS.register("station_name_entrance_bj_pinyin",
            () -> new BlockStationNameBj(BlockStationNameBj.Style.BLACK_BIG, true));

    public static final RegistrySupplier<Item> STATION_NAME_ENTRANCE_BJ_PINYIN_ITEM = ITEMS.register("station_name_entrance_bj_pinyin",
            () -> new younin.use.item.ItemStationNameBj(STATION_NAME_ENTRANCE_BJ_PINYIN.get(), new Item.Properties()));

    public static final RegistrySupplier<Block> STATION_NAME_ENTRANCE_BJ_LINE4 = BLOCKS.register("station_name_entrance_bj_line4",
            () -> new BlockStationNameBj(BlockStationNameBj.Style.NAVY_CHIPS, false));

    public static final RegistrySupplier<Item> STATION_NAME_ENTRANCE_BJ_LINE4_ITEM = ITEMS.register("station_name_entrance_bj_line4",
            () -> new younin.use.item.ItemStationNameBj(STATION_NAME_ENTRANCE_BJ_LINE4.get(), new Item.Properties()));

    public static final RegistrySupplier<Block> STATION_NAME_ENTRANCE_BJ_LINE4_PINYIN = BLOCKS.register("station_name_entrance_bj_line4_pinyin",
            () -> new BlockStationNameBj(BlockStationNameBj.Style.NAVY_CHIPS, true));

    public static final RegistrySupplier<Item> STATION_NAME_ENTRANCE_BJ_LINE4_PINYIN_ITEM = ITEMS.register("station_name_entrance_bj_line4_pinyin",
            () -> new younin.use.item.ItemStationNameBj(STATION_NAME_ENTRANCE_BJ_LINE4_PINYIN.get(), new Item.Properties()));

    public static final RegistrySupplier<Block> STATION_NAME_ENTRANCE_BJ_S1 = BLOCKS.register("station_name_entrance_bj_s1",
            () -> new BlockStationNameBj(BlockStationNameBj.Style.BLACK_CHIPS, false));

    public static final RegistrySupplier<Item> STATION_NAME_ENTRANCE_BJ_S1_ITEM = ITEMS.register("station_name_entrance_bj_s1",
            () -> new younin.use.item.ItemStationNameBj(STATION_NAME_ENTRANCE_BJ_S1.get(), new Item.Properties()));

    public static final RegistrySupplier<Block> STATION_NAME_ENTRANCE_BJ_S1_PINYIN = BLOCKS.register("station_name_entrance_bj_s1_pinyin",
            () -> new BlockStationNameBj(BlockStationNameBj.Style.BLACK_CHIPS, true));

    public static final RegistrySupplier<Item> STATION_NAME_ENTRANCE_BJ_S1_PINYIN_ITEM = ITEMS.register("station_name_entrance_bj_s1_pinyin",
            () -> new younin.use.item.ItemStationNameBj(STATION_NAME_ENTRANCE_BJ_S1_PINYIN.get(), new Item.Properties()));

    public static final RegistrySupplier<Block> STATION_NAME_PROJECTOR_BJ = BLOCKS.register("station_name_projector_bj",
            () -> new younin.use.block.BlockStationNameProjectorBj());

    public static final RegistrySupplier<Item> STATION_NAME_PROJECTOR_BJ_ITEM = ITEMS.register("station_name_projector_bj",
            () -> new BlockItem(STATION_NAME_PROJECTOR_BJ.get(), new Item.Properties()));

    // ── 站名投影仪（北京、22号线）：同原版，改用演示春风楷渲染 ──
    public static final RegistrySupplier<Block> STATION_NAME_PROJECTOR_BJ_22 = BLOCKS.register("station_name_projector_bj_22",
            () -> new younin.use.block.BlockStationNameProjectorBj22());

    public static final RegistrySupplier<Item> STATION_NAME_PROJECTOR_BJ_22_ITEM = ITEMS.register("station_name_projector_bj_22",
            () -> new BlockItem(STATION_NAME_PROJECTOR_BJ_22.get(), new Item.Properties()));

    public static final RegistrySupplier<Block> PIDS_BJ = BLOCKS.register("pids_bj",
            () -> new BlockPidsBj());

    public static final RegistrySupplier<Block> PIDS_BJ_SINGLE = BLOCKS.register("pids_bj_single",
            () -> new BlockPidsBjSingle());
    public static final RegistrySupplier<Block> PIDS_BJ_POLE = BLOCKS.register("pids_bj_pole",
            () -> new BlockPidsBjPole());

    public static final RegistrySupplier<Item> PIDS_BJ_ITEM = ITEMS.register("pids_bj",
            () -> new BlockItem(PIDS_BJ.get(), new Item.Properties()));

    public static final RegistrySupplier<Item> PIDS_BJ_SINGLE_ITEM = ITEMS.register("pids_bj_single",
            () -> new BlockItem(PIDS_BJ_SINGLE.get(), new Item.Properties()));
    public static final RegistrySupplier<Item> PIDS_BJ_POLE_ITEM = ITEMS.register("pids_bj_pole",
            () -> new BlockItem(PIDS_BJ_POLE.get(), new Item.Properties()));

    // ── 列车时刻表（北京）：贴墙 1×1 ──
    public static final RegistrySupplier<Block> TIMETABLE_BJ = BLOCKS.register("timetable_bj",
            () -> new younin.use.block.BlockTimetableBj());

    public static final RegistrySupplier<Item> TIMETABLE_BJ_ITEM = ITEMS.register("timetable_bj",
            () -> new BlockItem(TIMETABLE_BJ.get(), new Item.Properties()));

    // ── 列车时刻表（北京、22 号线）：与北京款同行为，仅版式不同 ──
    public static final RegistrySupplier<Block> TIMETABLE_BJ_22 = BLOCKS.register("timetable_bj_22",
            () -> new younin.use.block.BlockTimetableBj22());

    public static final RegistrySupplier<Item> TIMETABLE_BJ_22_ITEM = ITEMS.register("timetable_bj_22",
            () -> new BlockItem(TIMETABLE_BJ_22.get(), new Item.Properties()));

    // ── AED 自动体外除颤器（北京）：纯装饰，无方块实体、无交互 ──
    public static final RegistrySupplier<Block> AED_CABINET = BLOCKS.register("aed_cabinet",
            () -> new younin.use.block.BlockAedCabinet());

    public static final RegistrySupplier<Item> AED_CABINET_ITEM = ITEMS.register("aed_cabinet",
            () -> new BlockItem(AED_CABINET.get(), new Item.Properties()));

    // ── 不锈钢座椅（北京）：纯装饰，无方块实体、无交互 ──
    public static final RegistrySupplier<Block> SEAT_STEEL_BJ = BLOCKS.register("seat_steel_bj",
            () -> new younin.use.block.BlockSeatSteelBj());

    public static final RegistrySupplier<Item> SEAT_STEEL_BJ_ITEM = ITEMS.register("seat_steel_bj",
            () -> new BlockItem(SEAT_STEEL_BJ.get(), new Item.Properties()));

    // ── 站名牌（北京、22号线）：左右双格贴墙薄板，动态站名+线路色条 ──
    public static final RegistrySupplier<Block> STATION_NAME_BJ_22 = BLOCKS.register("station_name_bj_22",
            () -> new younin.use.block.BlockStationNameBj22());

    public static final RegistrySupplier<Item> STATION_NAME_BJ_22_ITEM = ITEMS.register("station_name_bj_22",
            () -> new BlockItem(STATION_NAME_BJ_22.get(), new Item.Properties()));

    // ── 北京路线牌（墙上 / 立柱，无灯）：继承 MTR 原版，自绘参3版式 ──
    // ── 出入口站牌（北京）：单格贴墙方牌，站名/线路取 MTR，出口字母刷子可改 ──
    public static final RegistrySupplier<Block> ENTRANCE_SIGN_BJ = BLOCKS.register("entrance_sign_bj",
            () -> new younin.use.block.BlockEntranceSignBj());
    public static final RegistrySupplier<Item> ENTRANCE_SIGN_BJ_ITEM = ITEMS.register("entrance_sign_bj",
            () -> new BlockItem(ENTRANCE_SIGN_BJ.get(), new Item.Properties()));

    public static final RegistrySupplier<Block> ROUTE_SIGN_BJ_WALL = BLOCKS.register("route_sign_bj_wall",
            younin.use.block.BlockRouteSignBj.Wall::new);
    public static final RegistrySupplier<Block> ROUTE_SIGN_BJ_STANDING = BLOCKS.register("route_sign_bj_standing",
            younin.use.block.BlockRouteSignBj.Standing::new);
    public static final RegistrySupplier<Item> ROUTE_SIGN_BJ_WALL_ITEM = ITEMS.register("route_sign_bj_wall",
            () -> new BlockItem(ROUTE_SIGN_BJ_WALL.get(), new Item.Properties()));
    public static final RegistrySupplier<Item> ROUTE_SIGN_BJ_STANDING_ITEM = ITEMS.register("route_sign_bj_standing",
            () -> new BlockItem(ROUTE_SIGN_BJ_STANDING.get(), new Item.Properties()));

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

    // ── 指示牌（北京、靠墙）/（北京、靠墙、双层）：TJM 同款 2~13 格奇偶长度体系 ──
    public static final RegistrySupplier<Block> RAILWAY_SIGN_WALL_BJ_2_EVEN = BLOCKS.register("railway_sign_wall_bj_2_even",
            () -> new younin.use.block.BlockRailwaySignWallBj.Single(2, false));
    public static final RegistrySupplier<Item> RAILWAY_SIGN_WALL_BJ_2_EVEN_ITEM = ITEMS.register("railway_sign_wall_bj_2_even",
            () -> new BlockItem(RAILWAY_SIGN_WALL_BJ_2_EVEN.get(), new Item.Properties()));
    public static final RegistrySupplier<Block> RAILWAY_SIGN_WALL_DOUBLE_BJ_2_EVEN = BLOCKS.register("railway_sign_wall_double_bj_2_even",
            () -> new younin.use.block.BlockRailwaySignWallBj.Double(2, false));
    public static final RegistrySupplier<Item> RAILWAY_SIGN_WALL_DOUBLE_BJ_2_EVEN_ITEM = ITEMS.register("railway_sign_wall_double_bj_2_even",
            () -> new BlockItem(RAILWAY_SIGN_WALL_DOUBLE_BJ_2_EVEN.get(), new Item.Properties()));
    public static final RegistrySupplier<Block> RAILWAY_SIGN_WALL_BJ_3_ODD = BLOCKS.register("railway_sign_wall_bj_3_odd",
            () -> new younin.use.block.BlockRailwaySignWallBj.Single(3, true));
    public static final RegistrySupplier<Item> RAILWAY_SIGN_WALL_BJ_3_ODD_ITEM = ITEMS.register("railway_sign_wall_bj_3_odd",
            () -> new BlockItem(RAILWAY_SIGN_WALL_BJ_3_ODD.get(), new Item.Properties()));
    public static final RegistrySupplier<Block> RAILWAY_SIGN_WALL_DOUBLE_BJ_3_ODD = BLOCKS.register("railway_sign_wall_double_bj_3_odd",
            () -> new younin.use.block.BlockRailwaySignWallBj.Double(3, true));
    public static final RegistrySupplier<Item> RAILWAY_SIGN_WALL_DOUBLE_BJ_3_ODD_ITEM = ITEMS.register("railway_sign_wall_double_bj_3_odd",
            () -> new BlockItem(RAILWAY_SIGN_WALL_DOUBLE_BJ_3_ODD.get(), new Item.Properties()));
    public static final RegistrySupplier<Block> RAILWAY_SIGN_WALL_BJ_3_EVEN = BLOCKS.register("railway_sign_wall_bj_3_even",
            () -> new younin.use.block.BlockRailwaySignWallBj.Single(3, false));
    public static final RegistrySupplier<Item> RAILWAY_SIGN_WALL_BJ_3_EVEN_ITEM = ITEMS.register("railway_sign_wall_bj_3_even",
            () -> new BlockItem(RAILWAY_SIGN_WALL_BJ_3_EVEN.get(), new Item.Properties()));
    public static final RegistrySupplier<Block> RAILWAY_SIGN_WALL_DOUBLE_BJ_3_EVEN = BLOCKS.register("railway_sign_wall_double_bj_3_even",
            () -> new younin.use.block.BlockRailwaySignWallBj.Double(3, false));
    public static final RegistrySupplier<Item> RAILWAY_SIGN_WALL_DOUBLE_BJ_3_EVEN_ITEM = ITEMS.register("railway_sign_wall_double_bj_3_even",
            () -> new BlockItem(RAILWAY_SIGN_WALL_DOUBLE_BJ_3_EVEN.get(), new Item.Properties()));
    public static final RegistrySupplier<Block> RAILWAY_SIGN_WALL_BJ_4_ODD = BLOCKS.register("railway_sign_wall_bj_4_odd",
            () -> new younin.use.block.BlockRailwaySignWallBj.Single(4, true));
    public static final RegistrySupplier<Item> RAILWAY_SIGN_WALL_BJ_4_ODD_ITEM = ITEMS.register("railway_sign_wall_bj_4_odd",
            () -> new BlockItem(RAILWAY_SIGN_WALL_BJ_4_ODD.get(), new Item.Properties()));
    public static final RegistrySupplier<Block> RAILWAY_SIGN_WALL_DOUBLE_BJ_4_ODD = BLOCKS.register("railway_sign_wall_double_bj_4_odd",
            () -> new younin.use.block.BlockRailwaySignWallBj.Double(4, true));
    public static final RegistrySupplier<Item> RAILWAY_SIGN_WALL_DOUBLE_BJ_4_ODD_ITEM = ITEMS.register("railway_sign_wall_double_bj_4_odd",
            () -> new BlockItem(RAILWAY_SIGN_WALL_DOUBLE_BJ_4_ODD.get(), new Item.Properties()));
    public static final RegistrySupplier<Block> RAILWAY_SIGN_WALL_BJ_4_EVEN = BLOCKS.register("railway_sign_wall_bj_4_even",
            () -> new younin.use.block.BlockRailwaySignWallBj.Single(4, false));
    public static final RegistrySupplier<Item> RAILWAY_SIGN_WALL_BJ_4_EVEN_ITEM = ITEMS.register("railway_sign_wall_bj_4_even",
            () -> new BlockItem(RAILWAY_SIGN_WALL_BJ_4_EVEN.get(), new Item.Properties()));
    public static final RegistrySupplier<Block> RAILWAY_SIGN_WALL_DOUBLE_BJ_4_EVEN = BLOCKS.register("railway_sign_wall_double_bj_4_even",
            () -> new younin.use.block.BlockRailwaySignWallBj.Double(4, false));
    public static final RegistrySupplier<Item> RAILWAY_SIGN_WALL_DOUBLE_BJ_4_EVEN_ITEM = ITEMS.register("railway_sign_wall_double_bj_4_even",
            () -> new BlockItem(RAILWAY_SIGN_WALL_DOUBLE_BJ_4_EVEN.get(), new Item.Properties()));
    public static final RegistrySupplier<Block> RAILWAY_SIGN_WALL_BJ_5_ODD = BLOCKS.register("railway_sign_wall_bj_5_odd",
            () -> new younin.use.block.BlockRailwaySignWallBj.Single(5, true));
    public static final RegistrySupplier<Item> RAILWAY_SIGN_WALL_BJ_5_ODD_ITEM = ITEMS.register("railway_sign_wall_bj_5_odd",
            () -> new BlockItem(RAILWAY_SIGN_WALL_BJ_5_ODD.get(), new Item.Properties()));
    public static final RegistrySupplier<Block> RAILWAY_SIGN_WALL_DOUBLE_BJ_5_ODD = BLOCKS.register("railway_sign_wall_double_bj_5_odd",
            () -> new younin.use.block.BlockRailwaySignWallBj.Double(5, true));
    public static final RegistrySupplier<Item> RAILWAY_SIGN_WALL_DOUBLE_BJ_5_ODD_ITEM = ITEMS.register("railway_sign_wall_double_bj_5_odd",
            () -> new BlockItem(RAILWAY_SIGN_WALL_DOUBLE_BJ_5_ODD.get(), new Item.Properties()));
    public static final RegistrySupplier<Block> RAILWAY_SIGN_WALL_BJ_5_EVEN = BLOCKS.register("railway_sign_wall_bj_5_even",
            () -> new younin.use.block.BlockRailwaySignWallBj.Single(5, false));
    public static final RegistrySupplier<Item> RAILWAY_SIGN_WALL_BJ_5_EVEN_ITEM = ITEMS.register("railway_sign_wall_bj_5_even",
            () -> new BlockItem(RAILWAY_SIGN_WALL_BJ_5_EVEN.get(), new Item.Properties()));
    public static final RegistrySupplier<Block> RAILWAY_SIGN_WALL_DOUBLE_BJ_5_EVEN = BLOCKS.register("railway_sign_wall_double_bj_5_even",
            () -> new younin.use.block.BlockRailwaySignWallBj.Double(5, false));
    public static final RegistrySupplier<Item> RAILWAY_SIGN_WALL_DOUBLE_BJ_5_EVEN_ITEM = ITEMS.register("railway_sign_wall_double_bj_5_even",
            () -> new BlockItem(RAILWAY_SIGN_WALL_DOUBLE_BJ_5_EVEN.get(), new Item.Properties()));
    public static final RegistrySupplier<Block> RAILWAY_SIGN_WALL_BJ_6_ODD = BLOCKS.register("railway_sign_wall_bj_6_odd",
            () -> new younin.use.block.BlockRailwaySignWallBj.Single(6, true));
    public static final RegistrySupplier<Item> RAILWAY_SIGN_WALL_BJ_6_ODD_ITEM = ITEMS.register("railway_sign_wall_bj_6_odd",
            () -> new BlockItem(RAILWAY_SIGN_WALL_BJ_6_ODD.get(), new Item.Properties()));
    public static final RegistrySupplier<Block> RAILWAY_SIGN_WALL_DOUBLE_BJ_6_ODD = BLOCKS.register("railway_sign_wall_double_bj_6_odd",
            () -> new younin.use.block.BlockRailwaySignWallBj.Double(6, true));
    public static final RegistrySupplier<Item> RAILWAY_SIGN_WALL_DOUBLE_BJ_6_ODD_ITEM = ITEMS.register("railway_sign_wall_double_bj_6_odd",
            () -> new BlockItem(RAILWAY_SIGN_WALL_DOUBLE_BJ_6_ODD.get(), new Item.Properties()));
    public static final RegistrySupplier<Block> RAILWAY_SIGN_WALL_BJ_6_EVEN = BLOCKS.register("railway_sign_wall_bj_6_even",
            () -> new younin.use.block.BlockRailwaySignWallBj.Single(6, false));
    public static final RegistrySupplier<Item> RAILWAY_SIGN_WALL_BJ_6_EVEN_ITEM = ITEMS.register("railway_sign_wall_bj_6_even",
            () -> new BlockItem(RAILWAY_SIGN_WALL_BJ_6_EVEN.get(), new Item.Properties()));
    public static final RegistrySupplier<Block> RAILWAY_SIGN_WALL_DOUBLE_BJ_6_EVEN = BLOCKS.register("railway_sign_wall_double_bj_6_even",
            () -> new younin.use.block.BlockRailwaySignWallBj.Double(6, false));
    public static final RegistrySupplier<Item> RAILWAY_SIGN_WALL_DOUBLE_BJ_6_EVEN_ITEM = ITEMS.register("railway_sign_wall_double_bj_6_even",
            () -> new BlockItem(RAILWAY_SIGN_WALL_DOUBLE_BJ_6_EVEN.get(), new Item.Properties()));
    public static final RegistrySupplier<Block> RAILWAY_SIGN_WALL_BJ_7_ODD = BLOCKS.register("railway_sign_wall_bj_7_odd",
            () -> new younin.use.block.BlockRailwaySignWallBj.Single(7, true));
    public static final RegistrySupplier<Item> RAILWAY_SIGN_WALL_BJ_7_ODD_ITEM = ITEMS.register("railway_sign_wall_bj_7_odd",
            () -> new BlockItem(RAILWAY_SIGN_WALL_BJ_7_ODD.get(), new Item.Properties()));
    public static final RegistrySupplier<Block> RAILWAY_SIGN_WALL_DOUBLE_BJ_7_ODD = BLOCKS.register("railway_sign_wall_double_bj_7_odd",
            () -> new younin.use.block.BlockRailwaySignWallBj.Double(7, true));
    public static final RegistrySupplier<Item> RAILWAY_SIGN_WALL_DOUBLE_BJ_7_ODD_ITEM = ITEMS.register("railway_sign_wall_double_bj_7_odd",
            () -> new BlockItem(RAILWAY_SIGN_WALL_DOUBLE_BJ_7_ODD.get(), new Item.Properties()));
    public static final RegistrySupplier<Block> RAILWAY_SIGN_WALL_BJ_7_EVEN = BLOCKS.register("railway_sign_wall_bj_7_even",
            () -> new younin.use.block.BlockRailwaySignWallBj.Single(7, false));
    public static final RegistrySupplier<Item> RAILWAY_SIGN_WALL_BJ_7_EVEN_ITEM = ITEMS.register("railway_sign_wall_bj_7_even",
            () -> new BlockItem(RAILWAY_SIGN_WALL_BJ_7_EVEN.get(), new Item.Properties()));
    public static final RegistrySupplier<Block> RAILWAY_SIGN_WALL_DOUBLE_BJ_7_EVEN = BLOCKS.register("railway_sign_wall_double_bj_7_even",
            () -> new younin.use.block.BlockRailwaySignWallBj.Double(7, false));
    public static final RegistrySupplier<Item> RAILWAY_SIGN_WALL_DOUBLE_BJ_7_EVEN_ITEM = ITEMS.register("railway_sign_wall_double_bj_7_even",
            () -> new BlockItem(RAILWAY_SIGN_WALL_DOUBLE_BJ_7_EVEN.get(), new Item.Properties()));
    public static final RegistrySupplier<Block> RAILWAY_SIGN_WALL_BJ_8_ODD = BLOCKS.register("railway_sign_wall_bj_8_odd",
            () -> new younin.use.block.BlockRailwaySignWallBj.Single(8, true));
    public static final RegistrySupplier<Item> RAILWAY_SIGN_WALL_BJ_8_ODD_ITEM = ITEMS.register("railway_sign_wall_bj_8_odd",
            () -> new BlockItem(RAILWAY_SIGN_WALL_BJ_8_ODD.get(), new Item.Properties()));
    public static final RegistrySupplier<Block> RAILWAY_SIGN_WALL_DOUBLE_BJ_8_ODD = BLOCKS.register("railway_sign_wall_double_bj_8_odd",
            () -> new younin.use.block.BlockRailwaySignWallBj.Double(8, true));
    public static final RegistrySupplier<Item> RAILWAY_SIGN_WALL_DOUBLE_BJ_8_ODD_ITEM = ITEMS.register("railway_sign_wall_double_bj_8_odd",
            () -> new BlockItem(RAILWAY_SIGN_WALL_DOUBLE_BJ_8_ODD.get(), new Item.Properties()));
    public static final RegistrySupplier<Block> RAILWAY_SIGN_WALL_BJ_8_EVEN = BLOCKS.register("railway_sign_wall_bj_8_even",
            () -> new younin.use.block.BlockRailwaySignWallBj.Single(8, false));
    public static final RegistrySupplier<Item> RAILWAY_SIGN_WALL_BJ_8_EVEN_ITEM = ITEMS.register("railway_sign_wall_bj_8_even",
            () -> new BlockItem(RAILWAY_SIGN_WALL_BJ_8_EVEN.get(), new Item.Properties()));
    public static final RegistrySupplier<Block> RAILWAY_SIGN_WALL_DOUBLE_BJ_8_EVEN = BLOCKS.register("railway_sign_wall_double_bj_8_even",
            () -> new younin.use.block.BlockRailwaySignWallBj.Double(8, false));
    public static final RegistrySupplier<Item> RAILWAY_SIGN_WALL_DOUBLE_BJ_8_EVEN_ITEM = ITEMS.register("railway_sign_wall_double_bj_8_even",
            () -> new BlockItem(RAILWAY_SIGN_WALL_DOUBLE_BJ_8_EVEN.get(), new Item.Properties()));
    public static final RegistrySupplier<Block> RAILWAY_SIGN_WALL_BJ_9_ODD = BLOCKS.register("railway_sign_wall_bj_9_odd",
            () -> new younin.use.block.BlockRailwaySignWallBj.Single(9, true));
    public static final RegistrySupplier<Item> RAILWAY_SIGN_WALL_BJ_9_ODD_ITEM = ITEMS.register("railway_sign_wall_bj_9_odd",
            () -> new BlockItem(RAILWAY_SIGN_WALL_BJ_9_ODD.get(), new Item.Properties()));
    public static final RegistrySupplier<Block> RAILWAY_SIGN_WALL_DOUBLE_BJ_9_ODD = BLOCKS.register("railway_sign_wall_double_bj_9_odd",
            () -> new younin.use.block.BlockRailwaySignWallBj.Double(9, true));
    public static final RegistrySupplier<Item> RAILWAY_SIGN_WALL_DOUBLE_BJ_9_ODD_ITEM = ITEMS.register("railway_sign_wall_double_bj_9_odd",
            () -> new BlockItem(RAILWAY_SIGN_WALL_DOUBLE_BJ_9_ODD.get(), new Item.Properties()));
    public static final RegistrySupplier<Block> RAILWAY_SIGN_WALL_BJ_9_EVEN = BLOCKS.register("railway_sign_wall_bj_9_even",
            () -> new younin.use.block.BlockRailwaySignWallBj.Single(9, false));
    public static final RegistrySupplier<Item> RAILWAY_SIGN_WALL_BJ_9_EVEN_ITEM = ITEMS.register("railway_sign_wall_bj_9_even",
            () -> new BlockItem(RAILWAY_SIGN_WALL_BJ_9_EVEN.get(), new Item.Properties()));
    public static final RegistrySupplier<Block> RAILWAY_SIGN_WALL_DOUBLE_BJ_9_EVEN = BLOCKS.register("railway_sign_wall_double_bj_9_even",
            () -> new younin.use.block.BlockRailwaySignWallBj.Double(9, false));
    public static final RegistrySupplier<Item> RAILWAY_SIGN_WALL_DOUBLE_BJ_9_EVEN_ITEM = ITEMS.register("railway_sign_wall_double_bj_9_even",
            () -> new BlockItem(RAILWAY_SIGN_WALL_DOUBLE_BJ_9_EVEN.get(), new Item.Properties()));
    public static final RegistrySupplier<Block> RAILWAY_SIGN_WALL_BJ_10_ODD = BLOCKS.register("railway_sign_wall_bj_10_odd",
            () -> new younin.use.block.BlockRailwaySignWallBj.Single(10, true));
    public static final RegistrySupplier<Item> RAILWAY_SIGN_WALL_BJ_10_ODD_ITEM = ITEMS.register("railway_sign_wall_bj_10_odd",
            () -> new BlockItem(RAILWAY_SIGN_WALL_BJ_10_ODD.get(), new Item.Properties()));
    public static final RegistrySupplier<Block> RAILWAY_SIGN_WALL_DOUBLE_BJ_10_ODD = BLOCKS.register("railway_sign_wall_double_bj_10_odd",
            () -> new younin.use.block.BlockRailwaySignWallBj.Double(10, true));
    public static final RegistrySupplier<Item> RAILWAY_SIGN_WALL_DOUBLE_BJ_10_ODD_ITEM = ITEMS.register("railway_sign_wall_double_bj_10_odd",
            () -> new BlockItem(RAILWAY_SIGN_WALL_DOUBLE_BJ_10_ODD.get(), new Item.Properties()));
    public static final RegistrySupplier<Block> RAILWAY_SIGN_WALL_BJ_10_EVEN = BLOCKS.register("railway_sign_wall_bj_10_even",
            () -> new younin.use.block.BlockRailwaySignWallBj.Single(10, false));
    public static final RegistrySupplier<Item> RAILWAY_SIGN_WALL_BJ_10_EVEN_ITEM = ITEMS.register("railway_sign_wall_bj_10_even",
            () -> new BlockItem(RAILWAY_SIGN_WALL_BJ_10_EVEN.get(), new Item.Properties()));
    public static final RegistrySupplier<Block> RAILWAY_SIGN_WALL_DOUBLE_BJ_10_EVEN = BLOCKS.register("railway_sign_wall_double_bj_10_even",
            () -> new younin.use.block.BlockRailwaySignWallBj.Double(10, false));
    public static final RegistrySupplier<Item> RAILWAY_SIGN_WALL_DOUBLE_BJ_10_EVEN_ITEM = ITEMS.register("railway_sign_wall_double_bj_10_even",
            () -> new BlockItem(RAILWAY_SIGN_WALL_DOUBLE_BJ_10_EVEN.get(), new Item.Properties()));
    public static final RegistrySupplier<Block> RAILWAY_SIGN_WALL_BJ_11_ODD = BLOCKS.register("railway_sign_wall_bj_11_odd",
            () -> new younin.use.block.BlockRailwaySignWallBj.Single(11, true));
    public static final RegistrySupplier<Item> RAILWAY_SIGN_WALL_BJ_11_ODD_ITEM = ITEMS.register("railway_sign_wall_bj_11_odd",
            () -> new BlockItem(RAILWAY_SIGN_WALL_BJ_11_ODD.get(), new Item.Properties()));
    public static final RegistrySupplier<Block> RAILWAY_SIGN_WALL_DOUBLE_BJ_11_ODD = BLOCKS.register("railway_sign_wall_double_bj_11_odd",
            () -> new younin.use.block.BlockRailwaySignWallBj.Double(11, true));
    public static final RegistrySupplier<Item> RAILWAY_SIGN_WALL_DOUBLE_BJ_11_ODD_ITEM = ITEMS.register("railway_sign_wall_double_bj_11_odd",
            () -> new BlockItem(RAILWAY_SIGN_WALL_DOUBLE_BJ_11_ODD.get(), new Item.Properties()));
    public static final RegistrySupplier<Block> RAILWAY_SIGN_WALL_BJ_11_EVEN = BLOCKS.register("railway_sign_wall_bj_11_even",
            () -> new younin.use.block.BlockRailwaySignWallBj.Single(11, false));
    public static final RegistrySupplier<Item> RAILWAY_SIGN_WALL_BJ_11_EVEN_ITEM = ITEMS.register("railway_sign_wall_bj_11_even",
            () -> new BlockItem(RAILWAY_SIGN_WALL_BJ_11_EVEN.get(), new Item.Properties()));
    public static final RegistrySupplier<Block> RAILWAY_SIGN_WALL_DOUBLE_BJ_11_EVEN = BLOCKS.register("railway_sign_wall_double_bj_11_even",
            () -> new younin.use.block.BlockRailwaySignWallBj.Double(11, false));
    public static final RegistrySupplier<Item> RAILWAY_SIGN_WALL_DOUBLE_BJ_11_EVEN_ITEM = ITEMS.register("railway_sign_wall_double_bj_11_even",
            () -> new BlockItem(RAILWAY_SIGN_WALL_DOUBLE_BJ_11_EVEN.get(), new Item.Properties()));
    public static final RegistrySupplier<Block> RAILWAY_SIGN_WALL_BJ_12_ODD = BLOCKS.register("railway_sign_wall_bj_12_odd",
            () -> new younin.use.block.BlockRailwaySignWallBj.Single(12, true));
    public static final RegistrySupplier<Item> RAILWAY_SIGN_WALL_BJ_12_ODD_ITEM = ITEMS.register("railway_sign_wall_bj_12_odd",
            () -> new BlockItem(RAILWAY_SIGN_WALL_BJ_12_ODD.get(), new Item.Properties()));
    public static final RegistrySupplier<Block> RAILWAY_SIGN_WALL_DOUBLE_BJ_12_ODD = BLOCKS.register("railway_sign_wall_double_bj_12_odd",
            () -> new younin.use.block.BlockRailwaySignWallBj.Double(12, true));
    public static final RegistrySupplier<Item> RAILWAY_SIGN_WALL_DOUBLE_BJ_12_ODD_ITEM = ITEMS.register("railway_sign_wall_double_bj_12_odd",
            () -> new BlockItem(RAILWAY_SIGN_WALL_DOUBLE_BJ_12_ODD.get(), new Item.Properties()));
    public static final RegistrySupplier<Block> RAILWAY_SIGN_WALL_BJ_12_EVEN = BLOCKS.register("railway_sign_wall_bj_12_even",
            () -> new younin.use.block.BlockRailwaySignWallBj.Single(12, false));
    public static final RegistrySupplier<Item> RAILWAY_SIGN_WALL_BJ_12_EVEN_ITEM = ITEMS.register("railway_sign_wall_bj_12_even",
            () -> new BlockItem(RAILWAY_SIGN_WALL_BJ_12_EVEN.get(), new Item.Properties()));
    public static final RegistrySupplier<Block> RAILWAY_SIGN_WALL_DOUBLE_BJ_12_EVEN = BLOCKS.register("railway_sign_wall_double_bj_12_even",
            () -> new younin.use.block.BlockRailwaySignWallBj.Double(12, false));
    public static final RegistrySupplier<Item> RAILWAY_SIGN_WALL_DOUBLE_BJ_12_EVEN_ITEM = ITEMS.register("railway_sign_wall_double_bj_12_even",
            () -> new BlockItem(RAILWAY_SIGN_WALL_DOUBLE_BJ_12_EVEN.get(), new Item.Properties()));
    public static final RegistrySupplier<Block> RAILWAY_SIGN_WALL_BJ_13_ODD = BLOCKS.register("railway_sign_wall_bj_13_odd",
            () -> new younin.use.block.BlockRailwaySignWallBj.Single(13, true));
    public static final RegistrySupplier<Item> RAILWAY_SIGN_WALL_BJ_13_ODD_ITEM = ITEMS.register("railway_sign_wall_bj_13_odd",
            () -> new BlockItem(RAILWAY_SIGN_WALL_BJ_13_ODD.get(), new Item.Properties()));
    public static final RegistrySupplier<Block> RAILWAY_SIGN_WALL_DOUBLE_BJ_13_ODD = BLOCKS.register("railway_sign_wall_double_bj_13_odd",
            () -> new younin.use.block.BlockRailwaySignWallBj.Double(13, true));
    public static final RegistrySupplier<Item> RAILWAY_SIGN_WALL_DOUBLE_BJ_13_ODD_ITEM = ITEMS.register("railway_sign_wall_double_bj_13_odd",
            () -> new BlockItem(RAILWAY_SIGN_WALL_DOUBLE_BJ_13_ODD.get(), new Item.Properties()));
    public static final RegistrySupplier<Block> RAILWAY_SIGN_WALL_BJ_13_EVEN = BLOCKS.register("railway_sign_wall_bj_13_even",
            () -> new younin.use.block.BlockRailwaySignWallBj.Single(13, false));
    public static final RegistrySupplier<Item> RAILWAY_SIGN_WALL_BJ_13_EVEN_ITEM = ITEMS.register("railway_sign_wall_bj_13_even",
            () -> new BlockItem(RAILWAY_SIGN_WALL_BJ_13_EVEN.get(), new Item.Properties()));
    public static final RegistrySupplier<Block> RAILWAY_SIGN_WALL_DOUBLE_BJ_13_EVEN = BLOCKS.register("railway_sign_wall_double_bj_13_even",
            () -> new younin.use.block.BlockRailwaySignWallBj.Double(13, false));
    public static final RegistrySupplier<Item> RAILWAY_SIGN_WALL_DOUBLE_BJ_13_EVEN_ITEM = ITEMS.register("railway_sign_wall_double_bj_13_even",
            () -> new BlockItem(RAILWAY_SIGN_WALL_DOUBLE_BJ_13_EVEN.get(), new Item.Properties()));
    public static final RegistrySupplier<Block> RAILWAY_SIGN_WALL_BJ_MIDDLE = BLOCKS.register("railway_sign_wall_bj_middle",
            younin.use.block.BlockRailwaySignWallBj.MiddleSingle::new);
    public static final RegistrySupplier<Block> RAILWAY_SIGN_WALL_DOUBLE_BJ_MIDDLE = BLOCKS.register("railway_sign_wall_double_bj_middle",
            younin.use.block.BlockRailwaySignWallBj.MiddleDouble::new);

    private UseItems() {
    }

    public static final RegistrySupplier<Block> PSD_DOOR_BEIJING = BLOCKS.register("psd_door_beijing",
            () -> new younin.use.block.BlockPSDDoorBeijing());
    /** 高站台门（北京、8 号线）：结构与 1 号线款一致，仅注册名/物品/物品栏图标不同。 */
    public static final RegistrySupplier<Block> PSD_DOOR_BEIJING_8 = BLOCKS.register("psd_door_beijing_8",
            () -> new younin.use.block.BlockPSDDoorBeijing8());
    public static final RegistrySupplier<Block> PSD_GLASS_BEIJING = BLOCKS.register("psd_glass_beijing",
            () -> new younin.use.block.BlockPSDGlassBeijing());
    public static final RegistrySupplier<Block> PSD_GLASS_END_BEIJING = BLOCKS.register("psd_glass_end_beijing",
            () -> new younin.use.block.BlockPSDGlassEndBeijing());
    public static final RegistrySupplier<Item> PSD_DOOR_BEIJING_ITEM = ITEMS.register("psd_door_beijing",
            () -> new younin.use.item.ItemPSDAPGBeijingBase(PSD_DOOR_BEIJING));
    public static final RegistrySupplier<Item> PSD_DOOR_BEIJING_8_ITEM = ITEMS.register("psd_door_beijing_8",
            () -> new younin.use.item.ItemPSDAPGBeijingBase(PSD_DOOR_BEIJING_8));
    public static final RegistrySupplier<Item> PSD_GLASS_BEIJING_ITEM = ITEMS.register("psd_glass_beijing",
            () -> new younin.use.item.ItemPSDAPGBeijingBase(PSD_GLASS_BEIJING));
    public static final RegistrySupplier<Item> PSD_GLASS_END_BEIJING_ITEM = ITEMS.register("psd_glass_end_beijing",
            () -> new younin.use.item.ItemPSDAPGBeijingBase(PSD_GLASS_END_BEIJING));

    // 吊板不是独立物品：放置门/玻璃/玻璃端时由 ItemPSDAPGBeijingBase 自动放到第 3 格（照抄 TJM）。
    // 方块仍需注册，因为自动放置时要用它的 defaultBlockState()。
    public static final RegistrySupplier<Block> PSD_TOP_BEIJING = BLOCKS.register("psd_top_beijing",
            () -> new younin.use.block.BlockPSDTopBeijing());
    /** 高站台门（北京、8 号线）专用吊板：固定样式2 站名牌，刷子无效、只能剪刀切。 */
    public static final RegistrySupplier<Block> PSD_TOP_STATION_NAME_BEIJING_8 = BLOCKS.register("psd_top_station_name_beijing_8",
            () -> new younin.use.block.BlockPSDTopStationNameBeijing8());

    public static void register() {
        BLOCKS.register();
        ITEMS.register();
        TABS.register();
        UseBlockEntityTypes.register();
        CreativeTabRegistry.append(BEIJING_TAB, LOGO_ITEM.get(), LOGO_BJ_FLAT_ITEM.get(), PIDS_BJ_ITEM.get(), PIDS_BJ_SINGLE_ITEM.get(), STATION_NAME_ENTRANCE_BJ_ITEM.get(), STATION_NAME_ENTRANCE_BJ_PINYIN_ITEM.get(), STATION_NAME_ENTRANCE_BJ_LINE4_ITEM.get(), STATION_NAME_ENTRANCE_BJ_LINE4_PINYIN_ITEM.get(), STATION_NAME_ENTRANCE_BJ_S1_ITEM.get(), STATION_NAME_ENTRANCE_BJ_S1_PINYIN_ITEM.get(), STATION_NAME_PROJECTOR_BJ_ITEM.get(), STATION_NAME_PROJECTOR_BJ_22_ITEM.get(), PIDS_BJ_POLE_ITEM.get(), TIMETABLE_BJ_ITEM.get(), TIMETABLE_BJ_22_ITEM.get(), AED_CABINET_ITEM.get(), SEAT_STEEL_BJ_ITEM.get(), STATION_NAME_BJ_22_ITEM.get(), ENTRANCE_SIGN_BJ_ITEM.get(), ROUTE_SIGN_BJ_WALL_ITEM.get(), ROUTE_SIGN_BJ_STANDING_ITEM.get(), PSD_DOOR_BEIJING_ITEM.get(), PSD_GLASS_BEIJING_ITEM.get(), PSD_GLASS_END_BEIJING_ITEM.get(), PSD_DOOR_BEIJING_8_ITEM.get());

        CreativeTabRegistry.append(SIGN_TAB, RAILWAY_SIGN_WALL_BJ_2_EVEN_ITEM.get(), RAILWAY_SIGN_WALL_BJ_3_ODD_ITEM.get(), RAILWAY_SIGN_WALL_BJ_3_EVEN_ITEM.get(), RAILWAY_SIGN_WALL_BJ_4_ODD_ITEM.get(), RAILWAY_SIGN_WALL_BJ_4_EVEN_ITEM.get(), RAILWAY_SIGN_WALL_BJ_5_ODD_ITEM.get(), RAILWAY_SIGN_WALL_BJ_5_EVEN_ITEM.get(), RAILWAY_SIGN_WALL_BJ_6_ODD_ITEM.get(), RAILWAY_SIGN_WALL_BJ_6_EVEN_ITEM.get(), RAILWAY_SIGN_WALL_BJ_7_ODD_ITEM.get(), RAILWAY_SIGN_WALL_BJ_7_EVEN_ITEM.get(), RAILWAY_SIGN_WALL_BJ_8_ODD_ITEM.get(), RAILWAY_SIGN_WALL_BJ_8_EVEN_ITEM.get(), RAILWAY_SIGN_WALL_BJ_9_ODD_ITEM.get(), RAILWAY_SIGN_WALL_BJ_9_EVEN_ITEM.get(), RAILWAY_SIGN_WALL_BJ_10_ODD_ITEM.get(), RAILWAY_SIGN_WALL_BJ_10_EVEN_ITEM.get(), RAILWAY_SIGN_WALL_BJ_11_ODD_ITEM.get(), RAILWAY_SIGN_WALL_BJ_11_EVEN_ITEM.get(), RAILWAY_SIGN_WALL_BJ_12_ODD_ITEM.get(), RAILWAY_SIGN_WALL_BJ_12_EVEN_ITEM.get(), RAILWAY_SIGN_WALL_BJ_13_ODD_ITEM.get(), RAILWAY_SIGN_WALL_BJ_13_EVEN_ITEM.get());
        CreativeTabRegistry.append(SIGN_TAB, RAILWAY_SIGN_WALL_DOUBLE_BJ_2_EVEN_ITEM.get(), RAILWAY_SIGN_WALL_DOUBLE_BJ_3_ODD_ITEM.get(), RAILWAY_SIGN_WALL_DOUBLE_BJ_3_EVEN_ITEM.get(), RAILWAY_SIGN_WALL_DOUBLE_BJ_4_ODD_ITEM.get(), RAILWAY_SIGN_WALL_DOUBLE_BJ_4_EVEN_ITEM.get(), RAILWAY_SIGN_WALL_DOUBLE_BJ_5_ODD_ITEM.get(), RAILWAY_SIGN_WALL_DOUBLE_BJ_5_EVEN_ITEM.get(), RAILWAY_SIGN_WALL_DOUBLE_BJ_6_ODD_ITEM.get(), RAILWAY_SIGN_WALL_DOUBLE_BJ_6_EVEN_ITEM.get(), RAILWAY_SIGN_WALL_DOUBLE_BJ_7_ODD_ITEM.get(), RAILWAY_SIGN_WALL_DOUBLE_BJ_7_EVEN_ITEM.get(), RAILWAY_SIGN_WALL_DOUBLE_BJ_8_ODD_ITEM.get(), RAILWAY_SIGN_WALL_DOUBLE_BJ_8_EVEN_ITEM.get(), RAILWAY_SIGN_WALL_DOUBLE_BJ_9_ODD_ITEM.get(), RAILWAY_SIGN_WALL_DOUBLE_BJ_9_EVEN_ITEM.get(), RAILWAY_SIGN_WALL_DOUBLE_BJ_10_ODD_ITEM.get(), RAILWAY_SIGN_WALL_DOUBLE_BJ_10_EVEN_ITEM.get(), RAILWAY_SIGN_WALL_DOUBLE_BJ_11_ODD_ITEM.get(), RAILWAY_SIGN_WALL_DOUBLE_BJ_11_EVEN_ITEM.get(), RAILWAY_SIGN_WALL_DOUBLE_BJ_12_ODD_ITEM.get(), RAILWAY_SIGN_WALL_DOUBLE_BJ_12_EVEN_ITEM.get(), RAILWAY_SIGN_WALL_DOUBLE_BJ_13_ODD_ITEM.get(), RAILWAY_SIGN_WALL_DOUBLE_BJ_13_EVEN_ITEM.get());

        // CreativeTabRegistry.append(BEIJING_TAB, PSD_DOOR_WIDE_ITEM.get(), APG_DOOR_WIDE_ITEM.get());
    }
}
