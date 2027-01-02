package younin.use;

import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import younin.use.block.BlockPidsBj;
import younin.use.block.BlockStationNameBj;
import younin.use.block.BlockPidsBjSingle;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * 方块实体类型注册。
 *
 * <p>三扇门 / 三格吊板已按要求暂停注册（代码保留在 {@code block/}、{@code render/} 下，
 * 恢复时把下面被注释的字段与 {@code UseItems}、{@code UseClient} 里对应行一起放开即可）。</p>
 */
public final class UseBlockEntityTypes {


    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES =
            DeferredRegister.create(Use.MOD_ID, Registries.BLOCK_ENTITY_TYPE);

    public static final RegistrySupplier<BlockEntityType<younin.use.block.BlockPSDDoorBeijing.TileEntityPSDDoorBeijing>> PSD_DOOR_BEIJING =
            BLOCK_ENTITY_TYPES.register("psd_door_beijing", () -> BlockEntityType.Builder
                    .of(younin.use.block.BlockPSDDoorBeijing.TileEntityPSDDoorBeijing::new, younin.use.UseItems.PSD_DOOR_BEIJING.get())
                    .build(null));

    /** 高站台门（北京、8 号线）的方块实体。 */
    public static final RegistrySupplier<BlockEntityType<younin.use.block.BlockPSDDoorBeijing8.TileEntityPSDDoorBeijing8>> PSD_DOOR_BEIJING_8 =
            BLOCK_ENTITY_TYPES.register("psd_door_beijing_8", () -> BlockEntityType.Builder
                    .of(younin.use.block.BlockPSDDoorBeijing8.TileEntityPSDDoorBeijing8::new, younin.use.UseItems.PSD_DOOR_BEIJING_8.get())
                    .build(null));

    /**
     * 北京吊板：照抄 TJM，自定义 BE 继承 {@code BlockPSDTop.TileEntityRouteBase}，
     * 绑定 USE 自己的 psd_top_beijing 方块（不能复用 MTR 的 type，否则 BE 会被判无效丢弃）。
     */
    public static final RegistrySupplier<BlockEntityType<younin.use.block.BlockPSDTopBeijing.TileEntityPSDTopBeijing>> PSD_TOP_BEIJING =
            BLOCK_ENTITY_TYPES.register("psd_top_beijing", () -> BlockEntityType.Builder
                    .of(younin.use.block.BlockPSDTopBeijing.TileEntityPSDTopBeijing::new,
                            younin.use.UseItems.PSD_TOP_BEIJING.get(),
                            younin.use.UseItems.PSD_TOP_STATION_NAME_BEIJING_8.get())
                    .build(null));

    // ── 三扇宽屏蔽门 / 三格吊板（暂停注册）───────────────────
    // public static final RegistrySupplier<BlockEntityType<BlockPSDDoorWide.TileEntityPSDDoorWide>> PSD_DOOR_WIDE =
    //         BLOCK_ENTITY_TYPES.register("psd_door_wide", () -> BlockEntityType.Builder
    //                 .of(BlockPSDDoorWide.TileEntityPSDDoorWide::new, UseItems.PSD_DOOR_WIDE.get())
    //                 .build(null));
    //
    // public static final RegistrySupplier<BlockEntityType<BlockAPGDoorWide.TileEntityAPGDoorWide>> APG_DOOR_WIDE =
    //         BLOCK_ENTITY_TYPES.register("apg_door_wide", () -> BlockEntityType.Builder
    //                 .of(BlockAPGDoorWide.TileEntityAPGDoorWide::new, UseItems.APG_DOOR_WIDE.get())
    //                 .build(null));
    //
    // public static final RegistrySupplier<BlockEntityType<BlockPSDTopWide.TileEntityPSDTopWide>> PSD_TOP_WIDE =
    //         BLOCK_ENTITY_TYPES.register("psd_top_wide", () -> BlockEntityType.Builder
    //                 .of(BlockPSDTopWide.TileEntityPSDTopWide::new, UseItems.PSD_TOP_WIDE.get())
    //                 .build(null));

    public static final RegistrySupplier<BlockEntityType<younin.use.block.BlockStationNameProjectorBj.Tile>> STATION_NAME_PROJECTOR_BJ =
            BLOCK_ENTITY_TYPES.register("station_name_projector_bj", () -> BlockEntityType.Builder
                    .of(younin.use.block.BlockStationNameProjectorBj.Tile::new, UseItems.STATION_NAME_PROJECTOR_BJ.get())
                    .build(null));

    /** 站名投影仪（北京、22号线）：与原版同款方块，演示春风楷渲染。 */
    public static final RegistrySupplier<BlockEntityType<younin.use.block.BlockStationNameProjectorBj22.Tile>> STATION_NAME_PROJECTOR_BJ_22 =
            BLOCK_ENTITY_TYPES.register("station_name_projector_bj_22", () -> BlockEntityType.Builder
                    .of(younin.use.block.BlockStationNameProjectorBj22.Tile::new, UseItems.STATION_NAME_PROJECTOR_BJ_22.get())
                    .build(null));

    public static final RegistrySupplier<BlockEntityType<BlockPidsBj.TileEntityBlockPidsBj>> PIDS_BJ =
            BLOCK_ENTITY_TYPES.register("pids_bj", () -> BlockEntityType.Builder
                    .of(BlockPidsBj.TileEntityBlockPidsBj::new, UseItems.PIDS_BJ.get())
                    .build(null));

    public static final RegistrySupplier<BlockEntityType<BlockPidsBjSingle.TileEntityBlockPidsBjSingle>> PIDS_BJ_SINGLE =
            BLOCK_ENTITY_TYPES.register("pids_bj_single", () -> BlockEntityType.Builder
                    .of(BlockPidsBjSingle.TileEntityBlockPidsBjSingle::new, UseItems.PIDS_BJ_SINGLE.get())
                    .build(null));

    /** 列车时刻表（北京）的方块实体：北京款与 22 号线款共用同一类型。 */
    public static final RegistrySupplier<BlockEntityType<younin.use.block.BlockTimetableBj.Tile>> TIMETABLE_BJ =
            BLOCK_ENTITY_TYPES.register("timetable_bj", () -> BlockEntityType.Builder
                    .of(younin.use.block.BlockTimetableBj.Tile::new, UseItems.TIMETABLE_BJ.get(), UseItems.TIMETABLE_BJ_22.get())
                    .build(null));

    /** 出入口站牌（北京）：单格贴墙方牌，存出口编号（字母/数字）。 */
    public static final RegistrySupplier<BlockEntityType<younin.use.block.BlockEntranceSignBj.Tile>> ENTRANCE_SIGN_BJ =
            BLOCK_ENTITY_TYPES.register("entrance_sign_bj", () -> BlockEntityType.Builder
                    .of(younin.use.block.BlockEntranceSignBj.Tile::new, UseItems.ENTRANCE_SIGN_BJ.get())
                    .build(null));

    /** 站名牌（北京、22号线）：BE 继承 MTR 路线牌基类（复用 platformId 存取），绑定 USE 自己的方块。 */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static final RegistrySupplier<BlockEntityType<mtr.block.BlockRouteSignBase.TileEntityRouteSignBase>> STATION_NAME_BJ_22 =
            BLOCK_ENTITY_TYPES.register("station_name_bj_22", () -> (BlockEntityType) BlockEntityType.Builder
                    .of(younin.use.block.BlockStationNameBj22.Tile::new, UseItems.STATION_NAME_BJ_22.get())
                    .build(null));

    /** 北京路线牌（墙上 / 立柱，无灯）：BE 继承 MTR 原版，绑定 USE 自己的方块。 */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static final RegistrySupplier<BlockEntityType<mtr.block.BlockRouteSignBase.TileEntityRouteSignBase>> ROUTE_SIGN_BJ_WALL =
            BLOCK_ENTITY_TYPES.register("route_sign_bj_wall", () -> (BlockEntityType) BlockEntityType.Builder
                    .of(younin.use.block.BlockRouteSignBj.TileWall::new, UseItems.ROUTE_SIGN_BJ_WALL.get())
                    .build(null));
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static final RegistrySupplier<BlockEntityType<mtr.block.BlockRouteSignBase.TileEntityRouteSignBase>> ROUTE_SIGN_BJ_STANDING =
            BLOCK_ENTITY_TYPES.register("route_sign_bj_standing", () -> (BlockEntityType) BlockEntityType.Builder
                    .of(younin.use.block.BlockRouteSignBj.TileStanding::new, UseItems.ROUTE_SIGN_BJ_STANDING.get())
                    .build(null));

    /** 指示牌（北京、靠墙）：单层与双层各一个 BE 类型，绑定全部长度变体方块。 */
    public static final RegistrySupplier<BlockEntityType<younin.use.block.BlockRailwaySignWallBj.TileSingle>> RAILWAY_SIGN_WALL_BJ =
            BLOCK_ENTITY_TYPES.register("railway_sign_wall_bj", () -> BlockEntityType.Builder
                    .of(younin.use.block.BlockRailwaySignWallBj.TileSingle::new,
                            UseItems.RAILWAY_SIGN_WALL_BJ_2_EVEN.get(), UseItems.RAILWAY_SIGN_WALL_BJ_3_ODD.get(), UseItems.RAILWAY_SIGN_WALL_BJ_3_EVEN.get(), UseItems.RAILWAY_SIGN_WALL_BJ_4_ODD.get(), UseItems.RAILWAY_SIGN_WALL_BJ_4_EVEN.get(), UseItems.RAILWAY_SIGN_WALL_BJ_5_ODD.get(), UseItems.RAILWAY_SIGN_WALL_BJ_5_EVEN.get(), UseItems.RAILWAY_SIGN_WALL_BJ_6_ODD.get(), UseItems.RAILWAY_SIGN_WALL_BJ_6_EVEN.get(), UseItems.RAILWAY_SIGN_WALL_BJ_7_ODD.get(), UseItems.RAILWAY_SIGN_WALL_BJ_7_EVEN.get(), UseItems.RAILWAY_SIGN_WALL_BJ_8_ODD.get(), UseItems.RAILWAY_SIGN_WALL_BJ_8_EVEN.get(), UseItems.RAILWAY_SIGN_WALL_BJ_9_ODD.get(), UseItems.RAILWAY_SIGN_WALL_BJ_9_EVEN.get(), UseItems.RAILWAY_SIGN_WALL_BJ_10_ODD.get(), UseItems.RAILWAY_SIGN_WALL_BJ_10_EVEN.get(), UseItems.RAILWAY_SIGN_WALL_BJ_11_ODD.get(), UseItems.RAILWAY_SIGN_WALL_BJ_11_EVEN.get(), UseItems.RAILWAY_SIGN_WALL_BJ_12_ODD.get(), UseItems.RAILWAY_SIGN_WALL_BJ_12_EVEN.get(), UseItems.RAILWAY_SIGN_WALL_BJ_13_ODD.get(), UseItems.RAILWAY_SIGN_WALL_BJ_13_EVEN.get())
                    .build(null));
    public static final RegistrySupplier<BlockEntityType<younin.use.block.BlockRailwaySignWallBj.TileDouble>> RAILWAY_SIGN_WALL_DOUBLE_BJ =
            BLOCK_ENTITY_TYPES.register("railway_sign_wall_double_bj", () -> BlockEntityType.Builder
                    .of(younin.use.block.BlockRailwaySignWallBj.TileDouble::new,
                            UseItems.RAILWAY_SIGN_WALL_DOUBLE_BJ_2_EVEN.get(), UseItems.RAILWAY_SIGN_WALL_DOUBLE_BJ_3_ODD.get(), UseItems.RAILWAY_SIGN_WALL_DOUBLE_BJ_3_EVEN.get(), UseItems.RAILWAY_SIGN_WALL_DOUBLE_BJ_4_ODD.get(), UseItems.RAILWAY_SIGN_WALL_DOUBLE_BJ_4_EVEN.get(), UseItems.RAILWAY_SIGN_WALL_DOUBLE_BJ_5_ODD.get(), UseItems.RAILWAY_SIGN_WALL_DOUBLE_BJ_5_EVEN.get(), UseItems.RAILWAY_SIGN_WALL_DOUBLE_BJ_6_ODD.get(), UseItems.RAILWAY_SIGN_WALL_DOUBLE_BJ_6_EVEN.get(), UseItems.RAILWAY_SIGN_WALL_DOUBLE_BJ_7_ODD.get(), UseItems.RAILWAY_SIGN_WALL_DOUBLE_BJ_7_EVEN.get(), UseItems.RAILWAY_SIGN_WALL_DOUBLE_BJ_8_ODD.get(), UseItems.RAILWAY_SIGN_WALL_DOUBLE_BJ_8_EVEN.get(), UseItems.RAILWAY_SIGN_WALL_DOUBLE_BJ_9_ODD.get(), UseItems.RAILWAY_SIGN_WALL_DOUBLE_BJ_9_EVEN.get(), UseItems.RAILWAY_SIGN_WALL_DOUBLE_BJ_10_ODD.get(), UseItems.RAILWAY_SIGN_WALL_DOUBLE_BJ_10_EVEN.get(), UseItems.RAILWAY_SIGN_WALL_DOUBLE_BJ_11_ODD.get(), UseItems.RAILWAY_SIGN_WALL_DOUBLE_BJ_11_EVEN.get(), UseItems.RAILWAY_SIGN_WALL_DOUBLE_BJ_12_ODD.get(), UseItems.RAILWAY_SIGN_WALL_DOUBLE_BJ_12_EVEN.get(), UseItems.RAILWAY_SIGN_WALL_DOUBLE_BJ_13_ODD.get(), UseItems.RAILWAY_SIGN_WALL_DOUBLE_BJ_13_EVEN.get())
                    .build(null));

    private UseBlockEntityTypes() {
    }

    public static final RegistrySupplier<BlockEntityType<BlockStationNameBj.Tile>> STATION_NAME_BJ =
            BLOCK_ENTITY_TYPES.register("station_name_bj", () -> BlockEntityType.Builder.of(
                    BlockStationNameBj.Tile::new,
                    UseItems.STATION_NAME_ENTRANCE_BJ.get(), UseItems.STATION_NAME_ENTRANCE_BJ_PINYIN.get(), UseItems.STATION_NAME_ENTRANCE_BJ_LINE4.get(), UseItems.STATION_NAME_ENTRANCE_BJ_LINE4_PINYIN.get(), UseItems.STATION_NAME_ENTRANCE_BJ_S1.get(), UseItems.STATION_NAME_ENTRANCE_BJ_S1_PINYIN.get()).build(null));

    public static void register() {
        BLOCK_ENTITY_TYPES.register();
    }
}
