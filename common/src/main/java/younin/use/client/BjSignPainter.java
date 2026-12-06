package younin.use.client;

import com.mojang.blaze3d.platform.NativeImage;
import mtr.mappings.Text;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import younin.use.Use;
import younin.use.block.BlockStationNameBj;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/**
 * 北京地铁「站名（出入口）」整幅贴图的烘焙器（AWT，使用模组自带字体）。
 * 与天津版一致：整块牌子只生成一张纹理，每个方块按 1/total 的 UV 切片绘制。
 * 移植自 ZiYueCommentary 的 Tianjin-Metro（MIT）。
 */
public final class BjSignPainter {

    public static final int BLOCK_PX = 256;
    public static final int HEIGHT_PX = 128;

    private BjSignPainter() {
    }

    /** 线路徽标的文案与颜色。 */
    public record Line(String number, String latin, int color) {
    }

    private static Font baseFont() {
        try {
            return Font.createFont(Font.TRUETYPE_FONT, Minecraft.getInstance().getResourceManager()
                    .getResource(new ResourceLocation(Use.MOD_ID, "font/dengxian.ttf"))
                    .orElseThrow().open());
        } catch (Exception e) {
            return new Font(Font.SANS_SERIF, Font.PLAIN, 12);
        }
    }

    public static BufferedImage paint(BlockStationNameBj.Style style, boolean pinyin, int total, String cn, String en, List<Line> lines) {
        final int w = BLOCK_PX * Math.max(1, total);
        final int h = HEIGHT_PX;
        final BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        final Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        final boolean navy = style == BlockStationNameBj.Style.NAVY_CHIPS;
        g.setColor(navy ? new Color(43, 58, 94) : Color.BLACK);
        g.fillRect(0, 0, w, h);
        if (navy) {
            g.setColor(new Color(244, 247, 252));
            g.setStroke(new java.awt.BasicStroke(6F));
            g.drawRect(3, 3, w - 7, h - 7);
        }

        final Font f = baseFont();
        final int logoBox = 92;
        final int logoX = (BLOCK_PX - logoBox) / 2;
        final int logoY = (h - logoBox) / 2;
        drawLogo(g, logoX, logoY, logoBox);

        g.setColor(Color.WHITE);
        final int textX0 = BLOCK_PX;
        final int textW = BLOCK_PX;
        if (cn != null && !cn.isEmpty()) {
            drawFitted(g, f, cn, textX0, 8, textW, pinyin ? 58 : 56);
            drawFitted(g, f.deriveFont(Font.PLAIN, 26F), pinyin ? cn + " Zhan" : en, textX0, 74, textW, 30);
        }

        int x = BLOCK_PX * 2;
        for (final Line line : lines) {
            if (x + BLOCK_PX > w) {
                break;
            }
            drawBadge(g, f, line, x, h);
            x += BLOCK_PX;
        }

        g.dispose();
        return img;
    }

    private static void drawLogo(Graphics2D g, int x, int y, int size) {
        g.setColor(Color.WHITE);
        g.setStroke(new java.awt.BasicStroke(9F));
        g.drawOval(x + 6, y + 6, size - 12, size - 12);
        g.fillRoundRect(x + size / 3, y + size / 4, size / 3, size / 2, 12, 12);
        g.setColor(new Color(0, 0, 0, 255));
        g.fillRect(x + size / 3 + size / 10, y + size / 4 + size / 8, size / 8, size / 4);
    }

    private static void drawBadge(Graphics2D g, Font f, Line line, int blockX, int h) {
        final boolean big = line.number() != null && line.number().length() <= 2;
        final int cy = h / 2;
        g.setColor(Color.WHITE);
        final Font numFont = f.deriveFont(Font.BOLD, big ? 64F : 40F);
        final FontMetrics fm = g.getFontMetrics(numFont);
        final int nx = blockX + (BLOCK_PX - fm.stringWidth(line.number())) / 2;
        g.setFont(numFont);
        g.drawString(line.number(), nx, cy + 6);
        g.setFont(f.deriveFont(Font.PLAIN, 22F));
        final FontMetrics fm2 = g.getFontMetrics();
        g.drawString(line.latin(), blockX + (BLOCK_PX - fm2.stringWidth(line.latin())) / 2, cy + 40);
        g.setColor(new Color(line.color() | 0xFF000000, true));
        g.fillRoundRect(blockX + BLOCK_PX / 6, h - 26, BLOCK_PX * 2 / 3, 14, 7, 7);
    }

    private static void drawFitted(Graphics2D g, Font base, String text, int x, int y, int maxW, int size) {
        Font f = base.deriveFont(Font.BOLD, (float) size);
        while (size > 10 && g.getFontMetrics(f).stringWidth(text) > maxW - 12) {
            size -= 2;
            f = base.deriveFont(Font.BOLD, (float) size);
        }
        g.setFont(f);
        final FontMetrics fm = g.getFontMetrics();
        g.drawString(text, x + (maxW - fm.stringWidth(text)) / 2, y + fm.getAscent());
    }

    /** 把 AWT 图转成 NativeImage（ARGB -> ABGR）。 */
    public static NativeImage toNative(BufferedImage img) {
        final NativeImage nativeImage = new NativeImage(NativeImage.Format.RGBA, img.getWidth(), img.getHeight(), false);
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                final int argb = img.getRGB(x, y);
                nativeImage.setPixelRGBA(x, y, ((argb & 0xFF000000)) | ((argb & 0xFF) << 16) | (argb & 0xFF00) | ((argb >> 16) & 0xFF));
            }
        }
        return nativeImage;
    }
}
