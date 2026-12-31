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
import java.util.Collections;
import java.util.List;

/**
 * 站名牌（北京、22号线）贴图：1536×1024（1.5:1），整体圆角（半径 100，角外透明），白底黑字。
 *
 * <p>版式照搬天津地铁「站名牌（天津）」（RouteMapGenerator.generateStationNameSignTianjin）：
 * 站名双语两行（中文大字 + 英文小字）整体居中于牌面上半部；线路色条 y 0.672..0.719H
 * （多线路等分高度）；下方「下一站 XXX / Next Station XXX」或「终点站 / Terminal Station」
 * 双语两行；dengxian 抗锯齿绘制，超宽自动缩字号。</p>
 */
public final class StationNameCanvas {
    public static final int W = 1536;
    public static final int H = 1024;
    private static final int RADIUS = 100;
    private static final float PAD = 0.05F * H;
    private static final int STRIP_TOP = Math.round(H * 0.672F);
    private static final int STRIP_BOTTOM = Math.round(H * 0.719F);
    /** 站名双语块（中英两行）整体垂直中心。 */
    private static final int STATION_CENTER_Y = Math.round(H * 0.388F);
    private static final int NAME_CN_SIZE = Math.round(H * 0.25F);
    private static final int NAME_EN_SIZE = Math.round(H * 0.07F);
    private static final int STATION_GAP = Math.round(H * 0.043F);
    /** 下一站 / 终点站说明块（中英两行）整体垂直中心。 */
    private static final int SUB_CENTER_Y = Math.round(H * 0.847F);
    private static final int SUB_CN_SIZE = Math.round(H * 0.125F);
    private static final int SUB_EN_SIZE = Math.round(H * 0.064F);
    private static final int SUB_GAP = Math.round(H * 0.008F);

    private static Font font;

    private StationNameCanvas() {
    }

    /**
     * @param stationCn 站名中文
     * @param stationEn 站名英文（空串则不画英文行）
     * @param subCn     「下一站 XXX」/「终点站」中文
     * @param subEn     「Next Station XXX」/「Terminal Station」英文（空串则不画）
     * @param colors    线路色条颜色列表（RGB，不含 alpha），按顺序等分色条高度
     */
    public static BufferedImage render(String stationCn, String stationEn, String subCn, String subEn, List<Integer> colors) {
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

        drawBlock(g, stationCn, NAME_CN_SIZE, stationEn, NAME_EN_SIZE, STATION_GAP, STATION_CENTER_Y);
        drawBlock(g, subCn, SUB_CN_SIZE, subEn, SUB_EN_SIZE, SUB_GAP, SUB_CENTER_Y);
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

    /** 未选站台时的占位牌面（中英双语）。 */
    public static BufferedImage renderPlaceholder() {
        return render("未选择站台", "No platform selected",
                "用刷子右键选择站台", "Right-click with a brush to select",
                Collections.emptyList());
    }

    /** 垂直居中地画一组双语行：中文大字在上、英文小字在下（英文为空则只画中文）。 */
    private static void drawBlock(Graphics2D g, String cn, int cnSize, String en, int enSize, int gap, int centerY) {
        final Line top = layout(g, cn, cnSize, W - PAD * 2);
        final Line bottom = layout(g, en, enSize, W - PAD * 2);
        final int total = (top == null ? 0 : top.height)
                + (bottom == null ? 0 : (top == null ? 0 : gap) + bottom.height);
        float y = centerY - total / 2F;
        if (top != null) {
            top.draw(g, W / 2F, y);
            y += top.height + gap;
        }
        if (bottom != null) {
            bottom.draw(g, W / 2F, y);
        }
    }

    private static Line layout(Graphics2D g, String text, int baseSize, float maxW) {
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        final FontRenderContext frc = g.getFontRenderContext();
        GlyphVector gv = font().deriveFont(Font.PLAIN, (float) baseSize).createGlyphVector(frc, text);
        Rectangle2D bounds = gv.getPixelBounds(frc, 0, 0);
        if (bounds.getWidth() > maxW) {
            final float size = (float) (baseSize * maxW / bounds.getWidth());
            gv = font().deriveFont(Font.PLAIN, Math.max(12F, size)).createGlyphVector(frc, text);
            bounds = gv.getPixelBounds(frc, 0, 0);
        }
        return new Line(gv, bounds);
    }

    private static final class Line {
        final GlyphVector gv;
        final Rectangle2D bounds;
        final int height;

        Line(GlyphVector gv, Rectangle2D bounds) {
            this.gv = gv;
            this.bounds = bounds;
            this.height = (int) Math.ceil(bounds.getHeight());
        }

        void draw(Graphics2D g, float cx, float top) {
            g.setColor(Color.BLACK);
            g.drawGlyphVector(gv,
                    cx - (float) (bounds.getX() + bounds.getWidth() / 2),
                    top - (float) bounds.getY());
        }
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
