package younin.use.client;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import younin.use.Use;

import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

/** 站名投影仪的黑字贴图缓存（每个站名一张；原版与 22 号线版各一套缓存）。 */
public final class BjProjectorTextures {

    private static final Map<String, ResourceLocation> CACHE = new HashMap<>();
    private static final Map<String, ResourceLocation> CACHE_22 = new HashMap<>();
    private static int counter = 0;

    private BjProjectorTextures() {
    }

    public static ResourceLocation of(String stationName) {
        return get(CACHE, stationName, false);
    }

    /** 22 号线版：演示春风楷加粗。 */
    public static ResourceLocation of22(String stationName) {
        return get(CACHE_22, stationName, true);
    }

    private static ResourceLocation get(Map<String, ResourceLocation> cache, String stationName, boolean line22) {
        final ResourceLocation cached = cache.get(stationName);
        if (cached != null) {
            return cached;
        }
        final BufferedImage painted = line22 ? BjProjectorPainter.paint22(stationName) : BjProjectorPainter.paint(stationName);
        final NativeImage nativeImage = BjProjectorPainter.toNative(painted);
        final DynamicTexture texture = new DynamicTexture(nativeImage);
        // 开启线性过滤，放大投影时不再出现块状马赛克（投影是放大显示，用不到 mipmap）
        texture.setFilter(true, false);
        final ResourceLocation id = new ResourceLocation(Use.MOD_ID, "dynamic/projector_" + (counter++));
        Minecraft.getInstance().getTextureManager().register(id, texture);
        cache.put(stationName, id);
        return id;
    }

    public static void clear() {
        CACHE.clear();
        CACHE_22.clear();
    }
}
