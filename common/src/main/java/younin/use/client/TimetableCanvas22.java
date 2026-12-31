package younin.use.client;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * 列车时刻表（北京、22号线）整幅贴图：1024×1024（1×1 方块），纯 AWT 绘制，可离线预览。
 *
 * <p>版式照参考海报重排：白底线路徽章 + 「站名 列车时刻表」+ 粉色双波浪带 + 蓝底
 * 6–22 点 17 行时刻表 + 页脚时间说明与免责声明。横向沿用参考图 873 宽的坐标比例尺
 * （S = 1024/873），纵向按 1:1 方牌压缩重排；粉蓝固定配色，不取线路色。</p>
 *
 * <p>所有文本（站名、终点、线路名、班次）由调用方从 MTR 数据算好后传入，本类不碰 MTR API。</p>
 */
public final class TimetableCanvas22 {

    public static final int WIDTH = 1024;
    public static final int HEIGHT = 1024;

    /** 横向比例尺：参考图 873 宽 → 1024。 */
    private static final float S = WIDTH / 873F;
    /** 波浪纵向振幅系数（1:1 方牌上压缩 22%）。 */
    private static final float WAVE_K = S * 0.78F;
    private static final float BLUE_TOP = 222F;
    private static final float BADGE_TOP = 44F;
    private static final float BADGE_K = S * 0.93F;
    private static final int GRID_TOP = 292;
    private static final int ROWS = 17;
    private static final int ROW_H = 35;
    private static final float FOOT_Y = 920F;
    private static final int FIRST_HOUR = 6;

    private static final Color WHITE = Color.WHITE;
    private static final Color BLUE = new Color(0x2476BF);
    private static final Color PINK = new Color(0xF6C7CD);
    private static final Color LAV = new Color(0xDDDCE2);
    private static final Color NAVY = new Color(0x0C3168);
    private static final Color MIN_NAVY = new Color(0x22324E);
    private static final Color BOX_FILL = new Color(0x2A7AC4);
    private static final Color BOX_LINE = new Color(0xBFD9EE);

    private static Font cnFont, heavyFont;

    private TimetableCanvas22() {
    }

    /**
     * 烘焙一整张 22 号线时刻表贴图。
     *
     * @param stationCn 站名中文（原样显示，不追加「站」）
     * @param stationEn 站名英文
     * @param destCn    终点中文
     * @param destEn    终点英文
     * @param line      线路信息（号/后缀/拉丁/颜色；本版式配色固定，仅取文本）
     * @param minutes   每小时分钟，索引 0→6点 ... 16→22点
     */
    public static BufferedImage render(String stationCn, String stationEn, String destCn, String destEn,
                                       TimetableCanvas.LineInfo line, List<List<String>> minutes) {
        final BufferedImage img = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        final Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        g.setColor(WHITE);
        g.fillRect(0, 0, WIDTH, HEIGHT);

        drawBackgroundWaves(g);
        drawBadge(g, line);
        drawTitles(g, stationCn, stationEn);
        drawDirection(g, destCn, destEn);
        drawGrid(g, minutes);
        drawFooter(g);

        g.dispose();
        return img;
    }

    // ── 背景：蓝底主体 + 粉色双波浪 ─────────────────────────────

    private static void drawBackgroundWaves(Graphics2D g) {
        final float[][] blueTop = {
                {0, 233}, {50, 241}, {100, 241}, {150, 235}, {200, 224},
                {250, 214}, {300, 207}, {350, 203}, {400, 202}, {873, 202}
        };
        final List<float[]> blue = catmull(blueTop);
        blue.add(new float[]{873, 2100});
        blue.add(new float[]{0, 2100});
        fillPoly(g, blue, BLUE);

        final List<float[]> ribbonA = new ArrayList<>(catmull(new float[][]{
                {0, 190}, {50, 185}, {100, 176}, {150, 175}, {178, 174}
        }));
        ribbonA.addAll(catmull(new float[][]{
                {178, 176}, {150, 184}, {100, 200}, {50, 208}, {0, 210}
        }));
        fillPoly(g, ribbonA, PINK);

        final List<float[]> ribbonB = new ArrayList<>(catmull(new float[][]{
                {0, 220}, {50, 220}, {100, 210}, {150, 193}, {200, 177},
                {250, 172}, {300, 172}, {873, 172}
        }));
        ribbonB.addAll(catmull(new float[][]{
                {873, 193}, {300, 194}, {250, 198}, {200, 207},
                {150, 221}, {100, 231}, {50, 234}, {0, 227}
        }));
        fillPoly(g, ribbonB, PINK);
    }

    // ── 徽章、标题、方向 ───────────────────────────────────────

    private static void drawBadge(Graphics2D g, TimetableCanvas.LineInfo line) {
        final float bx0 = fx(83F);
        final float bx1 = fx(281F);
        final float bh = 99F * BADGE_K;
        g.setColor(PINK);
        g.fill(new RoundRectangle2D.Float(bx0, BADGE_TOP, bx1 - bx0, bh, 16F, 16F));

        final boolean numbered = line != null && line.number() != null && !line.number().isEmpty();
        final String badgeCn = line == null ? "22号线"
                : (numbered ? line.number() + (line.name() == null ? "" : line.name()) : line.name());
        final String badgeEn = line == null ? "Line 22" : line.latin();
        final float cx = (bx0 + bx1) / 2F;
        final float maxW = bx1 - bx0 - 36F;

        // 与北京款时刻表徽章一致：「X号线」整段同一字号、整体水平居中，「Line X」在下方同样居中。
        // 不再用参考海报里「大数字 + 右上小号线」的版式（字号不一、两者的居中位置也不一致）。
        final float mainInk = 40F;
        final float enInk = 16F;
        final float gap = 14F;
        final float top = BADGE_TOP + (bh - (mainInk + gap + enInk)) / 2F;
        final float mainBaseline = top + mainInk;
        final float enBaseline = mainBaseline + gap + enInk;

        g.setColor(NAVY);
        if (badgeCn != null && !badgeCn.isEmpty()) {
            final Font fMain = fitWidth(g, inkFont(cnFont(), "号", mainInk), badgeCn, maxW, 14F);
            g.setFont(fMain);
            g.drawString(badgeCn, cx - g.getFontMetrics(fMain).stringWidth(badgeCn) / 2F, mainBaseline);
        }
        if (badgeEn != null && !badgeEn.isEmpty()) {
            final Font fEn = fitWidth(g, inkFont(cnFont(), "L", enInk), badgeEn, maxW, 8F);
            g.setFont(fEn);
            g.drawString(badgeEn, cx - g.getFontMetrics(fEn).stringWidth(badgeEn) / 2F, enBaseline);
        }
    }

    private static void drawTitles(Graphics2D g, String stationCn, String stationEn) {
        final String station = stationCn == null ? "" : stationCn.trim();
        final String title = "列车时刻表";
        final Font heavy = heavyFont();
        final float x0 = fx(416F);
        final float titleGap = 22F;
        final float maxWidth = 948F - x0;

        // 站名与「列车时刻表」同一字号、同一基线，整体垂直居中一致（与北京款整行标题同风格）；
        // 站名较长时两者一起逐级缩字号，保证不越过右边界。
        Font fTitle = inkFont(heavy, "国", 40F);
        float total = g.getFontMetrics(fTitle).stringWidth(station) + titleGap
                + g.getFontMetrics(fTitle).stringWidth(title);
        while (fTitle.getSize2D() > 16F && total > maxWidth) {
            fTitle = heavy.deriveFont(Math.max(16F, fTitle.getSize2D() - 1F));
            total = g.getFontMetrics(fTitle).stringWidth(station) + titleGap
                    + g.getFontMetrics(fTitle).stringWidth(title);
        }
        g.setColor(NAVY);
        g.setFont(fTitle);
        final float baseline = 118F;
        g.drawString(station, x0, baseline);
        g.drawString(title, x0 + g.getFontMetrics(fTitle).stringWidth(station) + titleGap, baseline);

        final String subtitle = (stationEn == null || stationEn.trim().isEmpty() ? "" : stationEn.trim() + " ") + "Timetable";
        final Font fSub = fitWidth(g, inkFont(cnFont(), "H", 18F * S * 0.76F), subtitle, 948F - fx(457F), 9F);
        g.setFont(fSub);
        g.drawString(subtitle, fx(457F), 147F);
    }

    private static void drawDirection(Graphics2D g, String destCn, String destEn) {
        final String dirCn = destCn == null || destCn.trim().isEmpty() ? "" : "开往" + destCn.trim() + "方向";
        final String dirEn = destEn == null || destEn.trim().isEmpty() ? "" : "To " + destEn.trim();
        float x = fx(150F);
        if (!dirCn.isEmpty()) {
            Font f = fitWidth(g, inkFont(heavyFont(), "开", 34F * S * 0.80F), dirCn, 520F, 14F);
            g.setFont(f);
            drawSlanted(g, dirCn, f, x, 279F, 0.18F, WHITE);
            x += g.getFontMetrics(f).stringWidth(dirCn) + 22F;
        }
        if (!dirEn.isEmpty()) {
            Font f = fitWidth(g, inkFont(cnFont(), "H", 18F * S * 0.80F), dirEn, 970F - x, 9F);
            g.setFont(f);
            drawSlanted(g, dirEn, f, x, 279F, 0.18F, WHITE);
        }
    }

    // ── 时刻表 ─────────────────────────────────────────────────

    private static void drawGrid(Graphics2D g, List<List<String>> minutes) {
        final int gx0 = Math.round(fx(84F));
        final int gx1 = Math.round(fx(820F));
        final int ghx1 = Math.round(fx(119F));
        final int gy1 = GRID_TOP + ROWS * ROW_H;

        final Graphics2D tg = (Graphics2D) g.create();
        tg.setClip(new RoundRectangle2D.Float(gx0, GRID_TOP, gx1 - gx0, gy1 - GRID_TOP, 20F, 20F));
        for (int i = 0; i < ROWS; i++) {
            final int y = GRID_TOP + i * ROW_H;
            tg.setColor((i & 1) == 0 ? LAV : WHITE);
            tg.fillRect(gx0, y, gx1 - gx0, ROW_H);
            tg.setColor(PINK);
            tg.fillRect(gx0, y, ghx1 - gx0, ROW_H);
        }
        tg.dispose();

        final Font fNum = inkFont(cnFont(), "0", 15F);
        final float centerX = (gx0 + ghx1) / 2F;
        for (int i = 0; i < ROWS; i++) {
            final float baseline = GRID_TOP + i * ROW_H + ROW_H / 2F + 5.5F;
            g.setFont(fNum);
            g.setColor(NAVY);
            final String hour = Integer.toString(FIRST_HOUR + i);
            g.drawString(hour, centerX - g.getFontMetrics(fNum).stringWidth(hour) / 2F, baseline);

            g.setColor(MIN_NAVY);
            final List<String> row = minutes != null && i < minutes.size() ? minutes.get(i) : null;
            if (row != null) {
                for (int j = 0; j < row.size(); j++) {
                    g.drawString(row.get(j), fx(137F) + j * 75F, baseline);
                }
            }
        }
    }

    // ── 页脚 ───────────────────────────────────────────────────

    private static void drawFooter(Graphics2D g) {
        final Font fLeg = inkFont(cnFont(), "时", 24F * S * 0.82F);
        final Font fNote = inkFont(cnFont(), "N", 17F * S * 0.78F);
        final Font fDiscCn = inkFont(cnFont(), "列", 14F * S * 0.80F);
        Font fDiscEn = inkFont(cnFont(), "T", 13F * S * 0.78F);

        g.setColor(WHITE);
        g.setFont(fLeg);
        final String label = "时间说明：";
        g.drawString(label, fx(85F), FOOT_Y);

        final int boxW = Math.round(39F * S);
        final int boxH = 34;
        final int boxTop = Math.round(FOOT_Y - boxH + 7F);
        final int bx = Math.round(fx(85F) + g.getFontMetrics(fLeg).stringWidth(label) + 12F);

        g.setColor(PINK);
        g.fillRect(bx, boxTop, boxW, boxH);
        final Font fSix = inkFont(cnFont(), "6", 20F * S * 0.80F);
        g.setColor(NAVY);
        g.setFont(fSix);
        g.drawString("6", bx + boxW / 2F - g.getFontMetrics(fSix).stringWidth("6") / 2F, FOOT_Y - 3F);

        final int bx2 = bx + boxW;
        g.setColor(BOX_FILL);
        g.fillRect(bx2, boxTop, boxW, boxH);
        g.setColor(BOX_LINE);
        g.setStroke(new BasicStroke(2F));
        g.drawRect(bx2 + 1, boxTop + 1, boxW - 2, boxH - 2);
        final Font fZeroSeven = inkFont(cnFont(), "0", 18F * S * 0.80F);
        g.setColor(WHITE);
        g.setFont(fZeroSeven);
        g.drawString("07", bx2 + boxW / 2F - g.getFontMetrics(fZeroSeven).stringWidth("07") / 2F, FOOT_Y - 4F);

        g.setFont(fLeg);
        g.drawString("表示6点07分", bx2 + boxW + 14F, FOOT_Y);

        g.setFont(fNote);
        g.drawString("Note:", fx(85F), FOOT_Y + 24F);
        g.drawString("means 06:07", bx2 + boxW + 14F, FOOT_Y + 24F);

        g.setFont(fDiscCn);
        g.drawString("列车时刻表仅供参考，如遇特殊情况，列车运行时间将有所调整，注意车站广播提示。", fx(85F), FOOT_Y + 52F);

        final String en1 = "This train schedule is for reference only. In case of special circumstances, the train schedule will be adjusted.";
        final float maxEnWidth = fx(820F) - fx(85F);
        while (fDiscEn.getSize2D() > 8F && g.getFontMetrics(fDiscEn).stringWidth(en1) > maxEnWidth) {
            fDiscEn = fDiscEn.deriveFont(Math.max(8F, fDiscEn.getSize2D() - 0.5F));
        }
        g.setFont(fDiscEn);
        g.drawString(en1, fx(85F), FOOT_Y + 73F);
        g.drawString("Please pay attention to the station announcement.", fx(85F), FOOT_Y + 93F);
    }

    // ── 几何与字体工具 ─────────────────────────────────────────

    private static float fx(float x) {
        return x * S;
    }

    private static float fy(float y) {
        return (y - 202F) * WAVE_K + BLUE_TOP;
    }

    private static void fillPoly(Graphics2D g, List<float[]> pts, Color color) {
        final Path2D.Float path = new Path2D.Float();
        for (int i = 0; i < pts.size(); i++) {
            final float x = fx(pts.get(i)[0]);
            final float y = fy(pts.get(i)[1]);
            if (i == 0) {
                path.moveTo(x, y);
            } else {
                path.lineTo(x, y);
            }
        }
        path.closePath();
        g.setColor(color);
        g.fill(path);
    }

    private static List<float[]> catmull(float[][] points) {
        final List<float[]> pts = new ArrayList<>();
        pts.add(points[0]);
        for (final float[] p : points) {
            pts.add(p);
        }
        pts.add(points[points.length - 1]);
        final List<float[]> out = new ArrayList<>();
        for (int i = 1; i < pts.size() - 2; i++) {
            final float[] p0 = pts.get(i - 1);
            final float[] p1 = pts.get(i);
            final float[] p2 = pts.get(i + 1);
            final float[] p3 = pts.get(i + 2);
            for (int t = 0; t < 24; t++) {
                final float tt = t / 24F;
                final float t2 = tt * tt;
                final float t3 = t2 * tt;
                final float x = 0.5F * ((2F * p1[0]) + (-p0[0] + p2[0]) * tt
                        + (2F * p0[0] - 5F * p1[0] + 4F * p2[0] - p3[0]) * t2
                        + (-p0[0] + 3F * p1[0] - 3F * p2[0] + p3[0]) * t3);
                final float y = 0.5F * ((2F * p1[1]) + (-p0[1] + p2[1]) * tt
                        + (2F * p0[1] - 5F * p1[1] + 4F * p2[1] - p3[1]) * t2
                        + (-p0[1] + 3F * p1[1] - 3F * p2[1] + p3[1]) * t3);
                out.add(new float[]{x, y});
            }
        }
        out.add(points[points.length - 1]);
        return out;
    }

    /** 右倾斜体：把基线以上的点整体向右错切（与参考海报的方向标题一致）。 */
    private static void drawSlanted(Graphics2D g, String text, Font font, float x, float baseline,
                                    float shear, Color color) {
        final Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.translate(x, baseline);
        g2.transform(new AffineTransform(1, 0, -shear, 1, 0, 0));
        g2.setColor(color);
        g2.setFont(font);
        g2.drawString(text, 0F, 0F);
        g2.dispose();
    }

    /** 按样本字形的墨迹高度反解字号（对应预览脚本里按 bbox 高度取字号的做法）。 */
    private static Font inkFont(Font base, String sample, float targetInkHeight) {
        float lo = 4F, hi = 260F;
        for (int i = 0; i < 28; i++) {
            final float mid = (lo + hi) / 2F;
            if (inkHeight(base.deriveFont(mid), sample) < targetInkHeight) {
                lo = mid;
            } else {
                hi = mid;
            }
        }
        return base.deriveFont((lo + hi) / 2F);
    }

    private static float inkHeight(Font f, String sample) {
        final FontRenderContext frc = new FontRenderContext(null, true, true);
        return (float) f.createGlyphVector(frc, sample).getVisualBounds().getHeight();
    }

    /** 超宽时逐级缩字号，不小于 minSize。 */
    private static Font fitWidth(Graphics2D g, Font base, String text, float maxWidth, float minSize) {
        if (text == null || text.isEmpty()) {
            return base;
        }
        Font f = base;
        while (f.getSize2D() > minSize && g.getFontMetrics(f).stringWidth(text) > maxWidth) {
            f = base.deriveFont(Math.max(minSize, f.getSize2D() - 1F));
        }
        return f;
    }

    private static Font cnFont() {
        if (cnFont == null) {
            final Font f = loadFontOrNull("font/dengxian.ttf");
            cnFont = f != null ? f : new Font(Font.SANS_SERIF, Font.PLAIN, 12);
        }
        return cnFont;
    }

    private static Font heavyFont() {
        if (heavyFont == null) {
            final Font f = loadFontOrNull("font/hywenhei-85w.ttf");
            heavyFont = f != null ? f : cnFont();
        }
        return heavyFont;
    }

    private static Font loadFontOrNull(String path) {
        try (InputStream in = net.minecraft.client.Minecraft.getInstance().getResourceManager()
                .getResource(new net.minecraft.resources.ResourceLocation("use", path)).orElseThrow().open()) {
            return Font.createFont(Font.TRUETYPE_FONT, in);
        } catch (Exception e) {
            return null;
        }
    }
}
