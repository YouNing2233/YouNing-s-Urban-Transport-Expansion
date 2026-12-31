package younin.use.client;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import younin.use.Use;

import java.awt.BasicStroke;
import java.awt.Font;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.font.FontRenderContext;
import java.awt.font.TextLayout;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.InputStream;

/**
 * 站名投影仪（北京）的文字贴图烘焙器：把中文站名写成黑字透明底。
 *
 * <p>原版用钟齐志莽行书；22 号线版用演示春风楷并沿字形轮廓描边模拟加粗。
 * 文字颜色走 AWT 直接输出黑色（不靠渲染器染色），这样投影仪本体固定纯黑、
 * 不需要自定义颜色逻辑。字体来自模组资源 {@code font/zhimangxing.ttf}、{@code font/chunfengkai.ttf}
 * （均为 SIL OFL 1.1）。</p>
 */
public final class BjProjectorPainter {

    /** 贴图高度（像素）：投影仪贴图宽高比固定 10:1。提高到 256 以避免放大后糊成马赛克。 */
    public static final int HEIGHT = 256;
    public static final int ASPECT = 10;

    /** 22 号线版（演示春风楷）描边加粗的线宽比例（相对朝字号）。 */
    private static final float BOLD_STROKE_RATIO = 0.05F;

    private static Font baseFont;
    private static boolean fontTried;
    private static Font line22Font;
    private static boolean line22FontTried;

    private BjProjectorPainter() {
    }

    /** 原件：用模组自带钟齐志莽行书渲染一行纯黑中文，透明底、垂直居中。 */
    public static BufferedImage paint(String text) {
        return paint(baseFont(), text, 0F);
    }

    /** 22 号线版：用演示春风楷渲染一行纯黑中文，并沿轮廓描边加粗。 */
    public static BufferedImage paint22(String text) {
        return paint(line22Font(), text, BOLD_STROKE_RATIO);
    }

    private static BufferedImage paint(Font font, String text, float boldStrokeRatio) {
        final int width = HEIGHT * ASPECT;
        final BufferedImage image = new BufferedImage(width, HEIGHT, BufferedImage.TYPE_INT_ARGB);
        final java.awt.Graphics2D g = image.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            // 字高占贴图 1/2（原 1/4）：渲染几何等比缩小一半后视觉尺寸不变，
            // 但文字源像素翻倍，放大投影时明显更清晰、马赛克更轻。
            final int fontSize = HEIGHT / 2;
            final Font sized = font.deriveFont(Font.PLAIN, (float) fontSize);
            final FontRenderContext ctx = g.getFontRenderContext();
            final int textWidth = (int) Math.ceil(sized.getStringBounds(text, ctx).getWidth());
            // 超出贴图宽度时整体等比缩小字号
            final int available = width - 8;
            final int drawSize = textWidth > available ? Math.max(8, fontSize * available / textWidth) : fontSize;
            final Font chosen = font.deriveFont(Font.PLAIN, (float) drawSize);
            final TextLayout layout = new TextLayout(text, chosen, ctx);
            final Rectangle2D bounds = layout.getBounds();
            final float x = (width - (float) bounds.getWidth()) / 2F - (float) bounds.getX();
            final float y = (HEIGHT - (float) bounds.getHeight()) / 2F - (float) bounds.getY();
            g.setColor(new java.awt.Color(0x000000));
            if (boldStrokeRatio <= 0F) {
                g.setFont(chosen);
                layout.draw(g, x, y);
            } else {
                // 演示春风楷只有 Regular：填充轮廓后再按比例描一圈，模拟加粗（圆头圆角）
                final Shape outline = layout.getOutline(AffineTransform.getTranslateInstance(x, y));
                final float strokeWidth = Math.max(1.5F, drawSize * boldStrokeRatio);
                g.fill(outline);
                g.setStroke(new BasicStroke(strokeWidth, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(outline);
            }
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

    /** 演示春风楷（SIL OFL 1.1），加载失败回退系统字体，保证不崩。 */
    private static synchronized Font line22Font() {
        if (!line22FontTried) {
            line22FontTried = true;
            try (InputStream stream = Minecraft.getInstance().getResourceManager()
                    .getResource(new ResourceLocation(Use.MOD_ID, "font/chunfengkai.ttf")).orElseThrow().open()) {
                line22Font = Font.createFont(Font.TRUETYPE_FONT, stream);
            } catch (Exception e) {
                Use.LOGGER.warn("Unable to load Slide Chunfeng font, falling back to sans-serif", e);
                line22Font = new Font(Font.SANS_SERIF, Font.PLAIN, 12);
            }
        }
        return line22Font;
    }
}
