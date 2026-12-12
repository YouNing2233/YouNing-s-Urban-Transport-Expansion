package younin.use.render;

import mtr.block.BlockPSDAPGDoorBase;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;

/**
 * Custom renderer for the Beijing Jinjing-line APG door (half-height).
 * <p>
 * Same door panels as the default APG door, but with the Jinjing light strip
 * texture.
 *
 * @author ZiYueCommentary
 * @see younin.use.block.BlockAPGDoorBeijingJinjing
 * @since 1.1.6 - Ported from 4.0
 */
public class RenderAPGDoorBeijingJinjing<T extends BlockPSDAPGDoorBase.TileEntityPSDAPGDoorBase> extends RenderBeijingAPGDoor<T>
{
    public RenderAPGDoorBeijingJinjing(BlockEntityRenderDispatcher dispatcher) {
        super(dispatcher, "apg_door_beijing", "apg_door_beijing_jinjing", false);
    }
}
