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

        RenderTypeRegistry.register(RenderType.cutout(), UseItems.LOGO.get());
        // 贴片式北京地铁标志：透明底靠 cutout 生效
        RenderTypeRegistry.register(RenderType.cutout(), UseItems.LOGO_BJ_FLAT.get());
                BlockEntityRendererRegistry.register(UseBlockEntityTypes.DISPLAY_WALL.get(),
                younin.use.render.RenderDisplayWall::new);
        BlockEntityRendererRegistry.register(UseBlockEntityTypes.PIDS_BJ.get(), RenderPidsBj::new);
        BlockEntityRendererRegistry.register(UseBlockEntityTypes.PIDS_BJ_SINGLE.get(), RenderPidsBj.Single::new);
        RenderTypeRegistry.register(RenderType.cutout(), UseItems.PIDS_BJ.get(), UseItems.PIDS_BJ_SINGLE.get());
        // ── 三扇宽屏蔽门 / 三格吊板（暂停注册）───────────────────
        // BlockEntityRendererRegistry.register(UseBlockEntityTypes.PSD_DOOR_WIDE.get(), RenderWidePsdDoor::new);
        // BlockEntityRendererRegistry.register(UseBlockEntityTypes.APG_DOOR_WIDE.get(), RenderWideApgDoor::new);
        // BlockEntityRendererRegistry.register(UseBlockEntityTypes.PSD_TOP_WIDE.get(), RenderPSDTopWide::new);
        // RenderTypeRegistry.register(RenderType.cutout(), UseItems.PSD_DOOR_WIDE.get(), UseItems.APG_DOOR_WIDE.get());
    }
}
