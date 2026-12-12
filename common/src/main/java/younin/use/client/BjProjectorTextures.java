package younin.use.client;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import younin.use.Use;

import java.util.HashMap;
import java.util.Map;

/** 站名投影仪的黑字贴图缓存（每个站名一张）。 */
public final class BjProjectorTextures {

    private static final Map<String, ResourceLocation> CACHE = new HashMap<>();
    private static int counter = 0;

    private BjProjectorTextures() {
    }

    public static ResourceLocation of(String stationName) {
        final ResourceLocation cached = CACHE.get(stationName);
        if (cached != null) {
            return cached;
        }
        final NativeImage nativeImage = BjProjectorPainter.toNative(BjProjectorPainter.paint(stationName));
        final DynamicTexture texture = new DynamicTexture(nativeImage);
        // 开启线性过滤，放大投影时不再出现块状马赛克（投影是放大显示，用不到 mipmap）
        texture.setFilter(true, false);
        final ResourceLocation id = new ResourceLocation(Use.MOD_ID, "dynamic/projector_" + (counter++));
        Minecraft.getInstance().getTextureManager().register(id, texture);
        CACHE.put(stationName, id);
        return id;
    }

    public static void clear() {
        CACHE.clear();
    }
}
