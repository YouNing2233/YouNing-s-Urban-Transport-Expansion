package younin.use.client;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import younin.use.Use;

import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

/** 北京地铁 PIDS 画面贴图缓存：内容不变不重烤。 */
public final class BjPidsTextures {

    private static final java.util.Map<ResourceLocation, Integer> HEIGHTS = new java.util.HashMap<>();

    public static int heightOf(final ResourceLocation id) {
        return HEIGHTS.getOrDefault(id, 68);
    }

    private static final long TTL_MS = 5000L;
    private static final Map<String, Entry> CACHE = new HashMap<>();

    private record Entry(ResourceLocation location, long stamp) {
    }

    private BjPidsTextures() {
    }

    public static ResourceLocation of(String key, BufferedImage image) {
        final long now = System.currentTimeMillis();
        final Entry cached = CACHE.get(key);
        if (cached != null && now - cached.stamp() < TTL_MS) {
            return cached.location();
        }
        final int w = image.getWidth();
        final int h = image.getHeight();
        final NativeImage nativeImage = new NativeImage(NativeImage.Format.RGBA, w, h, false);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                final int argb = image.getRGB(x, y);
                nativeImage.setPixelRGBA(x, y, (argb & 0xFF00FF00) | ((argb & 0xFF) << 16) | ((argb >> 16) & 0xFF));
            }
        }
        final ResourceLocation location = cached != null ? cached.location()
                : new ResourceLocation(Use.MOD_ID, "dynamic/bj_pids_" + CACHE.size());
        final DynamicTexture texture = new DynamicTexture(nativeImage);
        texture.setFilter(false, false);
        Minecraft.getInstance().getTextureManager().register(location, texture);
        CACHE.put(key, new Entry(location, now));
        return location;
    }

    /** 滚动条长条贴图，按文案缓存；文案不变不重烘。 */
    public static ResourceLocation marquee(final String message, final int fontSize) {
        final String text = message == null ? "" : message;
        return of("mq_" + text.hashCode(), BjPidsPainter.bakeMarquee(text, 1400, fontSize));
    }
}
