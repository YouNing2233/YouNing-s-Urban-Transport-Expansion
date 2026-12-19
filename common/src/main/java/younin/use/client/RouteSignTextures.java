package younin.use.client;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import younin.use.Use;

import java.awt.image.BufferedImage;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 路线牌贴图缓存：同一份内容只烤一次，驻留数量受限避免显存泄漏。 */
public final class RouteSignTextures {

    private static final int MAX_TEXTURES = 12;

    private static final Map<String, ResourceLocation> HEAD_CACHE = linkedCache();
    private static final Map<String, ResourceLocation> MAP_CACHE = linkedCache();
    private static int counter = 0;

    private RouteSignTextures() {
    }

    private static Map<String, ResourceLocation> linkedCache() {
        return new LinkedHashMap<>(16, 0.75F, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, ResourceLocation> eldest) {
                if (size() > MAX_TEXTURES) {
                    release(eldest.getValue());
                    return true;
                }
                return false;
            }
        };
    }

    public static ResourceLocation header(long platformId, String destCn, String destEn, RouteSignCanvas.LineInfo line, int arrowMask) {
        // 加入 platformId：不同站台即使站名/线路/箭头完全相同，也必须各自烤图，
        // 否则刷子换站台后 BE 的 platformId 变了但缓存复用旧纹理，牌面不更新。
        final String key = platformId + '|' + destCn + '|' + destEn + '|'
                + (line == null ? "" : line.number() + line.suffix() + line.latin() + line.color()) + '|' + arrowMask;
        final ResourceLocation cached = HEAD_CACHE.get(key);
        if (cached != null) {
            return cached;
        }
        final BufferedImage image = RouteSignCanvas.header(destCn, destEn, line, arrowMask);
        final ResourceLocation id = bake(image, "route_head_");
        HEAD_CACHE.put(key, id);
        return id;
    }

    public static ResourceLocation map(long platformId, List<RouteSignCanvas.Stop> stops, RouteSignCanvas.LineInfo line) {
        final StringBuilder key = new StringBuilder();
        key.append(platformId).append('|');
        if (stops != null) {
            for (final RouteSignCanvas.Stop stop : stops) {
                key.append(stop.cn()).append('/').append(stop.en()).append('/')
                        .append(stop.transfersCn()).append('/').append(stop.transfersEn()).append('/')
                        .append(stop.transfersColor()).append('/')
                        .append(stop.current() ? '1' : '0').append(stop.ellipsis() ? 'E' : 'S').append(';');
            }
        }
        key.append('|').append(line == null ? "" : line.number() + line.suffix() + line.latin() + line.color());
        final String cacheKey = key.toString();
        final ResourceLocation cached = MAP_CACHE.get(cacheKey);
        if (cached != null) {
            return cached;
        }
        final BufferedImage image = RouteSignCanvas.map(stops, line);
        final ResourceLocation id = bake(image, "route_map_");
        MAP_CACHE.put(cacheKey, id);
        return id;
    }

    private static ResourceLocation bake(BufferedImage image, String prefix) {
        final NativeImage nativeImage = new NativeImage(NativeImage.Format.RGBA, image.getWidth(), image.getHeight(), false);
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                final int argb = image.getRGB(x, y);
                nativeImage.setPixelRGBA(x, y, (argb & 0xFF00FF00) | ((argb & 0xFF) << 16) | ((argb >> 16) & 0xFF));
            }
        }
        final DynamicTexture texture = new DynamicTexture(nativeImage);
        texture.setFilter(false, false);
        final ResourceLocation id = new ResourceLocation(Use.MOD_ID, "dynamic/" + prefix + (counter++));
        Minecraft.getInstance().getTextureManager().register(id, texture);
        return id;
    }

    public static void clear() {
        for (final ResourceLocation id : HEAD_CACHE.values()) {
            release(id);
        }
        for (final ResourceLocation id : MAP_CACHE.values()) {
            release(id);
        }
        HEAD_CACHE.clear();
        MAP_CACHE.clear();
    }

    private static void release(ResourceLocation id) {
        if (id != null) {
            Minecraft.getInstance().getTextureManager().release(id);
        }
    }
}
