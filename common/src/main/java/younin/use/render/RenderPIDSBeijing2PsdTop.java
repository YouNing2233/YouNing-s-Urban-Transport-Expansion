package younin.use.render;

import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import younin.use.block.BlockPIDSBeijing2PsdTop;

/**
 * Line 2 flavour of the header mounted screen. The layout is shared with
 * {@link RenderPIDSBeijingPsdTop}; the line colour and name come from the route data.
 *
 * @author __Lingxii__ (Architectury multi-platform port)
 */
public class RenderPIDSBeijing2PsdTop<T extends BlockPIDSBeijing2PsdTop.TileEntityBlockPIDSBeijing2PsdTop> extends RenderPIDSBeijingPsdTop<T>
{
    public RenderPIDSBeijing2PsdTop(BlockEntityRenderDispatcher dispatcher) {
        super(dispatcher);
    }
}
