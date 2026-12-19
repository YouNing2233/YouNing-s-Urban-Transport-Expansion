package younin.use.client;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.List;

/**
 * 北京路线牌贴图：严格按美术 HTML（451×946 逐像素绝对定位）复刻。
 *
 * <p>先在设计坐标系 451×946 上绘制，再等比缩放到游戏贴图尺寸。顶栏取 y=0..104，
 * 线路图取 y=104..946；两段各自缩放到牌面的 WIDTH/HEIGHT_TOP 与 WIDTH/HEIGHT_BOTTOM。</p>
 *
 * <p>所有文本由调用方从 MTR 数据算好后传入，本类不碰 MTR API。</p>
 */
public final class RouteSignCanvas {

    /** 美术基准画布。 */
    private static final float BW = 451F, BH = 946F;
    private static final float TOP_H = 104F;
    private static final float DMAP_H = BH - TOP_H;

    /** 游戏贴图：顶栏 1024×233（≈4.4:1），线路图 512×863（≈0.594:1）。 */
    public static final int HEAD_W = 1024;
    public static final int HEAD_H = 233;
    public static final int MAP_W = 512;
    public static final int MAP_H = 863;

    private static final Color NAVY = new Color(0x0F1F50);
    private static final Color EDGE = new Color(0x273662);
    private static final Color CURRENT_RED = new Color(0xF0101D);
    private static final Color PASSED_GRAY = new Color(0x4A4A48);
    private static final Color BLACK = new Color(0x111111);

    private static Font cnFont, enFont;
    private static BufferedImage arrowLeftImg, arrowRightImg, transferImg;

    private RouteSignCanvas() {
    }

    public record LineInfo(String number, String suffix, String latin, int color) {
    }

    /**
     * @param transfersCn    换乘线路显示名（已带「号线」或原样名称，如「1号线」「未命名」）
     * @param transfersEn    换乘线路英文名（可为空）
     * @param transfersColor 换乘线路颜色（RGB，不含 alpha），取自 MTR Route.color，与上面两个列表一一对应
     * @param ellipsis       省略站占位行：线路超过 8 站被截掉的区段，牌面该行只画「……」，不画站名与圆点
     */
    public record Stop(String cn, String en, List<String> transfersCn, List<String> transfersEn,
                       List<Integer> transfersColor, boolean current, boolean ellipsis) {
        public Stop(String cn, String en, List<String> transfersCn, List<String> transfersEn,
                    List<Integer> transfersColor, boolean current) {
            this(cn, en, transfersCn, transfersEn, transfersColor, current, false);
        }
        /** 省略站占位行工厂。 */
        public static Stop omitted() {
            return new Stop("", "", List.of(), List.of(), List.of(), false, true);
        }
    }

    // ── 顶栏 ────────────────────────────────────────────────

    /**
     * @param arrowMask 箭头位掩码：bit0=左、bit1=右；0=无箭头，3=左右双箭头。
     *                  由 MTR 的 ARROW_DIRECTION 状态经刷子右键切换。
     */
    public static BufferedImage header(String destCn, String destEn, LineInfo line, int arrowMask) {
        final BufferedImage img = new BufferedImage(HEAD_W, HEAD_H, BufferedImage.TYPE_INT_RGB);
        final Graphics2D g = img.createGraphics();
        antialias(g);
        g.scale(HEAD_W / BW, HEAD_H / TOP_H);

        g.setColor(NAVY);
        g.fillRect(0, 0, (int) BW, (int) TOP_H);
        g.setColor(EDGE);
        g.fillRect(0, 104, (int) BW, 1);

        final boolean hasLeft = (arrowMask & 0b01) > 0;
        final boolean hasRight = (arrowMask & 0b10) > 0;
        final boolean left = hasLeft; // 左箭头版文字/徽章布局（双箭头时按左版）
        final Color lc = line == null || line.color() == 0 ? new Color(0xB44C29) : new Color(line.color());

        // 白色箭头素材（用户给的 箭头（左）_白色.png / 箭头（右）.png 染白），按位绘制
        if (hasLeft) {
            final BufferedImage leftImg = arrowLeft();
            if (leftImg != null) g.drawImage(leftImg, 12, 19, 74, 61, null);
        }
        if (hasRight) {
            final BufferedImage rightImg = arrowRight();
            if (rightImg != null) g.drawImage(rightImg, (int) BW - 86, 19, 74, 61, null);
        }

        final String cn = "开往 " + stripStation(destCn) + " 站";
        final String en = "To " + (destEn == null ? "" : destEn);
        // 文字起点固定 114：左箭头占 12..86、左版徽章占 345..445、右版徽章占 7..107，
        // 114 起既不压徽章也不压箭头。此前 right 版用 70 会与左侧徽章重叠。
        final float textX = 114F;
        g.setColor(Color.WHITE);
        g.setFont(fitFont(g, cnFont(), 50F, cn, 230F, 30F));
        g.drawString(cn, textX, 48F);
        g.setFont(fitFont(g, enFont(), 22F, en, 160F, 12F));
        g.drawString(en, textX, 83F);

        // 线路徽章 (345,24)-(444,77)，右版镜像到 (7,24)-(106,77)（与参考图一致）；
        // 「往上挪一点」针对的是徽章内文字偏低：中文基线 59→56、英文 73→68（参考图实测）。
        final float bx = left ? 345F : 7F;
        g.setColor(lc);
        g.fill(new RoundRectangle2D.Float(bx, 24, 100, 53, 12, 12));
        g.setColor(Color.WHITE);
        final String badgeCn = line == null ? "XX线" : (line.number().isEmpty() ? line.suffix() : line.number() + line.suffix());
        final String badgeEn = line == null ? "Line XX" : line.latin();
        g.setFont(fitFont(g, cnFont(), 32F, badgeCn, 78F, 16F));
        g.drawString(badgeCn, bx + 13F, 56F);
        g.setFont(fitFont(g, enFont(), 15F, badgeEn, 64F, 9F));
        g.drawString(badgeEn, bx + 26F, 68F);

        g.dispose();
        return img;
    }

    // ── 线路图 ──────────────────────────────────────────────

    public static BufferedImage map(List<Stop> stops, LineInfo line) {
        final BufferedImage img = new BufferedImage(MAP_W, MAP_H, BufferedImage.TYPE_INT_RGB);
        final Graphics2D g = img.createGraphics();
        antialias(g);
        g.scale(MAP_W / BW, MAP_H / DMAP_H); // 设计单位 = 1 贴图像素（纵向）
        g.translate(0, -TOP_H);             // 直接用整图坐标

        g.setColor(Color.WHITE);
        g.fillRect(0, (int) TOP_H, (int) BW, (int) DMAP_H);

        final Color lc = line == null || line.color() == 0 ? new Color(0xE15539) : lighten(line.color());
        final Color dark = line == null || line.color() == 0 ? new Color(0xAB3F2E) : new Color(line.color());
        if (stops == null || stops.isEmpty()) {
            g.dispose();
            return img;
        }

        final int n = stops.size();
        int ci = -1;
        for (int i = 0; i < n; i++) {
            if (stops.get(i).current()) {
                ci = i;
                break;
            }
        }
        if (ci < 0) {
            ci = 3;
        }

        // 站点 Y：HTML 给定圆心 y=200/302/400/503/604/706/809/913，等距 ≈102
        final float[] ys = stationYs(n);
        final float cy = ys[ci];

        // 当前站上方色段：底边斜切，参考图实测左下角到站心 +35.5（原 +31 色段偏短、
        // 与下方灰段断口偏窄），右侧斜边角度不变（0.964）。
        final float redBottom = cy + 35.5F;
        final Area red = new Area(new Rectangle2D.Float(203, 142, 41, redBottom - 142));
        final Path2D redClip = new Path2D.Float();
        redClip.moveTo(203, 142); redClip.lineTo(244, 142);
        redClip.lineTo(244, 142 + (redBottom - 142) * 0.964F); redClip.lineTo(203, redBottom); redClip.closePath();
        red.intersect(new Area(redClip));
        // 左上 1/4 圆角：扣掉 (203,142)-(244,182) 左上角外的部分
        final Area corner = new Area(new Rectangle2D.Float(203, 142, 82, 80));
        corner.intersect(new Area(new Ellipse2D.Float(203, 142, 82, 80)));
        final Area keep = new Area(new Rectangle2D.Float(203, 182, 41, redBottom - 182));
        keep.add(new Area(new Rectangle2D.Float(244, 142, 1, redBottom - 142)));
        keep.add(corner);
        red.intersect(keep);
        g.setPaint(new GradientPaint(203, 142, lc, 244, redBottom, dark));
        g.fill(red);

        // 灰段 x203-244，顶端斜切：参考图实测右端站心 +34.7、左端站心 +51.4（斜边落差 16.7），
        // 与上方色段底边之间留出约 16~21px 的斜向白缝（用户截图强调的断口样式）。
        // 底端固定在牌面下缘 934，长度随当前站位置自适应。
        final float grayTop = cy + 34.7F;
        final float grayBottom = 934F;
        if (grayBottom - grayTop > 12F) {
            final float len = grayBottom - grayTop;
            final Path2D gray = new Path2D.Float();
            gray.moveTo(203, grayTop + 16.7F); gray.lineTo(244, grayTop);
            gray.lineTo(244, grayBottom); gray.lineTo(203 + 41 * 0.49F, grayBottom);
            gray.lineTo(203, grayBottom - len * 0.035F); gray.closePath();
            g.setPaint(new GradientPaint(203, grayTop, new Color(0x5C5C5C), 244, grayBottom, new Color(0x404040)));
            g.fill(gray);
        }

        // 缺口左侧红色双上箭头 ^^（x154-180, y 当前站-21 起）
        drawDoubleChevron(g, 154, cy - 21);

        // 换乘元素改为数据驱动：哪个站有换乘，就在那个站画循环圆标 + 双色箭头 +
        // 紧贴该站的换乘文字。此前双色箭头无条件画在前两站、文字固定挤在左侧中部，
        // 导致「文字不在换乘站旁」且「换乘站没有循环圆标」。
        for (int i = 0; i < n; i++) {
            final Stop stop = stops.get(i);
            final float y = ys[i];
            final boolean passed = y > cy;
            if (stop.ellipsis()) {
                // 省略站占位行：线路被截掉的区段，该行只画六个圆点「……」（参照美术示意图），
                // 不画站点圆点/换乘装饰/站名；已驶过区段（当前站下方）随灰段一起置灰。
                drawEllipsis(g, y, passed);
                continue;
            }
            final boolean hasTransfer = !stop.transfersCn().isEmpty();
            if (stop.current()) {
                drawCurrent(g, stop, y, dark, hasTransfer);
                if (hasTransfer) {
                    drawTransferDecor(g, stop, y, passed, dark);
                }
            } else if (hasTransfer) {
                drawTransferDecor(g, stop, y, passed, dark);
                drawNames(g, stop, y, passed ? PASSED_GRAY : BLACK);
            } else {
                drawPlain(g, stop, y, passed, dark);
            }
        }
        g.dispose();
        return img;
    }

    private static float[] stationYs(int n) {
        final float[] base = {200, 302, 400, 503, 604, 706, 809, 913, 1015, 1117, 1219, 1321};
        final float[] ys = new float[n];
        for (int i = 0; i < n; i++) {
            ys[i] = i < base.length ? base[i] : base[base.length - 1] + (i - base.length + 1) * 102F;
        }
        return ys;
    }

    /**
     * 站点点位：白底 + 线路色圆环，圆环外侧保留一圈细白边、圆心仍为白色
     * （用户示意图：细白外圈 → 较粗线路色环 → 白色内芯）。已驶过站圆环置灰。
     */
    private static void drawStationRing(Graphics2D g, float y, Color ring) {
        g.setColor(Color.WHITE);
        g.fillOval(218, (int) (y - 19), 38, 38);
        g.setColor(ring);
        g.setStroke(new BasicStroke(3.6F));
        // 参考图实测：外径≈34.4、环厚≈3.6，内侧白芯≈27；外侧保留约 1.8px 白边
        g.draw(new Ellipse2D.Float(237F - 15.4F, y - 15.4F, 30.8F, 30.8F));
    }

    private static void drawPlain(Graphics2D g, Stop stop, float y, boolean passed, Color lineColor) {
        drawStationRing(g, y, passed ? PASSED_GRAY : lineColor);
        drawNames(g, stop, y, passed ? PASSED_GRAY : BLACK);
    }

    /**
     * 换乘装饰（数据驱动）：双色箭头 → 循环圆标 → 紧贴该站的换乘文字。
     * 哪个站有换乘就在哪个站画，文字贴在该站 y 附近，不再固定挤在左侧中部。
     * 绘制顺序遵循基准 DOM：箭头在前、圆标在后（圆标压住箭头右端，形成
     * 「箭头指向圆标」的层级）；此前圆标先画被箭头盖掉大半。
     */
    private static void drawTransferDecor(Graphics2D g, Stop stop, float y, boolean passed, Color lineColor) {
        // 双色左向箭头先画（下层）：x178, y-14；已驶过段整体置灰，与灰文字/灰圆标一致。
        // 箭头不再是固定两段：按该站可换乘线路条数等分成对应数量的横条，每条染一条换乘线
        // 的 MTR 真实 Route.color（与屏蔽门吊板换乘指针「每线一段」同一规则）；
        // 只有一条换乘线时整支箭头为纯色，两条/三条时依次分条上色。
        final List<Integer> cols = stop.transfersColor();
        final int[] colors;
        if (cols == null || cols.isEmpty()) {
            colors = new int[]{0xD2302E};
        } else {
            colors = new int[cols.size()];
            for (int k = 0; k < colors.length; k++) {
                colors[k] = cols.get(k);
            }
        }
        drawTransferArrow(g, 178, y - 14, colors, passed);

        // 循环圆标是站点节点本身（替代普通站的圆点），颜色按当前线路色渲染（用户要求）：
        // 白底保留、黑色圆环/循环箭头染本线 Route.color；已驶过段置灰。
        final Color ringColor = passed ? PASSED_GRAY : lineColor;
        final BufferedImage icon = transferIcon(ringColor);
        if (icon != null) {
            g.drawImage(icon, 217, (int) (y - 19), 38, 38, null);
        } else {
            g.setColor(Color.WHITE);
            g.fillOval(217, (int) (y - 19), 38, 38);
            g.setColor(ringColor);
            g.setStroke(new BasicStroke(4F));
            g.drawOval(217, (int) (y - 19), 38, 38);
        }

        // 换乘文字紧贴该站：对齐美术基准（基准 m1 文本盒 top=163 → 相对站心 y-37，
        // 14px 字基线约在盒顶 +13，即 y-24；英文基线再低 13）。此前把基线直接放在
        // y-37，整体比基准高约 13px（用户反馈「有点靠上」）。
        // 每条「中文 + 英文」两行，多条错开 39（基准 m1→m2 间距 163→202）。
        // 普通站从 x=85 起、宽限 104；当前站双上箭头在 x154..180，文字左移到 x=52
        // 以保持 14px 不被压缩；当前站与普通站统一用同一纵向偏移，版式一致。
        final int count = Math.min(3, stop.transfersCn().size());
        final boolean cur = stop.current();
        // 1~2 条换乘线沿用基准间距 39；3 条时压缩到 31 并整体上移 4px，
        // 三组「中文+英文」落在站距 102px 之内，不压下一站站名。
        final float spacing = count >= 3 ? 31F : 39F;
        // 换乘文字边线按参考图实测：中文基线 = 站心 -21.5，英文基线 = 站心 -8.5（间隔 13）。
        // 上一版 y-24 偏上，中途 y-18 又偏低，-21.5 与参考一致。
        final float startY = count >= 3 ? y - 25F : y - 21.5F;
        final float textX = cur ? 52F : 85F;
        final float maxW = cur ? 100F : 104F;
        final Font cnBold = cnFont().deriveFont(Font.BOLD);
        for (int k = 0; k < count; k++) {
            // 渲染器已给出完整显示名（「1号线」「未命名」等），这里不再擅自拼「号线」。
            final String cn = "换乘" + stop.transfersCn().get(k);
            final String targetEn = k < stop.transfersEn().size() ? stop.transfersEn().get(k) : "";
            final float ty = startY + k * spacing;
            g.setColor(passed ? PASSED_GRAY : BLACK);
            g.setFont(fitFont(g, cnBold, 14F, cn, maxW, 9F));
            g.drawString(cn, textX, ty);
            if (targetEn != null && !targetEn.isEmpty()) {
                final String en = "Transfer to " + targetEn;
                g.setFont(fitFont(g, enFont(), 10F, en, maxW, 7F));
                g.drawString(en, textX, ty + (count >= 3 ? 11F : 13F));
            }
        }
    }

    /**
     * 当前站：线路色圆环 + 中心实心圆点（本线 Route.color，参考图实测）仅在该站无可换乘线路时绘制；
     * 当前站有换乘线路时节点由换乘循环圆标替代，不再画中心圆点（用户要求）。
     * 站名红框始终绘制。
     */
    private static void drawCurrent(Graphics2D g, Stop stop, float y, Color lineColor, boolean hasTransfer) {
        if (!hasTransfer) {
            g.setColor(Color.WHITE);
            g.fillOval(218, (int) (y - 19), 38, 38);
            g.setColor(lineColor);
            g.setStroke(new BasicStroke(4F));
            g.draw(new Ellipse2D.Float(237F - 17F, y - 17F, 34F, 34F));
            g.fill(new Ellipse2D.Float(237F - 8F, y - 8F, 16F, 16F));
        }

        // 当前站高亮框：字号与普通站名完全一致（中文 BOLD 30F / 英文 14F，
        // 已含 dengxian 字体的 1.25 倍补偿）。此前用 24F+fit 到 60 宽会被压到
        // 14F，明显小于其它站名。红框宽度按文字自适应，保证文字不被裁切。
        final Font cnF = cnFont().deriveFont(Font.BOLD, 30F);
        final Font enF = enFont().deriveFont(Font.PLAIN, 14F);
        final FontMetrics cnM = g.getFontMetrics(cnF);
        final FontMetrics enM = g.getFontMetrics(enF);
        final float boxW = Math.max(101F,
                Math.max(cnM.stringWidth(stop.cn()), enM.stringWidth(stop.en())) + 16F);
        g.setColor(CURRENT_RED);
        g.fill(new RoundRectangle2D.Float(265, y - 29, boxW, 54, 16, 16));
        g.setColor(Color.WHITE);
        g.setFont(cnF);
        g.drawString(stop.cn(), 273, y - 1);
        g.setFont(enF);
        g.drawString(stop.en(), 273, y + 20);
    }

    /** 省略站占位：站名栏位置画六个实心圆点「……」，垂直居中于站心。 */
    private static void drawEllipsis(Graphics2D g, float y, boolean passed) {
        g.setColor(passed ? PASSED_GRAY : BLACK);
        final float r = 3.2F;
        final float startX = 284F;
        final float step = 10F;
        for (int k = 0; k < 6; k++) {
            final float cx = startX + k * step;
            g.fill(new Ellipse2D.Float(cx - r, y + 2F - r, r * 2F, r * 2F));
        }
    }

    private static void drawNames(Graphics2D g, Stop stop, float y, Color color) {
        g.setColor(color);
        g.setFont(cnFont().deriveFont(Font.BOLD, 30F));
        g.drawString(stop.cn(), 277, y - 1);
        g.setFont(enFont().deriveFont(14F));
        g.drawString(stop.en(), 277, y + 22);
    }

    /**
     * 左向换乘箭头（x..x+66，y..y+32）：整体轮廓为一个左尖五边形，内部按换乘线路条数
     * 横向等分成 n 条色带，第 i 条用 colors[i]；n=1 即整支纯色。已驶过段统一置灰。
     */
    private static void drawTransferArrow(Graphics2D g, float x, float y, int[] colors, boolean passed) {
        final Path2D shape = new Path2D.Float();
        shape.moveTo(x, y + 16);
        shape.lineTo(x + 20, y);
        shape.lineTo(x + 66, y);
        shape.lineTo(x + 66, y + 32);
        shape.lineTo(x + 20, y + 32);
        shape.closePath();
        final Area arrow = new Area(shape);
        final int n = Math.max(1, colors.length);
        for (int i = 0; i < n; i++) {
            final float bandTop = y + 32F * i / n;
            final float bandBottom = y + 32F * (i + 1) / n;
            final Area band = new Area(arrow);
            band.intersect(new Area(new Rectangle2D.Float(x - 1, bandTop, 70, bandBottom - bandTop)));
            final Color c = passed
                    ? (i % 2 == 0 ? new Color(0x6E6E6C) : PASSED_GRAY)
                    : new Color(colors[i]);
            g.setColor(c);
            g.fill(band);
        }
    }

    private static void drawDoubleChevron(Graphics2D g, float x, float y) {
        g.setColor(new Color(0xD8262A));
        for (int k = 0; k < 2; k++) {
            final float yy = y + k * 19;
            final Path2D p = new Path2D.Float();
            p.moveTo(x, yy + 17); p.lineTo(x + 13, yy); p.lineTo(x + 26, yy + 17);
            p.lineTo(x + 19, yy + 17); p.lineTo(x + 13, yy + 4); p.lineTo(x + 7, yy + 17);
            p.closePath();
            g.fill(p);
        }
    }

    private static Color lighten(int color) {
        final Color c = new Color(color);
        return new Color(Math.min(255, (int) (c.getRed() * 1.3)),
                Math.min(255, (int) (c.getGreen() * 1.3)), Math.min(255, (int) (c.getBlue() * 1.3)));
    }

    // ── 工具 ──────────────────────────────────────────────────

    private static void antialias(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    }

    private static Font fitFont(Graphics2D g, Font base, float preferred, String text, float maxWidth, float minSize) {
        int size = Math.max(1, Math.round(preferred));
        Font f = base.deriveFont((float) size);
        while (size > minSize && g.getFontMetrics(f).stringWidth(text) > maxWidth) {
            size -= 2;
            f = base.deriveFont((float) size);
        }
        return f;
    }

    private static Font cnFont() {
        if (cnFont == null) cnFont = loadFont();
        return cnFont;
    }

    private static Font enFont() {
        if (enFont == null) enFont = loadFont();
        return enFont;
    }

    /** 加载贴图：游戏内走资源管理器，离线预览走系统属性 use.asset.dir。 */
    private static BufferedImage loadImage(String path) {
        try {
            final String dir = System.getProperty("use.asset.dir");
            try (InputStream in = dir != null ? new FileInputStream(new File(dir, path))
                    : net.minecraft.client.Minecraft.getInstance().getResourceManager()
                    .getResource(new net.minecraft.resources.ResourceLocation("use", path))
                    .orElseThrow().open()) {
                return ImageIO.read(in);
            }
        } catch (Exception e) {
            return null;
        }
    }

    private static BufferedImage arrowLeft() {
        if (arrowLeftImg == null) arrowLeftImg = loadImage("textures/gui/route_arrow_left.png");
        return arrowLeftImg;
    }

    private static BufferedImage arrowRight() {
        if (arrowRightImg == null) arrowRightImg = loadImage("textures/gui/route_arrow_right.png");
        return arrowRightImg;
    }

    /**
     * transfer.png 结构：圆外透明、圆内白底、圆环与循环双箭头为黑色。
     * 染色：白底保持白色、黑色圆环/箭头 → 线路色（白圆 + 彩色循环双箭头），圆外透明。
     * 此前把白底染成线路色、黑色染成白，得到「红底白标」，与基准的
     * 「白圆 + 彩色圆环箭头」正好相反。
     */
    private static BufferedImage transferIcon(Color color) {
        if (transferImg == null) transferImg = loadImage("textures/block/transfer.png");
        if (transferImg == null) return null;
        final BufferedImage src = transferImg;
        final BufferedImage out = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
        final int r = color.getRed(), g = color.getGreen(), b = color.getBlue();
        for (int y = 0; y < src.getHeight(); y++) {
            for (int x = 0; x < src.getWidth(); x++) {
                final int argb = src.getRGB(x, y);
                final int a = argb >>> 24;
                if (a < 16) {
                    out.setRGB(x, y, 0); // 圆外透明
                    continue;
                }
                final int lum = (argb & 0xFF) * 114 / 1000 + ((argb >> 8) & 0xFF) * 587 / 1000 + ((argb >> 16) & 0xFF) * 299 / 1000;
                final int rgb = lum > 128 ? 0xFFFFFF : ((r << 16) | (g << 8) | b);
                out.setRGB(x, y, (0xFF << 24) | rgb);
            }
        }
        return out;
    }

    /** 游戏内走资源管理器；离线预览时可用系统属性 use.font.path 指定字体文件。 */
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

    private static String stripStation(String name) {
        if (name == null) return "";
        return name.endsWith("站") ? name.substring(0, name.length() - 1) : name;
    }
}
