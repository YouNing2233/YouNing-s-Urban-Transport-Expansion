package younin.use.render;

import mtr.block.BlockPSDAPGDoorBase;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;

/**
 * Custom renderer for the Beijing PSD door.
 * <p>
 * Reuses {@link RenderBeijingPSDDoor}, which was ported from MTR 4.0
 * {@code RenderPSDDoorBeijing} and already renders the use PSD door textures.
 *
 * @author ZiYueCommentary
 * @see younin.use.block.BlockPSDDoorBeijing
 * @since 1.1.6 - Ported from 4.0
 */
public class RenderPSDDoorBeijing<T extends BlockPSDAPGDoorBase.TileEntityPSDAPGDoorBase> extends RenderBeijingPSDDoor<T>
{
    public RenderPSDDoorBeijing(BlockEntityRenderDispatcher dispatcher) {
        super(dispatcher);
    }
}
