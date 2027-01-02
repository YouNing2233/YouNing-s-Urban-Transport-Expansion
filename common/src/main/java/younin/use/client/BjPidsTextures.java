package younin.use.client;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;
import younin.use.Use;

import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/** 北京地铁 PIDS 画面贴图缓存：内容不变不重烤。 */
public final class BjPidsTextures {

    private static final Map<ResourceLocation, Integer> HEIGHTS = new HashMap<>();

    public static int heightOf(final ResourceLocation id) {
        return HEIGHTS.getOrDefault(id, 74);
    }

    private static final long TTL_MS = 5000L;
    private static final Map<String, Entry> CACHE = new HashMap<>();

    private record Entry(ResourceLocation location, long stamp) {
    }

    private BjPidsTextures() {
    }

    /**
     * 资源包重载后调用：丢掉烘焙缓存。贴图 ID 会复用，下一次绘制时（TTL 到期）重新烤。
     */
    public static void invalidate() {
        HEIGHTS.clear();
        CACHE.clear();
    }

    /**
     * 缓存命中时不执行 {@code painter}，避免每帧重画 1920x885 的底图。
     */
    public static ResourceLocation of(String key, Supplier<BufferedImage> painter) {
        final long now = System.currentTimeMillis();
        final Entry cached = CACHE.get(key);
        if (cached != null && now - cached.stamp() < TTL_MS) {
            return cached.location();
        }
        return upload(key, painter.get(), now);
    }

    public static ResourceLocation of(String key, BufferedImage image) {
        final long now = System.currentTimeMillis();
        final Entry cached = CACHE.get(key);
        if (cached != null && now - cached.stamp() < TTL_MS) {
            return cached.location();
        }
        return upload(key, image, now);
    }

    private static ResourceLocation upload(String key, BufferedImage image, long now) {
        final int w = image.getWidth();
        final int h = image.getHeight();
        final NativeImage nativeImage = new NativeImage(NativeImage.Format.RGBA, w, h, false);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                final int argb = image.getRGB(x, y);
                nativeImage.setPixelRGBA(x, y, (argb & 0xFF00FF00) | ((argb & 0xFF) << 16) | ((argb >> 16) & 0xFF));
            }
        }
        final Entry cached = CACHE.get(key);
        // 用内容 key 的稳定 hash 编号，而不是 CACHE.size()：后者在资源包重载/invalidate 后
        // 会复用旧 ID，配合 MoreRenderLayers.LIGHT_CACHE（永不清空）可能让走字条绑到错误贴图。
        final ResourceLocation location = cached != null ? cached.location()
                : new ResourceLocation(Use.MOD_ID, "dynamic/bj_pids_" + Integer.toHexString(key.hashCode()));
        final TextureManager textureManager = Minecraft.getInstance().getTextureManager();
        // 先释放同 ID 的旧贴图，否则每 5 秒重烤一次就会漏一张 1920x885 的显存。
        textureManager.release(location);
        final DynamicTexture texture = new DynamicTexture(nativeImage);
        texture.setFilter(false, false);
        textureManager.register(location, texture);
        HEIGHTS.put(location, h);
        CACHE.put(key, new Entry(location, now));
        return location;
    }

    /** 滚动条长条贴图，按文案 + 列宽 + 字号缓存；不变不重烘。 */
    public static ResourceLocation marquee(final String message, final int width, final int fontSize) {
        final String text = message == null ? "" : message;
        return of("mq/" + width + "/" + fontSize + "/" + text.hashCode(),
                () -> BjPidsPainter.bakeMarquee(text, width, fontSize));
    }
}
