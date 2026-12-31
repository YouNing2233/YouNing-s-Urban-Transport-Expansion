package younin.use.client;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.font.GlyphVector;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.List;

/**
 * 站名牌（北京、22号线）贴图：1536×1024（1.5:1），整体圆角（半径 100，角外透明），白底黑字。
 *
 * <p>版式照搬天津地铁「站名牌（天津）」（128 高基准按比例放大到 1024 高）：
 * 站名 0.25H 居中于 0.336H；线路色条 y 0.672..0.719H（多线路等分高度）；
 * 下一站/终点站 0.125H 底对齐 0.953H；dengxian 抗锯齿绘制。</p>
 */
public final class StationNameCanvas {
    public static final int W = 1536;
    public static final int H = 1024;
    private static final int RADIUS = 100;
    private static final float PAD = 0.05F * H;
    private static final int STRIP_TOP = Math.round(H * 0.672F);
    private static final int STRIP_BOTTOM = Math.round(H * 0.719F);
    private static final int NAME_CENTER_Y = Math.round(H * 0.336F);
    private static final int NAME_SIZE = Math.round(H * 0.25F);
    private static final int SUB_BOTTOM = Math.round(H * 0.953F);
    private static final int SUB_SIZE = Math.round(H * 0.125F);

    private static Font font;

    private StationNameCanvas() {
    }

    /**
     * @param station 站名（中文）
     * @param sub     「下一站 XXX」或「终点站」
     * @param colors  线路色条颜色列表（RGB，不含 alpha），按顺序等分色条高度
     */
    public static BufferedImage render(String station, String sub, List<Integer> colors) {
        final BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
        final Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, W, H);

        if (colors != null && !colors.isEmpty()) {
            final int n = colors.size();
            for (int i = 0; i < n; i++) {
                final int y1 = STRIP_TOP + (STRIP_BOTTOM - STRIP_TOP) * i / n;
                final int y2 = STRIP_TOP + (STRIP_BOTTOM - STRIP_TOP) * (i + 1) / n;
                g.setColor(new Color(colors.get(i) & 0xFFFFFF));
                g.fillRect(0, y1, W, Math.max(1, y2 - y1));
            }
        }

        drawCentered(g, station, W / 2F, NAME_CENTER_Y, NAME_SIZE, W - PAD * 2, true);
        drawCentered(g, sub, W / 2F, SUB_BOTTOM, SUB_SIZE, W - PAD * 2, false);
        g.dispose();

        // 整牌圆角：抗锯齿圆角 mask 用 DstIn 裁到内容 alpha
        final BufferedImage mask = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
        final Graphics2D mg = mask.createGraphics();
        mg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        mg.setColor(Color.WHITE);
        mg.fill(new RoundRectangle2D.Float(0, 0, W, H, RADIUS * 2F, RADIUS * 2F));
        mg.dispose();
        final Graphics2D ag = img.createGraphics();
        ag.setComposite(AlphaComposite.DstIn);
        ag.drawImage(mask, 0, 0, null);
        ag.dispose();
        return img;
    }

    /** 未选站台时的占位牌面。 */
    public static BufferedImage renderPlaceholder() {
        return render("未选择站台", "用刷子右键选择站台", java.util.Collections.emptyList());
    }

    private static void drawCentered(Graphics2D g, String text, float cx, float y, int baseSize, float maxW, boolean centerY) {
        if (text == null || text.isEmpty()) {
            return;
        }
        final FontRenderContext frc = g.getFontRenderContext();
        GlyphVector gv = font().deriveFont(Font.PLAIN, (float) baseSize).createGlyphVector(frc, text);
        Rectangle2D bounds = gv.getPixelBounds(frc, 0, 0);
        if (bounds.getWidth() > maxW) {
            final float size = (float) (baseSize * maxW / bounds.getWidth());
            gv = font().deriveFont(Font.PLAIN, Math.max(16F, size)).createGlyphVector(frc, text);
            bounds = gv.getPixelBounds(frc, 0, 0);
        }
        final float x = cx - (float) (bounds.getX() + bounds.getWidth() / 2);
        final float yy = centerY
                ? y - (float) (bounds.getY() + bounds.getHeight() / 2)
                : y - (float) (bounds.getY() + bounds.getHeight());
        g.setColor(Color.BLACK);
        g.drawGlyphVector(gv, x, yy);
    }

    private static Font font() {
        if (font == null) {
            font = loadFont();
        }
        return font;
    }

    private static Font loadFont() {
        try {
            final String override = System.getProperty("use.font.path");
            try (InputStream in = override != null ? new FileInputStream(override)
                    : net.minecraft.client.Minecraft.getInstance().getResourceManager()
                    .getResource(new net.minecraft.resources.ResourceLocation("use", "font/dengxian.ttf"))
                    .orElseThrow().open()) {
                return Font.createFont(Font.TRUETYPE_FONT, in);
            }
        } catch (Exception e) {
            return new Font(Font.SANS_SERIF, Font.PLAIN, 12);
        }
    }
}
