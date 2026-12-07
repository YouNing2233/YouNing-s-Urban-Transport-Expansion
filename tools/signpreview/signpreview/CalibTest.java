package signpreview;

import javax.imageio.ImageIO;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.font.GlyphVector;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/** 字体墨迹测量：打印各字号下文本的紧墨迹框，用于把版式对齐到示例图的像素位置。 */
public final class CalibTest {

    private CalibTest() {
    }

    public static void main(String[] args) throws Exception {
        final Font base;
        try (InputStream in = Files.newInputStream(Path.of("common/src/main/resources/assets/use/font/dengxian.ttf"))) {
            base = Font.createFont(Font.TRUETYPE_FONT, in);
        }
        final BufferedImage probe = new BufferedImage(10, 10, BufferedImage.TYPE_INT_ARGB);
        final Graphics2D g = probe.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        final FontRenderContext frc = g.getFontRenderContext();

        final String[][] samples = {
                {"团结湖站", "40"}, {"团结湖站", "48"}, {"团结湖站", "52"},
                {"Tuanjiehu Station", "27"}, {"Tuanjiehu Station", "32"}, {"Tuanjiehu Station", "30"},
                {"Tuanjiehu Zhan", "32"},
                {"3", "40"}, {"3", "48"}, {"10", "40"}, {"10", "48"},
                {"号线", "25"}, {"号线", "28"}, {"号线", "30"},
                {"Line 3", "12"}, {"Line 3", "14"}, {"Line 10", "14"},
                {"3", "31"}, {"号线", "15.4"}, {"Line 3", "8.6"},
                {"S1", "40"}, {"11号线", "20"}
        };
        for (String[] sample : samples) {
            final Font font = base.deriveFont(Font.PLAIN, Float.parseFloat(sample[1]));
            final GlyphVector gv = font.createGlyphVector(frc, sample[0]);
            final Rectangle2D vis = gv.getVisualBounds();
            final Rectangle2D log = font.getStringBounds(sample[0], frc);
            System.out.printf("%-20s size=%-5s adv=%.1f log(bearing=%.1f, asc=%.1f, desc=%.1f) ink(x=%.1f y=%.1f w=%.1f h=%.1f)%n",
                    sample[0], sample[1], log.getWidth(), log.getX(), -log.getY(), log.getHeight() + log.getY(),
                    vis.getX(), vis.getY(), vis.getWidth(), vis.getHeight());
        }

        // 目视校验：按目标墨迹位置绘制
        final BufferedImage img = new BufferedImage(800, 200, BufferedImage.TYPE_INT_ARGB);
        final Graphics2D d = img.createGraphics();
        d.setColor(java.awt.Color.BLACK);
        d.fillRect(0, 0, 800, 200);
        d.setColor(java.awt.Color.WHITE);
        d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        d.setFont(base.deriveFont(Font.PLAIN, 40f));
        d.drawString("团结湖站", 10, 60);
        d.setFont(base.deriveFont(Font.PLAIN, 27f));
        d.drawString("Tuanjiehu Station", 10, 130);
        d.dispose();
        ImageIO.write(img, "PNG", new File("build/signpreview/calib.png"));
    }
}
