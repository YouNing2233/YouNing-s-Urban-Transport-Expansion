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

/** 站名牌（北京、22号线）动态贴图缓存：同一份内容只烤一次，驻留数量受限。 */
public final class StationNameTextures {

    /** 1536×1024 贴图约 6MB，限制驻留数量避免显存泄漏。 */
    private static final int MAX_TEXTURES = 12;

    private static final Map<String, ResourceLocation> CACHE =
            new LinkedHashMap<>(16, 0.75F, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, ResourceLocation> eldest) {
                    if (size() > MAX_TEXTURES) {
                        release(eldest.getValue());
                        return true;
                    }
                    return false;
                }
            };
    private static int counter = 0;

    private StationNameTextures() {
    }

    public static ResourceLocation get(long platformId, String stationCn, String stationEn,
                                       String subCn, String subEn, List<Integer> colors) {
        final String key = platformId + '|' + stationCn + '|' + stationEn + '|' + subCn + '|' + subEn + '|' + colors;
        final ResourceLocation cached = CACHE.get(key);
        if (cached != null) {
            return cached;
        }
        final ResourceLocation id = bake(StationNameCanvas.render(stationCn, stationEn, subCn, subEn, colors));
        CACHE.put(key, id);
        return id;
    }

    private static final String PLACEHOLDER_KEY = "\u0000placeholder";

    /** 未选择站台（或站台已被删除）时的占位牌面：白底圆角 + 提示文字，保证方块放下来就看得见。 */
    public static ResourceLocation placeholder() {
        final ResourceLocation cached = CACHE.get(PLACEHOLDER_KEY);
        if (cached != null) {
            return cached;
        }
        final ResourceLocation id = bake(StationNameCanvas.renderPlaceholder());
        CACHE.put(PLACEHOLDER_KEY, id);
        return id;
    }

    private static ResourceLocation bake(BufferedImage image) {
        final NativeImage nativeImage = new NativeImage(NativeImage.Format.RGBA, image.getWidth(), image.getHeight(), false);
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                final int argb = image.getRGB(x, y);
                nativeImage.setPixelRGBA(x, y, (argb & 0xFF00FF00) | ((argb & 0xFF) << 16) | ((argb >> 16) & 0xFF));
            }
        }
        final DynamicTexture texture = new DynamicTexture(nativeImage);
        texture.setFilter(false, false);
        final ResourceLocation id = new ResourceLocation(Use.MOD_ID, "dynamic/station_name_" + (counter++));
        Minecraft.getInstance().getTextureManager().register(id, texture);
        return id;
    }

    public static void clear() {
        for (final ResourceLocation id : CACHE.values()) {
            release(id);
        }
        CACHE.clear();
    }

    private static void release(ResourceLocation id) {
        if (id != null) {
            Minecraft.getInstance().getTextureManager().release(id);
        }
    }
}
