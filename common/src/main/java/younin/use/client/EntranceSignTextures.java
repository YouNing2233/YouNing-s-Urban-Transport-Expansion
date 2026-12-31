package younin.use.client;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import younin.use.Use;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 出入口站牌（北京）动态贴图缓存：同一份内容只烤一次，驻留数量受限。 */
public final class EntranceSignTextures {

    /** 1536×1536 贴图约 9MB，限制驻留数量避免显存泄漏。 */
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
    private static int counter = 0;

    private static BufferedImage logo;
    private static boolean logoLoaded = false;

    private EntranceSignTextures() {
    }

    public static ResourceLocation get(String stationCn, String stationEn,
                                       List<EntranceSignCanvas.Line> lines, String exit) {
        final StringBuilder key = new StringBuilder();
        key.append(stationCn).append('|').append(stationEn).append('|');
        if (lines != null) {
            for (final EntranceSignCanvas.Line line : lines) {
                key.append(line.cn()).append('^').append(line.en()).append('^')
                        .append(Integer.toHexString(line.color())).append(';');
            }
        }
        key.append('|').append(exit);
        return of(key.toString(), () -> EntranceSignCanvas.render(stationCn, stationEn, lines, exit, logo()));
    }

    /** 未检测到车站（不在 MTR 车站区域内）时的占位牌面。 */
    public static ResourceLocation placeholder(String exit) {
        return of("placeholder|" + exit, () -> EntranceSignCanvas.renderPlaceholder(exit, logo()));
    }

    private static ResourceLocation of(String key, java.util.function.Supplier<BufferedImage> supplier) {
        final ResourceLocation cached = CACHE.get(key);
        if (cached != null) {
            return cached;
        }
        final ResourceLocation id = bake(supplier.get());
        CACHE.put(key, id);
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
        final ResourceLocation id = new ResourceLocation(Use.MOD_ID, "dynamic/entrance_sign_" + (counter++));
        Minecraft.getInstance().getTextureManager().register(id, texture);
        return id;
    }

    private static synchronized BufferedImage logo() {
        if (!logoLoaded) {
            logoLoaded = true;
            try (InputStream in = Minecraft.getInstance().getResourceManager()
                    .getResource(new ResourceLocation(Use.MOD_ID, "textures/block/entrance_sign_logo.png"))
                    .orElseThrow().open()) {
                logo = ImageIO.read(in);
            } catch (Exception e) {
                logo = null;
            }
        }
        return logo;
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
