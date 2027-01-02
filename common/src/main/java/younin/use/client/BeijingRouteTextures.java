package younin.use.client;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import younin.use.Use;

import javax.imageio.ImageIO;
import java.awt.Font;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 北京竖版路线牌贴图缓存：同一份内容只烤一次，驻留数量受限，逐出时释放显存。 */
public final class BeijingRouteTextures {

    private static final int MAX_TEXTURES = 12;
    private static final int TEX_W = 704;
    private static final int TEX_H = 1344;

    private static final Map<String, ResourceLocation> CACHE = new LinkedHashMap<>(16, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, ResourceLocation> eldest) {
            if (size() > MAX_TEXTURES) {
                release(eldest.getValue());
                return true;
            }
            return false;
        }
    };

    private static BeijingRouteCanvas CANVAS;
    private static int counter = 0;

    private BeijingRouteTextures() {
    }

    public static ResourceLocation texture(long platformId, List<BeijingRouteCanvas.Stop> stops, BeijingRouteCanvas.Line line, int mask) {
        final StringBuilder key = new StringBuilder();
        key.append(platformId).append('|').append(mask).append('|')
                .append(line.cn()).append('/').append(line.en()).append('/').append(line.color()).append('|');
        for (final BeijingRouteCanvas.Stop stop : stops) {
            key.append(stop.cn()).append('/').append(stop.en()).append('/');
            for (final BeijingRouteCanvas.Line transfer : stop.transfers()) {
                key.append(transfer.cn()).append('~').append(transfer.en()).append('~').append(transfer.color()).append(',');
            }
            key.append(stop.current() ? '1' : '0').append(';');
        }
        final String cacheKey = key.toString();
        final ResourceLocation cached = CACHE.get(cacheKey);
        if (cached != null) {
            return cached;
        }
        final BufferedImage image = canvas().render(TEX_W, TEX_H, line, stops, mask);
        final ResourceLocation id = bake(image);
        CACHE.put(cacheKey, id);
        return id;
    }

    private static BeijingRouteCanvas canvas() {
        if (CANVAS == null) {
            final Font font = loadFont();
            final BufferedImage transfer = loadImage("textures/block/transfer.png");
            CANVAS = new BeijingRouteCanvas(font, transfer);
        }
        return CANVAS;
    }

    private static Font loadFont() {
        try (InputStream in = Minecraft.getInstance().getResourceManager()
                .getResource(new ResourceLocation("use", "font/dengxian.ttf")).orElseThrow().open()) {
            return Font.createFont(Font.TRUETYPE_FONT, in);
        } catch (Exception e) {
            return new Font(Font.SANS_SERIF, Font.PLAIN, 12);
        }
    }

    private static BufferedImage loadImage(String path) {
        try (InputStream in = Minecraft.getInstance().getResourceManager()
                .getResource(new ResourceLocation("use", path)).orElseThrow().open()) {
            return ImageIO.read(in);
        } catch (Exception e) {
            return null;
        }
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
        final ResourceLocation id = new ResourceLocation(Use.MOD_ID, "dynamic/beijing_route_" + (counter++));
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
