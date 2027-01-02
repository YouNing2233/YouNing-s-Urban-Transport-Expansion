package younin.use.client;

import dev.architectury.registry.client.rendering.BlockEntityRendererRegistry;
import dev.architectury.registry.client.rendering.RenderTypeRegistry;
import net.minecraft.client.renderer.RenderType;
import younin.use.UseBlockEntityTypes;
import younin.use.UseItems;
import younin.use.render.RenderPidsBj;

/**
 * 客户端注册：方块实体渲染器与渲染层。Fabric / Forge 都由 Use.initClient() 调进来。
 *
 * <p>三扇门 / 三格吊板按要求暂停注册，恢复时放开下面注释即可（与服务端注册同步）。</p>
 */
public final class UseClient {

    private UseClient() {
    }

    public static void register() {
        BlockEntityRendererRegistry.register(UseBlockEntityTypes.STATION_NAME_BJ.get(),
                younin.use.render.RenderStationNameBj::new);
        BlockEntityRendererRegistry.register(UseBlockEntityTypes.STATION_NAME_PROJECTOR_BJ.get(),
                younin.use.render.RenderStationNameProjectorBj::new);
        // 22 号线版站名投影仪：同一渲染器，true = 演示春风楷
        BlockEntityRendererRegistry.register(UseBlockEntityTypes.STATION_NAME_PROJECTOR_BJ_22.get(),
                context -> new younin.use.render.RenderStationNameProjectorBj<>(context, true));

        RenderTypeRegistry.register(RenderType.cutout(), UseItems.LOGO.get());
        // 贴片式北京地铁标志：透明底靠 cutout 生效
        RenderTypeRegistry.register(RenderType.cutout(), UseItems.LOGO_BJ_FLAT.get());
        BlockEntityRendererRegistry.register(UseBlockEntityTypes.PIDS_BJ.get(), RenderPidsBj::new);
        BlockEntityRendererRegistry.register(UseBlockEntityTypes.PIDS_BJ_SINGLE.get(), RenderPidsBj.Single::new);
        RenderTypeRegistry.register(RenderType.cutout(), UseItems.PIDS_BJ.get(), UseItems.PIDS_BJ_SINGLE.get());

        // ── 列车时刻表（北京）：BE 渲染器绘制贴墙面 ──
        BlockEntityRendererRegistry.register(UseBlockEntityTypes.TIMETABLE_BJ.get(),
                younin.use.render.RenderTimetableBj::new);

        // ── AED 自动体外除颤器（北京）：玻璃半透明，整块走 translucent ──
        RenderTypeRegistry.register(RenderType.translucent(), UseItems.AED_CABINET.get());

        // ── 出入口站牌（北京）：单格正方贴墙牌，牌面（站名+线路色带+出口字母）由渲染器绘制 ──
        BlockEntityRendererRegistry.register(UseBlockEntityTypes.ENTRANCE_SIGN_BJ.get(),
                younin.use.render.RenderEntranceSignBj::new);

        // ── 站名牌（北京、22号线）：左右双格薄板，LEFT 半格渲染 1.5 格宽圆角动态贴图 ──
        BlockEntityRendererRegistry.register(UseBlockEntityTypes.STATION_NAME_BJ_22.get(),
                younin.use.render.RenderStationNameBj22::new);

        // ── 北京路线牌（墙上 / 立柱，无灯）：自绘渲染器 ──
        BlockEntityRendererRegistry.register(UseBlockEntityTypes.ROUTE_SIGN_BJ_WALL.get(),
                dispatcher -> new younin.use.render.RenderRouteSignBj(dispatcher));
        BlockEntityRendererRegistry.register(UseBlockEntityTypes.ROUTE_SIGN_BJ_STANDING.get(),
                dispatcher -> new younin.use.render.RenderRouteSignBj(dispatcher));
        // 北京竖版路线牌（照片样式，独立于旧 S1 版式）
        BlockEntityRendererRegistry.register(UseBlockEntityTypes.ROUTE_SIGN_BJ_VERTICAL_WALL.get(),
                dispatcher -> new younin.use.render.RenderRouteSignVerticalBj(dispatcher));
        BlockEntityRendererRegistry.register(UseBlockEntityTypes.ROUTE_SIGN_BJ_VERTICAL_STANDING.get(),
                dispatcher -> new younin.use.render.RenderRouteSignVerticalBj(dispatcher));

        // ── 指示牌（北京、靠墙）/（北京、靠墙、双层）：MTR 原生牌面绘制 ──
        BlockEntityRendererRegistry.register(UseBlockEntityTypes.RAILWAY_SIGN_WALL_BJ.get(),
                younin.use.render.RenderRailwaySignWallBj.Single::new);
        BlockEntityRendererRegistry.register(UseBlockEntityTypes.RAILWAY_SIGN_WALL_DOUBLE_BJ.get(),
                younin.use.render.RenderRailwaySignWallBj.Double::new);

        // ── 北京高站台门三件套 + 吊板 ─────────────────────────────
        // 门的 blockstate 是 air，完全靠渲染器绘制：缺寄存器就"有碰撞箱但看不见"
        BlockEntityRendererRegistry.register(UseBlockEntityTypes.PSD_DOOR_BEIJING.get(),
                younin.use.render.RenderBeijingPSDDoor::new);
        // 高站台门（北京、12 号线）：与普通北京款同渲染器，仅方块/物品不同
        BlockEntityRendererRegistry.register(UseBlockEntityTypes.PSD_DOOR_BEIJING_8.get(),
                younin.use.render.RenderBeijingPSDDoor::new);
        // 玻璃 / 玻璃端是普通模型方块，必须用 cutout，否则透明区域被画成白色
        RenderTypeRegistry.register(RenderType.cutout(),
                UseItems.PSD_GLASS_BEIJING.get(), UseItems.PSD_GLASS_END_BEIJING.get(), UseItems.PSD_GLASS_BEIJING_12.get(), UseItems.PSD_GLASS_END_BEIJING_12.get());
        // 吊板：MTR 原生写的是 mtr:block/psd_top_* 模型，需要 cutout。
        RenderTypeRegistry.register(RenderType.cutout(), UseItems.PSD_TOP_BEIJING.get(), UseItems.PSD_TOP_STATION_NAME_BEIJING_8.get());
        // 吊板渲染器：北京吊板与 12 号线专用吊板共用同一个 BE 类型，注册一次即可
        BlockEntityRendererRegistry.register(UseBlockEntityTypes.PSD_TOP_BEIJING.get(),
                younin.use.render.RenderPSDTopBeijing::new);
        // ── 三扇宽屏蔽门 / 三格吊板（暂停注册）───────────────────
        // BlockEntityRendererRegistry.register(UseBlockEntityTypes.PSD_DOOR_WIDE.get(), RenderWidePsdDoor::new);
        // BlockEntityRendererRegistry.register(UseBlockEntityTypes.APG_DOOR_WIDE.get(), RenderWideApgDoor::new);
        // BlockEntityRendererRegistry.register(UseBlockEntityTypes.PSD_TOP_WIDE.get(), RenderPSDTopWide::new);
        // RenderTypeRegistry.register(RenderType.cutout(), UseItems.PSD_DOOR_WIDE.get(), UseItems.APG_DOOR_WIDE.get());
    }
}
