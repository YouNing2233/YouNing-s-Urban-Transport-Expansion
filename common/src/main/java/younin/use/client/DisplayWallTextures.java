package younin.use.client;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import younin.use.Use;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/** 显示屏文字的烘焙缓存：一行文字 → 一张 256×64 的透明底贴图。 */
public final class DisplayWallTextures {
    public static final int TILE_W = 256;
    public static final int TILE_H = 64;
    public static final int FONT_SIZE = 18;

    private static final Map<String, ResourceLocation> CACHE = new HashMap<>();
    private static Font font;
    private static int counter = 0;

    private DisplayWallTextures() {
    }

    public static Font font() {
        if (font != null) {
            return font;
        }
        try (InputStream stream = DisplayWallTextures.class.getResourceAsStream("/assets/use/font/dengxian.ttf")) {
            if (stream != null) {
                font = Font.createFont(Font.TRUETYPE_FONT, stream).deriveFont((float) FONT_SIZE);
            }
        } catch (Exception ignored) {
        }
        if (font == null) {
            font = new Font(Font.SANS_SERIF, Font.BOLD, FONT_SIZE);
        }
        return font;
    }

    private static ResourceLocation blankTexture;

    /** 纯白 1×1 贴图，用于按颜色铺底色与边框。 */
    public static ResourceLocation blank() {
        if (blankTexture != null) {
            return blankTexture;
        }
        final NativeImage nativeImage = new NativeImage(1, 1, true);
        nativeImage.setPixelRGBA(0, 0, 0xFFFFFFFF);
        final DynamicTexture texture = new DynamicTexture(nativeImage);
        texture.setFilter(false, false);
        blankTexture = new ResourceLocation(Use.MOD_ID, "dynamic/display_blank");
        Minecraft.getInstance().getTextureManager().register(blankTexture, texture);
        return blankTexture;
    }

    public static ResourceLocation of(String text, int color, int total) {
        final String key = text + "|" + color + "|" + total;
        final ResourceLocation cached = CACHE.get(key);
        if (cached != null) {
            return cached;
        }
        final BufferedImage image = new BufferedImage(TILE_W * Math.max(1, total), TILE_H, BufferedImage.TYPE_INT_ARGB);
        final Graphics2D graphics = image.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        graphics.setFont(font());
        graphics.setColor(new Color(color, true));
        final int fullW = TILE_W * Math.max(1, total);
        final int width = graphics.getFontMetrics().stringWidth(text);
        graphics.drawString(text, Math.max(0, (fullW - width) / 2), TILE_H / 2 + graphics.getFontMetrics().getAscent() / 2 - 2);
        graphics.dispose();

        final NativeImage nativeImage = toNative(image);
        final DynamicTexture texture = new DynamicTexture(nativeImage);
        texture.setFilter(false, false);
        final ResourceLocation id = new ResourceLocation(Use.MOD_ID, "dynamic/display_" + (counter++));
        Minecraft.getInstance().getTextureManager().register(id, texture);
        CACHE.put(key, id);
        return id;
    }

    public static NativeImage toNative(BufferedImage image) {
        final NativeImage nativeImage = new NativeImage(image.getWidth(), image.getHeight(), true);
        for (int x = 0; x < image.getWidth(); x++) {
            for (int y = 0; y < image.getHeight(); y++) {
                nativeImage.setPixelRGBA(x, y, image.getRGB(x, y));
            }
        }
        return nativeImage;
    }

    public static void clear() {
        CACHE.clear();
    }
}
