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

/** 列车时刻表贴图缓存：同一份内容（站/终点/线路/班次）只烤一次。 */
public final class TimetableTextures {

    /**
     * 一张 1024×986 贴图约占 4MB 显存，班次每分钟都会变，必须限制驻留数量：
     * 超出上限时释放最久未用的那张，避免长时间游玩后显存被历史贴图占满。
     */
    private static final int MAX_TEXTURES = 8;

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

    /** 22 号线版式（1024×1024）单独一份缓存，避免与北京款互相顶掉。 */
    private static final Map<String, ResourceLocation> CACHE22 =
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

    private TimetableTextures() {
    }

    public static ResourceLocation of(String stationCn, String stationEn, String destCn, String destEn,
                                      TimetableCanvas.LineInfo line, List<List<String>> minutes) {
        final String cacheKey = buildKey(stationCn, stationEn, destCn, destEn, line, minutes);
        final ResourceLocation cached = CACHE.get(cacheKey);
        if (cached != null) {
            return cached;
        }
        final BufferedImage image = TimetableCanvas.render(stationCn, stationEn, destCn, destEn, line, minutes);
        final ResourceLocation id = register(image);
        CACHE.put(cacheKey, id);
        return id;
    }

    /** 22 号线版式（1024×1024、6–22 点 17 行）：与北京款同参数，仅画布不同。 */
    public static ResourceLocation of22(String stationCn, String stationEn, String destCn, String destEn,
                                        TimetableCanvas.LineInfo line, List<List<String>> minutes) {
        final String cacheKey = "22|" + buildKey(stationCn, stationEn, destCn, destEn, line, minutes);
        final ResourceLocation cached = CACHE22.get(cacheKey);
        if (cached != null) {
            return cached;
        }
        final BufferedImage image = TimetableCanvas22.render(stationCn, stationEn, destCn, destEn, line, minutes);
        final ResourceLocation id = register(image);
        CACHE22.put(cacheKey, id);
        return id;
    }

    private static String buildKey(String stationCn, String stationEn, String destCn, String destEn,
                                   TimetableCanvas.LineInfo line, List<List<String>> minutes) {
        final StringBuilder key = new StringBuilder();
        key.append(stationCn).append('|').append(stationEn).append('|')
                .append(destCn).append('|').append(destEn).append('|')
                .append(line == null ? "" : line.number() + line.name() + line.latin() + line.color()).append('|');
        if (minutes != null) {
            for (List<String> row : minutes) {
                if (row != null) {
                    key.append(String.join(",", row));
                }
                key.append(';');
            }
        }
        return key.toString();
    }

    private static ResourceLocation register(BufferedImage image) {
        final NativeImage nativeImage = new NativeImage(NativeImage.Format.RGBA, image.getWidth(), image.getHeight(), false);
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                final int argb = image.getRGB(x, y);
                nativeImage.setPixelRGBA(x, y, (argb & 0xFF00FF00) | ((argb & 0xFF) << 16) | ((argb >> 16) & 0xFF));
            }
        }
        final DynamicTexture texture = new DynamicTexture(nativeImage);
        texture.setFilter(false, false);
        final ResourceLocation id = new ResourceLocation(Use.MOD_ID, "dynamic/timetable_" + (counter++));
        Minecraft.getInstance().getTextureManager().register(id, texture);
        return id;
    }

    public static void clear() {
        for (final ResourceLocation id : CACHE.values()) {
            release(id);
        }
        CACHE.clear();
        for (final ResourceLocation id : CACHE22.values()) {
            release(id);
        }
        CACHE22.clear();
    }

    private static void release(ResourceLocation id) {
        if (id != null) {
            Minecraft.getInstance().getTextureManager().release(id);
        }
    }
}
