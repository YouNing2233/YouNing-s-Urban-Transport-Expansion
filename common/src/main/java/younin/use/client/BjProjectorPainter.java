package younin.use.client;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import younin.use.Use;

import java.awt.Font;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.InputStream;

/**
 * 站名投影仪（北京）的文字贴图烘焙器：用钟齐志莽行书把中文站名写成黑字透明底。
 *
 * <p>文字颜色走 AWT 直接输出黑色（不靠渲染器染色），这样投影仪本体固定纯黑、
 * 不需要自定义颜色逻辑。字体来自模组资源 {@code font/zhimangxing.ttf}（SIL OFL 1.1）。</p>
 */
public final class BjProjectorPainter {

    /** 贴图高度（像素）：投影仪贴图宽高比固定 10:1。提高到 256 以避免放大后糊成马赛克。 */
    public static final int HEIGHT = 256;
    public static final int ASPECT = 10;

    private static Font baseFont;
    private static boolean fontTried;

    private BjProjectorPainter() {
    }

    /** 用模组自带钟齐志莽行书渲染一行纯黑中文，透明底、垂直居中。 */
    public static BufferedImage paint(String text) {
        final int width = HEIGHT * ASPECT;
        final BufferedImage image = new BufferedImage(width, HEIGHT, BufferedImage.TYPE_INT_ARGB);
        final java.awt.Graphics2D g = image.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            final Font font = baseFont();
            // 字高占贴图 1/2（原 1/4）：渲染几何等比缩小一半后视觉尺寸不变，
            // 但文字源像素翻倍，放大投影时明显更清晰、马赛克更轻。
            final int fontSize = HEIGHT / 2;
            final Font sized = font.deriveFont(Font.PLAIN, (float) fontSize);
            g.setFont(sized);
            g.setColor(new java.awt.Color(0x000000));

            final java.awt.font.FontRenderContext ctx = g.getFontRenderContext();
            final int textWidth = (int) Math.ceil(sized.getStringBounds(text, ctx).getWidth());
            // 超出贴图宽度时整体等比缩小字号
            final int available = width - 8;
            final int drawSize = textWidth > available ? Math.max(8, fontSize * available / textWidth) : fontSize;
            g.setFont(font.deriveFont(Font.PLAIN, (float) drawSize));

            final java.awt.font.TextLayout layout = new java.awt.font.TextLayout(text, g.getFont(), ctx);
            final float x = (width - (float) layout.getBounds().getWidth()) / 2F - (float) layout.getBounds().getX();
            final float y = (HEIGHT - (float) layout.getBounds().getHeight()) / 2F - (float) layout.getBounds().getY();
            layout.draw(g, x, y);
        } finally {
            g.dispose();
        }
        return image;
    }

    public static NativeImage toNative(BufferedImage img) {
        return BjSignPainter.toNative(img);
    }

    /** 钟齐志莽行书（OFL 1.1），加载失败回退系统字体，保证不崩。 */
    private static synchronized Font baseFont() {
        if (!fontTried) {
            fontTried = true;
            try (InputStream stream = Minecraft.getInstance().getResourceManager()
                    .getResource(new ResourceLocation(Use.MOD_ID, "font/zhimangxing.ttf")).orElseThrow().open()) {
                baseFont = Font.createFont(Font.TRUETYPE_FONT, stream);
            } catch (Exception e) {
                Use.LOGGER.warn("Unable to load Zhi Mang Xing font, falling back to sans-serif", e);
                baseFont = new Font(Font.SANS_SERIF, Font.PLAIN, 12);
            }
        }
        return baseFont;
    }
}
