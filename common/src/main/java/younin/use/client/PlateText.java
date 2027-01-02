package younin.use.client;

import com.mojang.blaze3d.platform.NativeImage;
import mtr.client.ClientData;
import mtr.data.IGui;
import mtr.mappings.Utilities;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import younin.use.Use;

import java.io.IOException;

import static mtr.data.IGui.ARGB_BLACK;
import static mtr.data.IGui.RGB_WHITE;

/**
 * 吊板贴图绘制用的文字与像素工具。
 *
 * <p>文字像素由 MTR 自己的 {@code getTextPixels} 生成（跟随游戏语言设置，双语用 {@code |} 分隔），
 * 这里只负责把像素画进 {@link NativeImage}，与天津地铁 MTR3 适配版的 {@code RouteMapGenerator}
 * 使用同一套绘制算法（MIT）。</p>
 */
public final class PlateText implements IGui {

    /** 一张文字贴图：像素、宽高，以及实际占用宽度（用于右对齐）。 */
    public record Text(byte[] pixels, int width, int height, int renderWidth) {

        public boolean isEmpty() {
            return pixels == null || pixels.length == 0 || width <= 0 || height <= 0;
        }
    }

    public static final Text EMPTY = new Text(new byte[0], 0, 0, 0);

    /** 模组自带字体（等线体），用法与 TJM 的 USE_TIANJIN_METRO_FONT 一致。 */
    private static java.awt.Font USE_FONT;
    private static boolean useFontTried;

    private PlateText() {
    }

    private static java.awt.Font loadUseFont() {
        if (!useFontTried) {
            useFontTried = true;
            try {
                final var optional = Minecraft.getInstance().getResourceManager().getResource(new ResourceLocation(Use.MOD_ID, "font/dengxian.ttf"));
                if (optional.isEmpty()) {
                    Use.LOGGER.warn("USE font not found, falling back to MTR font");
                    return USE_FONT;
                }
                try (var stream = optional.get().open()) {
                    USE_FONT = java.awt.Font.createFont(java.awt.Font.TRUETYPE_FONT, stream);
                }
            } catch (Exception e) {
                Use.LOGGER.warn("Unable to load the USE font, falling back to MTR font", e);
            }
        }
        return USE_FONT;
    }

    /**
     * 用模组自带字体（dengxian.ttf）渲染文字块，替代 MTR 的 {@code getTextPixels}。
     *
     * <p>与 {@link #create} 返回同样的 {@link Text}，区别只是字形来自模组资源，
     * 和本模组其他 PIDS / 指示牌保持一致。字体加载失败时自动回退到 MTR 字体。</p>
     */
    public static Text createWithUseFont(String text, int maxWidth, int maxHeight, int fontSizeCjk, int fontSize, int padding, IGui.HorizontalAlignment horizontalAlignment) {
        final java.awt.Font base = loadUseFont();
        if (base == null || text == null || text.isEmpty() || maxWidth <= 0 || maxHeight <= 0) {
            return create(text, maxWidth, maxHeight, fontSizeCjk, fontSize, padding, horizontalAlignment);
        }

        try {
            final String[] parts = text.split("\\|");
            final int[] sizes = new int[parts.length];
            final int[] lineHeights = new int[parts.length];
            final java.awt.font.FontRenderContext context = new java.awt.font.FontRenderContext(new java.awt.geom.AffineTransform(), true, true);

            int textWidth = 0;
            int textHeight = 0;
            for (int i = 0; i < parts.length; i++) {
                final boolean cjk = IGui.isCjk(parts[i]) || base.canDisplayUpTo(parts[i]) >= 0;
                sizes[i] = cjk ? fontSizeCjk : fontSize;
                final java.awt.Font sized = base.deriveFont(java.awt.Font.PLAIN, sizes[i]);
                textWidth = Math.max(textWidth, (int) Math.ceil(sized.getStringBounds(parts[i], context).getWidth()));
                lineHeights[i] = Math.max(1, (int) Math.ceil(sizes[i] * mtr.client.ClientCache.LINE_HEIGHT_MULTIPLIER));
                textHeight += lineHeights[i];
            }

            if (textWidth <= 0 || textHeight <= 0) {
                return EMPTY;
            }

            // 超出可用区域时整体等比缩小（与 MTR 的 maxWidth/maxHeight 行为一致）
            final float scale = Math.min(1F, Math.min((float) maxWidth / textWidth, (float) maxHeight / textHeight));
            final int imageWidth = Math.max(1, Math.round(textWidth * scale));
            final int imageHeight = Math.max(1, Math.round(textHeight * scale));

            final java.awt.image.BufferedImage image = new java.awt.image.BufferedImage(imageWidth, imageHeight, java.awt.image.BufferedImage.TYPE_BYTE_GRAY);
            final java.awt.Graphics2D graphics = image.createGraphics();
            graphics.setColor(java.awt.Color.WHITE);
            graphics.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING, java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            graphics.setRenderingHint(java.awt.RenderingHints.KEY_RENDERING, java.awt.RenderingHints.VALUE_RENDER_QUALITY);

            int offsetY = 0;
            for (int i = 0; i < parts.length; i++) {
                final java.awt.Font sized = base.deriveFont(java.awt.Font.PLAIN, Math.max(1, sizes[i] * scale));
                graphics.setFont(sized);
                final int lineWidth = (int) Math.ceil(sized.getStringBounds(parts[i], context).getWidth());
                final int offsetX = horizontalAlignment == IGui.HorizontalAlignment.CENTER ? Math.max(0, (imageWidth - lineWidth) / 2) : 0;
                graphics.drawString(parts[i], offsetX, offsetY + Math.round(lineHeights[i] * scale * 0.78F));
                offsetY += Math.round(lineHeights[i] * scale);
            }
            graphics.dispose();

            final byte[] raster = ((java.awt.image.DataBufferByte) image.getRaster().getDataBuffer()).getData();
            final byte[] pixels = new byte[raster.length];
            System.arraycopy(raster, 0, pixels, 0, raster.length);
            image.flush();
            return new Text(pixels, imageWidth, imageHeight, imageWidth);
        } catch (Exception e) {
            Use.LOGGER.warn("Unable to render text with the USE font, falling back to MTR font", e);
            return create(text, maxWidth, maxHeight, fontSizeCjk, fontSize, padding, horizontalAlignment);
        }
    }

    /**
     * 生成一张文字贴图。
     *
     * @param maxWidth 允许的最大宽度
     * @param maxHeight 允许的最大高度
     * @param fontSizeCjk CJK 字号
     * @param fontSize 拉丁字号
     * @param padding 内边距
     */
    public static Text create(String text, int maxWidth, int maxHeight, int fontSizeCjk, int fontSize, int padding, IGui.HorizontalAlignment horizontalAlignment) {
        if (text == null || text.isEmpty() || maxWidth <= 0 || maxHeight <= 0) {
            return EMPTY;
        }

        try {
            final int[] dimensions = new int[2];
            final byte[] pixels = ClientData.DATA_CACHE.getTextPixels(text, dimensions, maxWidth, maxHeight, fontSizeCjk, fontSize, padding, horizontalAlignment);
            if (pixels == null || dimensions[0] <= 0 || dimensions[1] <= 0) {
                return EMPTY;
            }
            return new Text(pixels, dimensions[0], dimensions[1], dimensions[0]);
        } catch (Exception e) {
            return EMPTY;
        }
    }

    /** 把文字贴图按对齐方式画到目标图片上；{@code backgroundColor} 不透明时会先铺底。 */
    public static void drawString(NativeImage nativeImage, Text text, int x, int y, IGui.HorizontalAlignment horizontalAlignment, IGui.VerticalAlignment verticalAlignment, int backgroundColor, int textColor, boolean rotate90) {
        if (text == null || text.isEmpty()) {
            return;
        }

        if (((backgroundColor >> 24) & 0xFF) > 0) {
            for (int drawX = 0; drawX < (rotate90 ? text.height() : text.renderWidth()); drawX++) {
                for (int drawY = 0; drawY < (rotate90 ? text.renderWidth() : text.height()); drawY++) {
                    drawPixelSafe(nativeImage, (int) horizontalAlignment.getOffset(drawX + x, (rotate90 ? text.height() : text.renderWidth())), (int) verticalAlignment.getOffset(drawY + y, (rotate90 ? text.renderWidth() : text.height())), backgroundColor);
                }
            }
        }

        int drawX = 0;
        int drawY = rotate90 ? text.renderWidth() - 1 : 0;
        for (int i = 0; i < text.renderWidth() * text.height(); i++) {
            blendPixel(nativeImage, (int) horizontalAlignment.getOffset(x + drawX, (rotate90 ? text.height() : text.renderWidth())), (int) verticalAlignment.getOffset(y + drawY, (rotate90 ? text.renderWidth() : text.height())), ((text.pixels()[i] & 0xFF) << 24) + (textColor & RGB_WHITE));
            if (rotate90) {
                drawY--;
                if (drawY < 0) {
                    drawY = text.renderWidth() - 1;
                    drawX++;
                }
            } else {
                drawX++;
                if (drawX == text.renderWidth()) {
                    drawX = 0;
                    drawY++;
                }
            }
        }
    }

    /** 把一张贴图（例如 MTR 的箭头）按目标尺寸缩放后画上去。 */
    public static void drawResource(NativeImage nativeImage, ResourceLocation resource, int x, int y, int width, int height, boolean flipX, float v1, float v2, int color) throws IOException {
        final NativeImage source = NativeImage.read(NativeImage.Format.RGBA, Utilities.getInputStream(Minecraft.getInstance().getResourceManager().getResource(resource)));
        final int resourceWidth = source.getWidth();
        final int resourceHeight = source.getHeight();

        for (int drawX = 0; drawX < width; drawX++) {
            for (int drawY = Math.round(v1 * height); drawY < Math.round(v2 * height); drawY++) {
                final float pixelX = (float) drawX / width * resourceWidth;
                final float pixelY = (float) drawY / height * resourceHeight;
                final int floorX = (int) pixelX;
                final int floorY = (int) pixelY;
                final int ceilX = floorX + 1;
                final int ceilY = floorY + 1;
                final float percentX1 = ceilX - pixelX;
                final float percentY1 = ceilY - pixelY;
                final float percentX2 = pixelX - floorX;
                final float percentY2 = pixelY - floorY;
                final int pixel1 = source.getPixelRGBA(Mth.clamp(floorX, 0, resourceWidth - 1), Mth.clamp(floorY, 0, resourceHeight - 1));
                final int pixel2 = source.getPixelRGBA(Mth.clamp(ceilX, 0, resourceWidth - 1), Mth.clamp(floorY, 0, resourceHeight - 1));
                final int pixel3 = source.getPixelRGBA(Mth.clamp(floorX, 0, resourceWidth - 1), Mth.clamp(ceilY, 0, resourceHeight - 1));
                final int pixel4 = source.getPixelRGBA(Mth.clamp(ceilX, 0, resourceWidth - 1), Mth.clamp(ceilY, 0, resourceHeight - 1));
                final float luminance1 = ((pixel1 >> 24) & 0xFF) * percentX1 * percentY1;
                final float luminance2 = ((pixel2 >> 24) & 0xFF) * percentX2 * percentY1;
                final float luminance3 = ((pixel3 >> 24) & 0xFF) * percentX1 * percentY2;
                final float luminance4 = ((pixel4 >> 24) & 0xFF) * percentX2 * percentY2;
                blendPixel(nativeImage, (flipX ? width - drawX - 1 : drawX) + x, drawY + y, (color & RGB_WHITE) + ((int) (luminance1 + luminance2 + luminance3 + luminance4) << 24));
            }
        }
    }

    /**
     * 把一张<strong>彩色</strong>贴图按目标尺寸缩放后原样画上去（保留 RGB，不染色）。
     * 换乘图标是多色的，不能用 {@link #drawResource}（那个会整体染色）。
     */
    public static void blit(NativeImage nativeImage, ResourceLocation resource, int x, int y, int width, int height) throws IOException {
        final NativeImage source = NativeImage.read(NativeImage.Format.RGBA, Utilities.getInputStream(Minecraft.getInstance().getResourceManager().getResource(resource)));
        final int resourceWidth = source.getWidth();
        final int resourceHeight = source.getHeight();

        for (int drawX = 0; drawX < width; drawX++) {
            for (int drawY = 0; drawY < height; drawY++) {
                final int sourceX = Mth.clamp((int) ((float) drawX / width * resourceWidth), 0, resourceWidth - 1);
                final int sourceY = Mth.clamp((int) ((float) drawY / height * resourceHeight), 0, resourceHeight - 1);
                final int pixel = source.getPixelRGBA(sourceX, sourceY);
                if (((pixel >> 24) & 0xFF) > 0) {
                    blendPixel(nativeImage, x + drawX, y + drawY, invertColor(pixel));
                }
            }
        }
    }

    /**
     * 黑白贴图（如换乘图标）灰态版本：把深色像素染成 {@code darkColor}、浅色像素保留白色后缩放画上去。
     * 用于 12 号线版线路图里「已过站」的换乘标。
     */
    public static void blitTinted(NativeImage nativeImage, ResourceLocation resource, int x, int y, int width, int height, int darkColor) throws IOException {
        final NativeImage source = NativeImage.read(NativeImage.Format.RGBA, Utilities.getInputStream(Minecraft.getInstance().getResourceManager().getResource(resource)));
        final int resourceWidth = source.getWidth();
        final int resourceHeight = source.getHeight();

        for (int drawX = 0; drawX < width; drawX++) {
            for (int drawY = 0; drawY < height; drawY++) {
                final int sourceX = Mth.clamp((int) ((float) drawX / width * resourceWidth), 0, resourceWidth - 1);
                final int sourceY = Mth.clamp((int) ((float) drawY / height * resourceHeight), 0, resourceHeight - 1);
                final int pixel = invertColor(source.getPixelRGBA(sourceX, sourceY));
                final int alpha = (pixel >> 24) & 0xFF;
                if (alpha > 0) {
                    final int r = (pixel >> 16) & 0xFF;
                    final int g = (pixel >> 8) & 0xFF;
                    final int b = pixel & 0xFF;
                    final int luminance = (r * 299 + g * 587 + b * 114) / 1000;
                    final int rgb = luminance < 128 ? (darkColor & RGB_WHITE) : RGB_WHITE;
                    blendPixel(nativeImage, x + drawX, y + drawY, (alpha << 24) | rgb);
                }
            }
        }
    }

    public static void blendPixel(NativeImage nativeImage, int x, int y, int color) {        if (isInside(nativeImage, x, y)) {
            final float percent = (float) ((color >> 24) & 0xFF) / 0xFF;
            if (percent > 0) {
                final int existingPixel = nativeImage.getPixelRGBA(x, y);
                final boolean existingTransparent = ((existingPixel >> 24) & 0xFF) == 0;
                final int r1 = existingTransparent ? 0xFF : (existingPixel & 0xFF);
                final int g1 = existingTransparent ? 0xFF : ((existingPixel >> 8) & 0xFF);
                final int b1 = existingTransparent ? 0xFF : ((existingPixel >> 16) & 0xFF);
                final int r2 = (color >> 16) & 0xFF;
                final int g2 = (color >> 8) & 0xFF;
                final int b2 = color & 0xFF;
                final float inversePercent = 1 - percent;
                final int finalColor = ARGB_BLACK | (((int) (r1 * inversePercent + r2 * percent) << 16) + ((int) (g1 * inversePercent + g2 * percent) << 8) + (int) (b1 * inversePercent + b2 * percent));
                drawPixelSafe(nativeImage, x, y, finalColor);
            }
        }
    }

    public static void drawPixelSafe(NativeImage nativeImage, int x, int y, int color) {
        if (isInside(nativeImage, x, y)) {
            nativeImage.setPixelRGBA(x, y, invertColor(color));
        }
    }

    public static int invertColor(int color) {
        return ((color & ARGB_BLACK) != 0 ? ARGB_BLACK : 0) + ((color & 0xFF) << 16) + (color & 0xFF00) + ((color & 0xFF0000) >> 16);
    }

    public static void clearColor(NativeImage nativeImage, int color) {
        for (int x = 0; x < nativeImage.getWidth(); x++) {
            for (int y = 0; y < nativeImage.getHeight(); y++) {
                if (nativeImage.getPixelRGBA(x, y) == color) {
                    nativeImage.setPixelRGBA(x, y, 0);
                }
            }
        }
    }

    public static void fill(NativeImage nativeImage, int color) {
        nativeImage.fillRect(0, 0, nativeImage.getWidth(), nativeImage.getHeight(), invertColor(color));
    }

    /** 填充矩形（含左上，不含右下边界）。 */
    public static void fillRect(NativeImage nativeImage, int x, int y, int width, int height, int color) {
        for (int drawX = x; drawX < x + width; drawX++) {
            for (int drawY = y; drawY < y + height; drawY++) {
                drawPixelSafe(nativeImage, drawX, drawY, color);
            }
        }
    }

    /** 实心圆（站点圆点）。 */
    public static void fillCircle(NativeImage nativeImage, float centerX, float centerY, float radius, int color) {
        final int x0 = (int) Math.floor(centerX - radius);
        final int x1 = (int) Math.ceil(centerX + radius);
        final int y0 = (int) Math.floor(centerY - radius);
        final int y1 = (int) Math.ceil(centerY + radius);
        for (int drawX = x0; drawX <= x1; drawX++) {
            for (int drawY = y0; drawY <= y1; drawY++) {
                final float dx = drawX + 0.5F - centerX;
                final float dy = drawY + 0.5F - centerY;
                if (dx * dx + dy * dy <= radius * radius) {
                    drawPixelSafe(nativeImage, drawX, drawY, color);
                }
            }
        }
    }

    /** 有宽度的线段（线路图的轨道线）。 */
    public static void drawLine(NativeImage nativeImage, float x1, float y1, float x2, float y2, float thickness, int color) {
        final float half = thickness / 2;
        final int minX = (int) Math.floor(Math.min(x1, x2) - half);
        final int maxX = (int) Math.ceil(Math.max(x1, x2) + half);
        final int minY = (int) Math.floor(Math.min(y1, y2) - half);
        final int maxY = (int) Math.ceil(Math.max(y1, y2) + half);
        final float vx = x2 - x1;
        final float vy = y2 - y1;
        final float lengthSquared = vx * vx + vy * vy;

        for (int drawX = minX; drawX <= maxX; drawX++) {
            for (int drawY = minY; drawY <= maxY; drawY++) {
                final float px = drawX + 0.5F;
                final float py = drawY + 0.5F;
                float t = lengthSquared <= 0 ? 0 : ((px - x1) * vx + (py - y1) * vy) / lengthSquared;
                t = Mth.clamp(t, 0, 1);
                final float dx = px - (x1 + vx * t);
                final float dy = py - (y1 + vy * t);
                if (dx * dx + dy * dy <= half * half) {
                    drawPixelSafe(nativeImage, drawX, drawY, color);
                }
            }
        }
    }

    /** 实心多边形（换乘指针的收尖形状）。 */
    public static void fillPolygon(NativeImage nativeImage, float[] xs, float[] ys, int color) {
        if (xs.length < 3 || xs.length != ys.length) {
            return;
        }
        float minY = Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
        for (float y : ys) {
            minY = Math.min(minY, y);
            maxY = Math.max(maxY, y);
        }
        for (int drawY = (int) Math.floor(minY); drawY <= (int) Math.ceil(maxY); drawY++) {
            final float scanY = drawY + 0.5F;
            float rowMin = Float.MAX_VALUE, rowMax = -Float.MAX_VALUE;
            for (int i = 0; i < xs.length; i++) {
                final int j = (i + 1) % xs.length;
                final float y1 = ys[i], y2 = ys[j];
                if ((scanY >= y1 && scanY < y2) || (scanY >= y2 && scanY < y1)) {
                    final float t = (scanY - y1) / (y2 - y1);
                    final float x = xs[i] + t * (xs[j] - xs[i]);
                    rowMin = Math.min(rowMin, x);
                    rowMax = Math.max(rowMax, x);
                }
            }
            if (rowMin <= rowMax) {
                for (int drawX = (int) Math.floor(rowMin); drawX <= (int) Math.ceil(rowMax); drawX++) {
                    drawPixelSafe(nativeImage, drawX, drawY, color);
                }
            }
        }
    }

    /**
     * 以文字块<strong>左下角</strong>为锚点，把它绕锚点逆时针旋转任意角度画上去。
     *
     * <p>等价于 CSS {@code transform: rotate(-45deg); transform-origin: left bottom}：
     * 锚点定在站点正上方，文字沿 45° 向右上延伸，与设计稿的站名排法一致。
     * 用反向映射逐像素采样，避免正向绘制产生空洞。</p>
     *
     * @param anchorX 锚点 X（文字左下角）
     * @param anchorY 锚点 Y（文字左下角）
     * @param angleDegrees 逆时针角度，线路图用 45
     */
    public static void drawStringRotated(NativeImage nativeImage, Text text, float anchorX, float anchorY, float angleDegrees, int textColor) {
        if (text == null || text.isEmpty()) {
            return;
        }

        final double radians = Math.toRadians(angleDegrees);
        final double cos = Math.cos(radians);
        final double sin = Math.sin(radians);
        final int textWidth = text.renderWidth();
        final int textHeight = text.height();
        final int reach = (int) Math.ceil(Math.sqrt((double) textWidth * textWidth + (double) textHeight * textHeight)) + 2;

        for (int offsetY = -reach; offsetY <= reach; offsetY++) {
            for (int offsetX = -reach; offsetX <= reach; offsetX++) {
                // 文字方向 (cos, -sin)，竖直方向 (sin, cos)
                final double sourceX = offsetX * cos - offsetY * sin;
                final double sourceY = offsetX * sin + offsetY * cos;
                final int pixelX = (int) Math.floor(sourceX);
                final int pixelY = (int) Math.floor(sourceY);
                if (pixelX < 0 || pixelY < 0 || pixelX >= textWidth || pixelY >= textHeight) {
                    continue;
                }
                final int alpha = text.pixels()[pixelY * textWidth + pixelX] & 0xFF;
                if (alpha > 0) {
                    blendPixel(nativeImage, Math.round(anchorX + offsetX), Math.round(anchorY + offsetY), (alpha << 24) + (textColor & RGB_WHITE));
                }
            }
        }
    }

    private static boolean isInside(NativeImage nativeImage, int x, int y) {
        return x >= 0 && y >= 0 && x < nativeImage.getWidth() && y < nativeImage.getHeight();
    }
}
