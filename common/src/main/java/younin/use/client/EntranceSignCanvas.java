package younin.use.client;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.font.GlyphVector;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 出入口站牌（北京）贴图绘制器：1536×1536 正方形，纯 AWT，可离线预览与像素比对。
 *
 * <p>版式照参考图（1935 基准按 1536/1935 等比换算）：</p>
 * <ul>
 *   <li>顶部深蓝(#2E54A1)色块高 470：白色北京地铁徽标 + 站名（中文大字 + 英文小字），
 *       徽标与站名文字块作为一个整体水平居中；</li>
 *   <li>其下为线路色带（每条高 99，按线路数量向下排列），带内白字「中文名  英文名」居中；</li>
 *   <li>白底区域下方居中的黑色圆角方框（704 见方、线宽 10、圆角 105），框内大号黑色出口编号
 *       （单个/多个字母数字，自动缩放居中）。</li>
 * </ul>
 */
public final class EntranceSignCanvas {

    public static final int SIZE = 1536;

    /** 一条线路：中文名、英文名、线路颜色（0xRRGGBB）。 */
    public record Line(String cn, String en, int color) {
        public Line {
            cn = cn == null ? "" : cn;
            en = en == null ? "" : en;
        }
    }

    // 参考图 1935 基准 → 1536 画布
    private static final float S = SIZE / 1935F;
    private static final int HEADER_H = Math.round(470 * S);
    private static final int BAND_H = Math.round(99 * S);
    private static final int HEADER_BLUE = 0x2E54A1;
    private static final int LOGO_SIZE = Math.round(243 * S);
    private static final int LOGO_GAP = Math.round(59 * S);
    private static final int HEADER_CENTER_Y = Math.round(225 * S);
    private static final int SIDE_MARGIN = 44;
    private static final int NAME_CN_SIZE = 108;
    private static final int NAME_EN_SIZE = 64;
    private static final int NAME_GAP = Math.round(20 * S);
    private static final int BAND_FONT_SIZE = 68;
    private static final int BAND_TEXT_GAP = Math.round(30 * S);
    private static final int BOX_SIZE = Math.round(704 * S);
    private static final int BOX_CENTER_Y = Math.round(1277 * S);
    private static final int BOX_STROKE = Math.round(10 * S);
    private static final int BOX_RADIUS = Math.round(105 * S);
    private static final int EXIT_MAX_H = Math.round(554 * S);
    private static final int EXIT_MAX_W = Math.round(580 * S);
    private static final int EXIT_CENTER_OFFSET = Math.round(-13.5F * S);
    private static final int EXIT_FONT_SIZE = 620;

    private static final Color WHITE = Color.WHITE;
    private static final Color BLACK = Color.BLACK;

    private EntranceSignCanvas() {
    }

    /**
     * 绘制整张出入口站牌。
     *
     * @param stationCn 站名中文
     * @param stationEn 站名英文（可空）
     * @param lines     线路列表（按显示顺序，至少一条；为空时画占位）
     * @param exit      出口编号（字母/数字，如 "A"；为空则显示 "A"）
     * @param logo      白色北京地铁徽标（透明底，任意分辨率）
     */
    public static BufferedImage render(String stationCn, String stationEn, List<Line> lines, String exit, BufferedImage logo) {
        final BufferedImage img = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
        final Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);

        // 白底 + 顶部深蓝块
        g.setColor(WHITE);
        g.fillRect(0, 0, SIZE, SIZE);
        g.setColor(new Color(HEADER_BLUE));
        g.fillRect(0, 0, SIZE, HEADER_H);

        drawHeader(g, stationCn, stationEn, logo);
        drawBands(g, lines);
        drawExit(g, exit);

        g.dispose();
        return img;
    }

    /** 未检测到 MTR 车站数据时的占位牌面（仍显示徽标与出口编号，避免方块隐形）。 */
    public static BufferedImage renderPlaceholder(String exit, BufferedImage logo) {
        return render("未检测到车站", "No Station Detected", Collections.emptyList(), exit, logo);
    }

    // ───────────────────────────── 顶部：徽标 + 站名 ─────────────────────────────

    private static void drawHeader(Graphics2D g, String stationCn, String stationEn, BufferedImage logo) {
        final FontRenderContext frc = g.getFontRenderContext();
        final String cn = stationCn == null ? "" : stationCn;
        final String en = stationEn == null ? "" : stationEn;

        float cnSize = NAME_CN_SIZE;
        float enSize = NAME_EN_SIZE;
        float gap = NAME_GAP;

        // 先把文字块按当前字号量出来，超宽则等比缩字号，保证「徽标 + 站名」整体不越界
        Box cnBox = measure(frc, cn, font().deriveFont(Font.PLAIN, cnSize));
        Box enBox = measure(frc, en, font().deriveFont(Font.PLAIN, enSize));
        float textW = Math.max(cnBox.width, enBox.width);
        final float maxGroupW = SIZE - SIDE_MARGIN * 2;
        final float availTextW = maxGroupW - LOGO_SIZE - LOGO_GAP;
        if (textW > availTextW && textW > 0) {
            final float scale = availTextW / textW;
            cnSize *= scale;
            enSize *= scale;
            gap *= scale;
            cnBox = measure(frc, cn, font().deriveFont(Font.PLAIN, cnSize));
            enBox = measure(frc, en, font().deriveFont(Font.PLAIN, enSize));
            textW = Math.max(cnBox.width, enBox.width);
        }

        final float blockH = cnBox.height + (enBox.height > 0 ? gap + enBox.height : 0F);
        final float groupW = LOGO_SIZE + (textW > 0 ? LOGO_GAP + textW : 0F);
        final float groupLeft = (SIZE - groupW) / 2F;

        if (logo != null) {
            g.drawImage(logo, Math.round(groupLeft), HEADER_CENTER_Y - LOGO_SIZE / 2,
                    LOGO_SIZE, LOGO_SIZE, null);
        }

        final float textLeft = groupLeft + LOGO_SIZE + LOGO_GAP;
        float y = HEADER_CENTER_Y - blockH / 2F;
        if (cnBox.height > 0) {
            drawInk(g, cnBox, textLeft, y, WHITE);
            y += cnBox.height + gap;
        }
        if (enBox.height > 0) {
            drawInk(g, enBox, textLeft, y, WHITE);
        }
    }

    // ───────────────────────────── 线路色带 ─────────────────────────────

    private static void drawBands(Graphics2D g, List<Line> lines) {
        if (lines == null || lines.isEmpty()) {
            return;
        }
        final FontRenderContext frc = g.getFontRenderContext();
        // 线路很多时压缩色带高度，避免盖住出口方框
        final int boxTop = BOX_CENTER_Y - BOX_SIZE / 2;
        final int maxBottom = boxTop - 10;
        final int n = lines.size();
        int bandH = BAND_H;
        if (HEADER_H + n * bandH > maxBottom) {
            bandH = Math.max(28, (maxBottom - HEADER_H) / n);
        }
        final float fontScale = Math.min(1F, bandH / (float) BAND_H);

        for (int i = 0; i < n; i++) {
            final Line line = lines.get(i);
            final int y0 = HEADER_H + i * bandH;
            g.setColor(new Color(line.color() & 0xFFFFFF));
            g.fillRect(0, y0, SIZE, bandH);

            final float size = BAND_FONT_SIZE * fontScale;
            final Font f = font().deriveFont(Font.PLAIN, size);
            final Box cnBox = measure(frc, line.cn(), f);
            final Box enBox = measure(frc, line.en(), f);
            final float gap = cnBox.width > 0 && enBox.width > 0 ? BAND_TEXT_GAP * fontScale : 0F;
            final float totalW = cnBox.width + gap + enBox.width;
            final float cy = y0 + bandH / 2F;
            // 两段共用一条基线：取两段墨迹并集的竖直中点对齐色带中心
            final float unionTop = min(cnBox.top, enBox.top);
            final float unionBottom = max(cnBox.bottom, enBox.bottom);
            final float baseline = cy - (unionTop + unionBottom) / 2F;
            float x = (SIZE - totalW) / 2F;
            if (cnBox.width > 0) {
                drawBaseline(g, cnBox, x, baseline, WHITE);
                x += cnBox.width + gap;
            }
            if (enBox.width > 0) {
                drawBaseline(g, enBox, x, baseline, WHITE);
            }
        }
    }

    // ───────────────────────────── 出口字母方框 ─────────────────────────────

    private static void drawExit(Graphics2D g, String exit) {
        final String text = exit == null || exit.isEmpty() ? "A" : exit;
        final int cx = SIZE / 2;
        final int cy = BOX_CENTER_Y;
        final int half = BOX_SIZE / 2;

        // 外黑内白的圆角方框
        g.setColor(BLACK);
        g.fill(new RoundRectangle2D.Float(cx - half, cy - half, BOX_SIZE, BOX_SIZE, BOX_RADIUS * 2F, BOX_RADIUS * 2F));
        final float innerSize = BOX_SIZE - BOX_STROKE * 2F;
        final float innerRadius = Math.max(0, BOX_RADIUS - BOX_STROKE) * 2F;
        g.setColor(WHITE);
        g.fill(new RoundRectangle2D.Float(cx - half + BOX_STROKE, cy - half + BOX_STROKE, innerSize, innerSize, innerRadius, innerRadius));

        // 出口编号：无衬线粗体 + 描边加粗（参考图字形比普通粗体更厚），按墨迹框缩放到框内
        final FontRenderContext frc = g.getFontRenderContext();
        Font f = new Font(Font.SANS_SERIF, Font.BOLD, EXIT_FONT_SIZE);
        final GlyphVector probe = f.createGlyphVector(frc, text);
        final Rectangle2D pb = probe.getPixelBounds(frc, 0, 0);
        if (pb.getWidth() > 0 && pb.getHeight() > 0) {
            final float stroke = Math.max(2F, EXIT_MAX_H * 0.055F);
            final float scale = Math.min((EXIT_MAX_H - stroke) / (float) pb.getHeight(),
                    (EXIT_MAX_W - stroke) / (float) pb.getWidth());
            f = f.deriveFont(EXIT_FONT_SIZE * scale);
            final GlyphVector gv = f.createGlyphVector(frc, text);
            final Rectangle2D b = gv.getPixelBounds(frc, 0, 0);
            // 参考图字母比默认无衬线粗体更宽：最多横向放宽 12%，并保持总宽不超上限
            final float targetW = Math.min(EXIT_MAX_W - stroke, (float) b.getWidth() * 1.12F);
            final float sx = targetW / (float) b.getWidth();
            final java.awt.geom.AffineTransform at = new java.awt.geom.AffineTransform();
            at.translate(cx, cy + EXIT_CENTER_OFFSET);
            at.scale(sx, 1);
            at.translate(-(b.getX() + b.getWidth() / 2), -(b.getY() + b.getHeight() / 2));
            final java.awt.Shape shape = at.createTransformedShape(gv.getOutline(0, 0));
            g.setColor(BLACK);
            g.fill(shape);
            g.setStroke(new java.awt.BasicStroke(stroke, java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
            g.draw(shape);
        }
    }

    // ───────────────────────────── 文本量测与绘制 ─────────────────────────────

    /** 一段文字在字体下的墨迹框（相对绘制原点 (0,0)）。 */
    private static final class Box {
        final GlyphVector gv;
        final float left;
        final float top;
        final float width;
        final float height;
        final float bottom;

        Box(GlyphVector gv, Rectangle2D b) {
            this.gv = gv;
            this.left = (float) b.getX();
            this.top = (float) b.getY();
            this.width = (float) b.getWidth();
            this.height = (float) b.getHeight();
            this.bottom = (float) (b.getY() + b.getHeight());
        }
    }

    private static Box measure(FontRenderContext frc, String text, Font f) {
        if (text == null || text.isEmpty()) {
            return new Box(null, new Rectangle2D.Float(0, 0, 0, 0));
        }
        final GlyphVector gv = f.createGlyphVector(frc, text);
        return new Box(gv, gv.getPixelBounds(frc, 0, 0));
    }

    /** 把墨迹框左上角放到 (x, top)，颜色统一。 */
    private static void drawInk(Graphics2D g, Box box, float x, float top, Color color) {
        if (box.gv == null) {
            return;
        }
        g.setColor(color);
        g.drawGlyphVector(box.gv, x - box.left, top - box.top);
    }

    /** 按基线绘制（水平位置以墨迹左缘为准）。 */
    private static void drawBaseline(Graphics2D g, Box box, float left, float baselineY, Color color) {
        if (box.gv == null) {
            return;
        }
        g.setColor(color);
        g.drawGlyphVector(box.gv, left - box.left, baselineY);
    }

    private static float min(float a, float b) {
        return a == 0 ? b : b == 0 ? a : Math.min(a, b);
    }

    private static float max(float a, float b) {
        return a == 0 ? b : b == 0 ? a : Math.max(a, b);
    }

    // ───────────────────────────── 字体 ─────────────────────────────

    private static Font font;

    private static Font font() {
        if (font == null) {
            font = loadFont();
        }
        return font;
    }

    private static Font loadFont() {
        try {
            final String override = System.getProperty("use.font.path");
            try (java.io.InputStream in = override != null ? new java.io.FileInputStream(override)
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
