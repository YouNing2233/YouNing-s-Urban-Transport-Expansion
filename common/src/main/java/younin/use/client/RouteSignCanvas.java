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

    public record Stop(String cn, String en, List<String> transfersCn, List<String> transfersEn, boolean current) {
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

        // 线路徽章 (345,24)-(444,76)，右版镜像到 (7,24)-(106,76)
        final float bx = left ? 345F : 7F;
        g.setColor(lc);
        g.fill(new RoundRectangle2D.Float(bx, 24, 100, 53, 12, 12));
        g.setColor(Color.WHITE);
        final String badgeCn = line == null ? "XX线" : (line.number().isEmpty() ? line.suffix() : line.number() + line.suffix());
        final String badgeEn = line == null ? "Line XX" : line.latin();
        g.setFont(fitFont(g, cnFont(), 32F, badgeCn, 78F, 16F));
        g.drawString(badgeCn, bx + 13F, 59F);
        g.setFont(fitFont(g, enFont(), 15F, badgeEn, 64F, 9F));
        g.drawString(badgeEn, bx + 26F, 73F);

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

        // 红段 x203-244 y142..(当前站下方斜切末端)
        final float redBottom = cy + 31F;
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

        // 灰段 x203-244 y536..934，顶端右高左低斜切 + 左下 45° 切角
        final float grayTop = redBottom + 2F;
        final float grayBottom = grayTop + 398F;
        final Path2D gray = new Path2D.Float();
        gray.moveTo(203, grayTop + 398 * 0.045F); gray.lineTo(244, grayTop);
        gray.lineTo(244, grayBottom); gray.lineTo(203 + 41 * 0.49F, grayBottom);
        gray.lineTo(203, grayBottom - 398 * 0.035F); gray.closePath();
        g.setPaint(new GradientPaint(203, grayTop, new Color(0x5C5C5C), 244, grayBottom, new Color(0x404040)));
        g.fill(gray);

        // 换乘双色左向箭头（每组两行，上线路色/亮色、下换乘色）
        drawTransferArrow(g, 178, ys[0] - 14, lc, new Color(0xF28A1A));
        drawTransferArrow(g, 178, ys[1] - 14, new Color(0xF59E20), new Color(0xF03C60));

        // 缺口左侧红色双上箭头 ^^（x154-180, y 当前站-21 起）
        drawDoubleChevron(g, 154, cy - 21);

        for (int i = 0; i < n; i++) {
            final Stop stop = stops.get(i);
            final float y = ys[i];
            final boolean passed = y > cy;
            if (stop.current()) {
                drawCurrent(g, stop, y);
                drawCurrentTransfers(g, stop, y);
            } else if (i < 2 && !stop.transfersCn().isEmpty()) {
                drawTransfer(g, stop, y, passed, i);
            } else {
                drawPlain(g, stop, y, passed);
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

    private static void drawPlain(Graphics2D g, Stop stop, float y, boolean passed) {
        final Color ring = passed ? PASSED_GRAY : new Color(0xD2302E);
        g.setColor(Color.WHITE);
        g.fillOval(218, (int) (y - 19), 38, 38);
        g.setColor(ring);
        g.setStroke(new BasicStroke(4F));
        g.drawOval(218, (int) (y - 19), 38, 38);
        drawNames(g, stop, y, passed ? PASSED_GRAY : BLACK);
    }

    private static void drawTransfer(Graphics2D g, Stop stop, float y, boolean passed, int index) {
        // 换乘圆标：用用户给的 transfer.png（黑白循环双箭头），染成 MTR 线路色，圆心 (236,y)
        final BufferedImage icon = transferIcon(passed ? PASSED_GRAY : new Color(0xD4202E));
        if (icon != null) {
            g.drawImage(icon, 217, (int) (y - 19), 38, 38, null);
        } else {
            g.setColor(Color.WHITE);
            g.fillOval(217, (int) (y - 19), 38, 38);
            g.setColor(passed ? PASSED_GRAY : new Color(0xD4202E));
            g.setStroke(new BasicStroke(4F));
            g.drawOval(217, (int) (y - 19), 38, 38);
        }

        // 左侧换乘文字：每个换乘站两条（中文 14 粗 / 英文 10）
        final float[] ty = index == 0 ? new float[]{163, 202} : new float[]{264, 303};
        for (int k = 0; k < Math.min(2, stop.transfersCn().size()); k++) {
            final String raw = stop.transfersCn().get(k);
            final String name = raw.endsWith("号线") ? raw.substring(0, raw.length() - 2) : raw;
            final String cn = "换乘" + name + "号线";
            final String en = "Transfer to " + (k < stop.transfersEn().size() ? stop.transfersEn().get(k) : "");
            g.setColor(passed ? PASSED_GRAY : BLACK);
            g.setFont(fitFont(g, cnFont(), 14F, cn, 90F, 9F));
            g.drawString(cn, 85, ty[k]);
            g.setFont(fitFont(g, enFont(), 10F, en, 100F, 7F));
            g.drawString(en, 85, ty[k] + 18);
        }
        drawNames(g, stop, y, BLACK);
    }

    /**
     * 本站（当前站）的换乘文字。参考基准原本本站不画，用户要求补上。
     * 当前站左侧 x154..180 是红色双上箭头（cy-21 起），上一站英文在 cy-81，
     * 故本站换乘文字压缩为紧凑双行：起点 cy-72、每条间距 24、英文行 +12，
     * 整体落在 cy-72..cy-36，既不压箭头也不压上一站文字。
     */
    private static void drawCurrentTransfers(Graphics2D g, Stop stop, float y) {
        if (stop.transfersCn().isEmpty()) {
            return;
        }
        final int count = Math.min(2, stop.transfersCn().size());
        final float startY = y - 72F;
        for (int k = 0; k < count; k++) {
            final String raw = stop.transfersCn().get(k);
            final String name = raw.endsWith("号线") ? raw.substring(0, raw.length() - 2) : raw;
            final String cn = "换乘" + name + "号线";
            final String en = "Transfer to " + (k < stop.transfersEn().size() ? stop.transfersEn().get(k) : "");
            final float ty = startY + k * 24F;
            g.setColor(BLACK);
            g.setFont(fitFont(g, cnFont(), 13F, cn, 90F, 9F));
            g.drawString(cn, 85, ty);
            g.setFont(fitFont(g, enFont(), 9F, en, 100F, 7F));
            g.drawString(en, 85, ty + 12F);
        }
    }

    private static void drawCurrent(Graphics2D g, Stop stop, float y) {
        g.setColor(Color.WHITE);
        g.fillOval(218, (int) (y - 19), 38, 38);
        g.setColor(CURRENT_RED);
        g.setStroke(new BasicStroke(4F));
        g.drawOval(218, (int) (y - 19), 38, 38);
        g.fillOval(229, (int) (y - 8), 16, 16);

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

    private static void drawNames(Graphics2D g, Stop stop, float y, Color color) {
        g.setColor(color);
        g.setFont(cnFont().deriveFont(Font.BOLD, 30F));
        g.drawString(stop.cn(), 277, y - 1);
        g.setFont(enFont().deriveFont(14F));
        g.drawString(stop.en(), 277, y + 22);
    }

    /** 双色箭头带：上半 y..y+16，下半 y+16..y+32（与 HTML 两块各 16px 对齐）。 */
    private static void drawTransferArrow(Graphics2D g, float x, float y, Color upper, Color lower) {
        final Path2D top = new Path2D.Float();
        top.moveTo(x, y + 16); top.lineTo(x + 20, y); top.lineTo(x + 66, y); top.lineTo(x + 66, y + 16); top.closePath();
        g.setColor(upper);
        g.fill(top);
        final Path2D bot = new Path2D.Float();
        bot.moveTo(x, y + 16); bot.lineTo(x + 20, y + 32); bot.lineTo(x + 66, y + 32); bot.lineTo(x + 66, y + 16); bot.closePath();
        g.setColor(lower);
        g.fill(bot);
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
     * transfer.png 结构：圆外透明、圆内黑底、双箭头为白色。
     * 染色为：白色箭头→线路色、黑底→白色（白圆 + 彩色双箭头），圆外保持透明。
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
                final int lum = (argb & 0xFF) * 299 / 1000 + ((argb >> 8) & 0xFF) * 587 / 1000 + ((argb >> 16) & 0xFF) * 114 / 1000;
                final int rgb = lum > 128 ? ((r << 16) | (g << 8) | b) : 0xFFFFFF;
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
