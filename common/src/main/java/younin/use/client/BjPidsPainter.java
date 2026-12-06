package younin.use.client;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.InputStream;

/**
 * 北京地铁 PIDS 画面烘焙：把底板贴图与文字一次性画进 1920x885 位图。
 * 版式取自用户参考图（BJ_示例_*），坐标为底板原生 6666x3071 按 1920/6666 缩放后的值。
 */
public final class BjPidsPainter {
    public static final int W = 1920;
    public static final int H = 885;

    private static final int DATE = 0, CLOCK = 1, BADGE_NUM = 3, BADGE_LINE = 4, BADGE_LATIN = 5;
    private static final int[] CARS = {6, 12};
    private static final int[] LABEL = {7, 13};
    private static final int[] NUMBER = {8, 14};
    private static final int[] UNIT = {9, 15};
    private static final int[] DEST_LABEL = {10, 16};
    private static final int[] DEST_VALUE = {11, 17};
    private static final int AD = 18, MARQUEE = 19;

    /**
     * 正常模式卡片里 {@code card[1]} 的哨兵值：到站 60 秒内不再显示分钟数，
     * 改为把数字格与单位格合并成一整块，居中画 {@code card[2]} 的「即将到达」。
     */
    public static final String IMMINENT = "@imminent";

    private static final float[][] BOX = {
            {13, 35, 381, 84}, {72, 114, 345, 196},
            // 线路徽标整体右移 25px：原来文字起点（395）比徽标底色左边（406）还靠左，视觉上偏左
            {431, 36, 727, 186}, {436, 43, 580, 179}, {576, 43, 725, 120}, {576, 131, 725, 179},
            {623, 241, 724, 279}, {15, 311, 220, 360}, {398, 288, 451, 372}, {593, 328, 693, 377},
            {21, 446, 175, 494}, {370, 445, 725, 494},
            {622, 573, 723, 611}, {14, 645, 219, 694}, {368, 620, 486, 705}, {592, 661, 692, 709},
            {20, 778, 174, 826}, {382, 777, 725, 826},
            {1110, 246, 1637, 415}, {761, 679, 1689, 753},
    };

    /**
     * 「即将到达」用的合并框：数字格与单位格并成一块。
     * 0/x 取两框左边界最小值，2/y 取两框右/下边界最大值，高度因此覆盖较高的一式。
     * 计算结果：卡片 1 = {398, 288, 693, 377}，卡片 2 = {368, 620, 692, 709}。
     */
    private static final float[][] MERGED = new float[2][];

    static {
        for (int i = 0; i < 2; i++) {
            final float[] n = BOX[NUMBER[i]];
            final float[] u = BOX[UNIT[i]];
            MERGED[i] = new float[]{
                    Math.min(n[0], u[0]), Math.min(n[1], u[1]),
                    Math.max(n[2], u[2]), Math.max(n[3], u[3])};
        }
    }

    private BjPidsPainter() {
    }

    private static BufferedImage base(boolean firstLast) {
        final String path = "textures/gui/" + (firstLast ? "bj_pids_base2.png" : "bj_pids_base1.png");
        try {
            final Resource resource = Minecraft.getInstance().getResourceManager()
                    .getResource(new ResourceLocation("use", path)).get();
            try (InputStream stream = resource.open()) {
                final BufferedImage src = ImageIO.read(stream);
                if (src != null) {
                    final BufferedImage scaled = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
                    final Graphics2D g = scaled.createGraphics();
                    g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                    g.drawImage(src, 0, 0, W, H, null);
                    g.dispose();
                    return scaled;
                }
            }
        } catch (Exception ignored) {
        }
        final BufferedImage fallback = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        final Graphics2D g = fallback.createGraphics();
        g.setColor(new Color(0x0302D9));
        g.fillRect(0, 0, W, H);
        g.dispose();
        return fallback;
    }

    private static Font BASE_FONT;

    /** 与游戏内一致：优先用 use:font/dengxian.ttf，读不到再退回系统无衬线字体。 */
    private static Font baseFont() {
        if (BASE_FONT == null) {
            try (java.io.InputStream in = net.minecraft.client.Minecraft.getInstance().getResourceManager()
                    .getResource(new net.minecraft.resources.ResourceLocation("use", "font/dengxian.ttf")).get().open()) {
                BASE_FONT = Font.createFont(Font.TRUETYPE_FONT, in);
            } catch (final Exception e) {
                BASE_FONT = new Font(Font.SANS_SERIF, Font.PLAIN, 12);
            }
        }
        return BASE_FONT;
    }

    private static void text(Graphics2D g, String s, int key, Color color) {
        textInBox(g, s, BOX[key], color);
    }

    /** 在给定框内把文字缩到刚好放得下，左下角对齐。 */
    private static void textInBox(Graphics2D g, String s, float[] b, Color color) {
        textInBox(g, s, b, color, false);
    }

    /** {@code centerX} 为真时水平居中（「即将到达」整块合并框用），否则左下角对齐。 */
    private static void textInBox(Graphics2D g, String s, float[] b, Color color, boolean centerX) {
        if (s == null || s.isEmpty()) {
            return;
        }
        final int x0 = (int) b[0];
        final int y0 = (int) b[1];
        final int tw = (int) b[2] - x0;
        final int th = (int) b[3] - y0;

        int size = 220;
        Font font = baseFont().deriveFont(Font.PLAIN, (float) size);
        FontMetrics m = g.getFontMetrics(font);
        while (size > 6 && (m.getAscent() + m.getDescent() > th || m.stringWidth(s) > tw)) {
            size -= 2;
            font = baseFont().deriveFont(Font.PLAIN, (float) size);
            m = g.getFontMetrics(font);
        }
        g.setFont(font);
        g.setColor(color);
        g.drawString(s, centerX ? x0 + (tw - m.stringWidth(s)) / 2 : x0, y0 + m.getAscent());
    }

    /** 正常模式：两张卡片各显示一班车。 */
    public static BufferedImage paintNormal(String date, String clock, String lineNumber, String lineName, String lineLatin, int lineColor,
                                            String[][] cards, String ad, String marquee) {
        final BufferedImage img = base(false);
        final Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        text(g, date, DATE, Color.WHITE);
        text(g, clock, CLOCK, Color.WHITE);

        final float[] bg = BOX[2];
        g.setColor(new Color(lineColor & 0xFFFFFF));
        final int r = Math.round((bg[3] - bg[1]) * 0.15F);
        g.fillRoundRect((int) bg[0], (int) bg[1], (int) (bg[2] - bg[0]), (int) (bg[3] - bg[1]), r * 2, r * 2);
        if (lineNumber == null || lineNumber.isEmpty()) {
            // 纯中文线路名（亦庄线等）：中文整体右移、英文整体左移，避免两侧贴边
            final float[] cn = BOX[BADGE_NUM].clone();
            cn[0] += 66;
            cn[2] += 78;
            final float[] en = BOX[BADGE_LATIN].clone();
            en[0] -= 116;
            en[2] += 20;
            textInBox(g, lineName, cn, Color.WHITE);
            textInBox(g, lineLatin, en, Color.WHITE);
        } else {
            text(g, lineNumber, BADGE_NUM, Color.WHITE);
            text(g, lineName, BADGE_LINE, Color.WHITE);
            text(g, lineLatin, BADGE_LATIN, Color.WHITE);
        }

        for (int i = 0; i < 2 && i < cards.length; i++) {
            final String[] card = cards[i];
            if (card == null) {
                continue;
            }
            // {本次列车标签, 分钟数, 单位, 终点站标签, 终点站, 编组}
            // 分钟数为 IMMINENT 时，数字格 + 单位格并成一块，居中画 card[2] 的「即将到达」。
            text(g, card[0], LABEL[i], Color.WHITE);
            if (IMMINENT.equals(card[1])) {
                textInBox(g, card[2], MERGED[i], Color.WHITE, true);
            } else {
                text(g, card[1], NUMBER[i], Color.WHITE);
                text(g, card[2], UNIT[i], Color.WHITE);
            }
            text(g, card[3], DEST_LABEL[i], Color.WHITE);
            text(g, card[4], DEST_VALUE[i], Color.WHITE);
            text(g, card[5], CARS[i], new Color(0xBDD7FF));
        }

        g.dispose();
        return img;
    }

    /**
     * 首末班版式（{@code bj_pids_base2.png}）：两行「首班车 / 末班车 + 时刻 + 终点站」。
     * 行数据为 {@code {标签, HH:mm, 终点站}}。
     */
    public static BufferedImage paintFirstLast(String date, String clock, String lineNumber, String lineName, String lineLatin, int lineColor,
                                               String[][] rows) {
        final BufferedImage img = base(true);
        final Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        text(g, date, DATE, Color.WHITE);
        text(g, clock, CLOCK, Color.WHITE);

        final float[] bg = BOX[2];
        g.setColor(new Color(lineColor & 0xFFFFFF));
        final int r = Math.round((bg[3] - bg[1]) * 0.15F);
        g.fillRoundRect((int) bg[0], (int) bg[1], (int) (bg[2] - bg[0]), (int) (bg[3] - bg[1]), r * 2, r * 2);
        if (lineNumber == null || lineNumber.isEmpty()) {
            // 纯中文线路名（亦庄线等）：中文整体右移、英文整体左移，避免两侧贴边
            final float[] cn = BOX[BADGE_NUM].clone();
            cn[0] += 66;
            cn[2] += 78;
            final float[] en = BOX[BADGE_LATIN].clone();
            en[0] -= 116;
            en[2] += 20;
            textInBox(g, lineName, cn, Color.WHITE);
            textInBox(g, lineLatin, en, Color.WHITE);
        } else {
            text(g, lineNumber, BADGE_NUM, Color.WHITE);
            text(g, lineName, BADGE_LINE, Color.WHITE);
            text(g, lineLatin, BADGE_LATIN, Color.WHITE);
        }

        for (int i = 0; i < 2 && i < rows.length; i++) {
            final String[] row = rows[i];
            if (row == null) {
                continue;
            }
            // {首班车/末班车, HH:mm, 终点站}
            final float[] number = BOX[NUMBER[i]];
            final float[] unit = BOX[UNIT[i]];
            text(g, row[0], LABEL[i], Color.WHITE);
            textInBox(g, row[1], new float[]{number[0], number[1], unit[2], unit[3]}, Color.WHITE);
            text(g, "终点站", DEST_LABEL[i], Color.WHITE);
            text(g, row[2], DEST_VALUE[i], Color.WHITE);
        }

        g.dispose();
        return img;
    }

    /** 滚动条文字烘焙成一条竖向长条（透明底白字），供渲染器按 v 偏移上移循环。 */
    public static BufferedImage bakeMarquee(final String message, final int width, final int fontSize) {
        final Font font = baseFont().deriveFont(Font.PLAIN, (float) fontSize);
        final BufferedImage probe = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        final Graphics2D pg = probe.createGraphics();
        pg.setFont(font);
        final java.awt.FontMetrics fm = pg.getFontMetrics();
        final int lineHeight = Math.round(fontSize * 1.7F);
        final java.util.List<String> lines = new java.util.ArrayList<>();
        for (final String segment : (message == null ? "" : message).split("\\|", -1)) {
            final StringBuilder current = new StringBuilder();
            for (int k = 0; k < segment.length(); k++) {
                final String next = current.toString() + segment.charAt(k);
                if (fm.stringWidth(next) > width - 32 && current.length() > 0) {
                    lines.add(current.toString());
                    current.setLength(0);
                }
                current.append(segment.charAt(k));
            }
            lines.add(current.toString());
        }
        pg.dispose();
        final int height = lineHeight * (lines.size() + 2);
        final BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        final Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setFont(font);
        g.setColor(java.awt.Color.WHITE);
        for (int k = 0; k < lines.size(); k++) {
            // 水平居中（原来固定 12px 左边距，长文案会顶到右边框）
            final String line = lines.get(k);
            g.drawString(line, Math.max(0, (width - fm.stringWidth(line)) / 2), lineHeight * (k + 1) + fm.getAscent());
        }
        g.dispose();
        return img;
    }
}
