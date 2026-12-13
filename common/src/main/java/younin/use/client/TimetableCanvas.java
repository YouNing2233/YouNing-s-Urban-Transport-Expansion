package younin.use.client;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * 列车时刻表（北京）整幅贴图：纯 AWT 绘制，可离线预览。
 *
 * <p>版式取自美术背景板 {@code timetable_bg.png}（2572×2475）：
 * 左侧全高线路色竖条、线路徽标、标题、英文副标题条、蓝色方向条、5–23 点时刻表、图例。
 * 背景板里没被美术改色的蓝色方向条保持原样；留白处由本类补画随线路色的元素。</p>
 *
 * <p>所有文本（站名、终点、线路名、班次）由调用方从 MTR 数据算好后传入，本类不碰 MTR API。</p>
 */
public final class TimetableCanvas {

    /** 输出贴图宽度；高度按背景板比例换算。 */
    public static final int WIDTH = 1024;
    public static final int HEIGHT = 986;

    /** 背景板原始尺寸，坐标按此基准再乘 scale。 */
    private static final float BW = 2572F, BH = 2475F;
    private static final float SX = WIDTH / BW, SY = HEIGHT / BH;

    private static BufferedImage background;
    private static Font cnFont, enFont;

    private TimetableCanvas() {
    }

    /** 线路名一段：数字 + 中文后缀 + 拉丁名 + 颜色（与 PIDS 的 toLineInfo 同构）。 */
    public record LineInfo(String number, String name, String latin, int color) {
    }

    /**
     * 烘焙一整张时刻表贴图。
     *
     * @param stationCn 站名中文（已含或不含「站」由标题处处理）
     * @param stationEn 站名英文
     * @param destCn    终点中文
     * @param destEn    终点英文
     * @param line      线路信息（号/后缀/拉丁/颜色）
     * @param minutes   每小时分钟，索引 0→5点 ... 18→23点；null 或空串表示该行无数据
     */
    public static BufferedImage render(String stationCn, String stationEn, String destCn, String destEn,
                                       LineInfo line, List<List<String>> minutes) {
        final BufferedImage img = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        final Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        // 背景板铺底
        final BufferedImage bg = background();
        if (bg != null) {
            g.drawImage(bg, 0, 0, WIDTH, HEIGHT, null);
        } else {
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, WIDTH, HEIGHT);
        }

        final Color lineColor = new Color(line == null ? 0xAC372D : line.color());
        final int lc = line.color() == 0 ? 0xAC372D : line.color();
        final String badgeCn = line == null ? "号线" : (line.number().isEmpty() ? line.name() : line.number() + line.name());
        final String badgeEn = line == null ? "Line" : line.latin();

        // 1) 最左侧全高线路色竖条（x0-176）
        g.setColor(lineColor);
        g.fillRect(0, 0, px(176), HEIGHT);

        // 2) 左上线路色圆角徽标（x232-874, y149-491）
        final int bx = px(232), by = py(149), bw = px(642), bh = py(342);
        g.setColor(lineColor);
        g.fillRoundRect(bx, by, bw, bh, px(40), py(40));
        g.setColor(Color.WHITE);
        // 徽标内文字整体下移：原先中文基线 0.44 时上留白仅约 5 贴图像素（≈2 屏幕像素），明显贴顶
        drawCentered(g, badgeCn, badgeFont(), bx + bw / 2f, by + bh * 0.50f);
        drawCentered(g, badgeEn, enBadgeFont(), bx + bw / 2f, by + bh * 0.82f);

        // 3) 大标题：黑「XX站」+ 线路色「列车时刻表」，超宽时整体缩字号（长站名不溢出）
        final String stationTitle = endsWithStation(stationCn) ? stationCn : stationCn + "站";
        final String titleSuffix = "列车时刻表";
        final int titleMaxWidth = px(2472 - 900 - 20);
        final Font titleFont = fitFont(g, cn(), 180f, stationTitle + titleSuffix, titleMaxWidth, 96f);
        g.setFont(titleFont);
        int x = px(900);
        g.setColor(Color.BLACK);
        g.drawString(stationTitle, x, py(300));
        x += stringWidth(g, stationTitle);
        g.setColor(lineColor);
        g.drawString(titleSuffix, x, py(300));

        // 4) 英文副标题条（x900-2472, y350-430）+ 白字，同样限宽
        g.setColor(lineColor);
        g.fillRect(px(900), py(350), px(1572), py(80));
        g.setColor(Color.WHITE);
        final String subtitle = (stationEn.isEmpty() ? "" : stationEn + " ") + "Station Timetable";
        g.setFont(fitFont(g, en(), 54f, subtitle, px(2472 - 930 - 16), 28f));
        g.drawString(subtitle, px(930), py(412));

        // 5) 方向条叠字（背景板自带蓝条 y550-640）：无双休日
        g.setColor(Color.WHITE);
        if (!destCn.isEmpty()) {
            g.setFont(dirFont());
            g.drawString("开往" + (endsWithStation(destCn) ? destCn : destCn + "站") + "方向", px(280), py(616));
        }
        if (!destEn.isEmpty()) {
            g.setFont(dirEnFont());
            g.drawString("To " + destEn, px(1320), py(616));
        }

        // 6) 时刻数据：5–23 点，行高79、分钟列距175（背景板原像素）
        g.setFont(minFont());
        g.setColor(new Color(0xC80000));
        for (int i = 0; i < 19; i++) {
            final int hour = i + 5;
            float y = py(648 + i * 79 + 62);
            final List<String> row = minutes == null || i >= minutes.size() ? List.of() : minutes.get(i);
            for (int j = 0; j < row.size(); j++) {
                g.drawString(row.get(j), px(390 + j * 175), y);
            }
        }

        g.dispose();
        return img;
    }

    private static boolean endsWithStation(String s) {
        return s != null && (s.endsWith("站") || s.endsWith("Station"));
    }

    private static int px(float v) {
        return Math.round(v * SX);
    }

    private static int py(float v) {
        return Math.round(v * SY);
    }

    private static void drawCentered(Graphics2D g, String text, Font font, float cx, float baseline) {
        g.setFont(font);
        g.drawString(text, cx - stringWidth(g, text) / 2f, baseline);
    }

    private static int stringWidth(Graphics2D g, String text) {
        final FontMetrics fm = g.getFontMetrics();
        return fm.stringWidth(text == null ? "" : text);
    }

    /** 按可用宽度缩字号：装不下就等比缩小，但不小于 minSize（基准像素）。 */
    private static Font fitFont(Graphics2D g, Font base, float baseSize, String text, int maxWidth, float minSize) {
        final Font font = base.deriveFont(baseSize * SX);
        g.setFont(font);
        final int width = g.getFontMetrics().stringWidth(text == null ? "" : text);
        if (width <= maxWidth || width == 0) {
            return font;
        }
        return base.deriveFont(Math.max(baseSize * SX * maxWidth / width, minSize * SX));
    }

    private static Font badgeFont() {
        return cn().deriveFont(190f * SX);
    }

    private static Font enBadgeFont() {
        return en().deriveFont(74f * SX);
    }

    private static Font titleFont() {
        return cn().deriveFont(180f * SX);
    }

    private static Font subFont() {
        return en().deriveFont(54f * SX);
    }

    private static Font dirFont() {
        return cn().deriveFont(64f * SX);
    }

    private static Font dirEnFont() {
        return en().deriveFont(52f * SX);
    }

    private static Font minFont() {
        return en().deriveFont(64f * SX);
    }

    private static Font cn() {
        if (cnFont == null) {
            cnFont = loadFont("font/dengxian.ttf");
        }
        return cnFont;
    }

    private static Font en() {
        if (enFont == null) {
            enFont = loadFont("font/dengxian.ttf");
        }
        return enFont;
    }

    private static Font loadFont(String path) {
        try (InputStream in = net.minecraft.client.Minecraft.getInstance().getResourceManager()
                .getResource(new net.minecraft.resources.ResourceLocation("use", path)).orElseThrow().open()) {
            return Font.createFont(Font.TRUETYPE_FONT, in);
        } catch (Exception e) {
            return new Font(Font.SANS_SERIF, Font.PLAIN, 12);
        }
    }

    private static BufferedImage background() {
        if (background == null) {
            try (InputStream in = net.minecraft.client.Minecraft.getInstance().getResourceManager()
                    .getResource(new net.minecraft.resources.ResourceLocation("use", "textures/block/timetable_bg.png")).orElseThrow().open()) {
                background = ImageIO.read(in);
            } catch (Exception e) {
                background = null;
            }
        }
        return background;
    }
}
