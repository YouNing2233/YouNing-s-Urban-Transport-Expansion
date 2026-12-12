package younin.use.render;

import mtr.block.BlockPSDAPGDoorBase;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;

/**
 * Custom renderer for the Beijing APG door (half-height, default / TRT style).
 * <p>
 * Reuses {@link RenderBeijingAPGDoor} with the default APG door textures and
 * the texture-based light strip. Also used for the BMT door and the single
 * doors.
 *
 * @author ZiYueCommentary
 * @see younin.use.block.BlockAPGDoorBeijing
 * @since 1.1.6 - Ported from 4.0
 */
public class RenderAPGDoorBeijing<T extends BlockPSDAPGDoorBase.TileEntityPSDAPGDoorBase> extends RenderBeijingAPGDoor<T>
{
    public RenderAPGDoorBeijing(BlockEntityRenderDispatcher dispatcher) {
        super(dispatcher, "apg_door_beijing", "apg_door_beijing", false);
    }
}
