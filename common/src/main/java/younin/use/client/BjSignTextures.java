package younin.use.client;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import younin.use.Use;

import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

/** 站名牌整幅贴图的缓存（每 total/站名/线路 组合一张）。 */
public final class BjSignTextures {

    private static final Map<String, ResourceLocation> CACHE = new HashMap<>();
    private static int counter = 0;

    private BjSignTextures() {
    }

    public static ResourceLocation of(String key, BufferedImage image) {
        final ResourceLocation cached = CACHE.get(key);
        if (cached != null) {
            return cached;
        }
        final NativeImage nativeImage = BjSignPainter.toNative(image);
        final DynamicTexture texture = new DynamicTexture(nativeImage);
        texture.setFilter(false, false);
        final ResourceLocation id = new ResourceLocation(Use.MOD_ID, "dynamic/sign_" + (counter++));
        Minecraft.getInstance().getTextureManager().register(id, texture);
        CACHE.put(key, id);
        return id;
    }

    public static void clear() {
        CACHE.clear();
    }
}
