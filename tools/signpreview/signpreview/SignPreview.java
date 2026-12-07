package signpreview;

import younin.use.client.BjSignCanvas;
import younin.use.client.BjSignCanvas.Badge;
import younin.use.client.BjSignCanvas.BadgeStyle;

import javax.imageio.ImageIO;
import java.awt.Font;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * 离线预览：用与游戏内完全相同的 {@link BjSignCanvas} 渲染 6 个站名牌变体，输出 PNG 以便与示例图逐像素比对。
 *
 * <p>用法（在项目根目录）：{@code java -cp build/preview signpreview.SignPreview <输出目录>}</p>
 */
public final class SignPreview {

    private static final int BLACK = 0x000000;
    private static final int LINE3 = 0xF20428;
    private static final int LINE10 = 0x04D6FE;
    private static final int LINE_S1 = 0xA21C74;

    private SignPreview() {
    }

    public static void main(String[] args) throws Exception {
        final Path out = Path.of(args.length > 0 ? args[0] : "build/signpreview");
        Files.createDirectories(out);

        final Font font = loadFont(Path.of("common/src/main/resources/assets/use/font/dengxian.ttf"));
        final BufferedImage logo = crop(ImageIO.read(new File(
                "common/src/main/resources/assets/use/textures/block/logo_white.png")));

        final List<Badge> two = List.of(
                new Badge("3", "号线", "Line 3", LINE3),
                new Badge("10", "号线", "Line 10", LINE10));
        final List<Badge> oneS1 = List.of(new Badge("S1", "线", "Line S1", LINE_S1));

        // 1) 与示例图同尺寸渲染（黑 1425x130 / 深蓝 1433x137）
        write(out, "cmp_black_1425x130.png", BjSignCanvas.render(1425, 130, false, BadgeStyle.BIG_BAR,
                font, logo, "团结湖站", "Tuanjiehu Station", two));
        write(out, "cmp_navy_1433x137.png", BjSignCanvas.render(1433, 137, true, BadgeStyle.CHIP,
                font, logo, "团结湖站", "Tuanjiehu Station", two));

        // 2) 游戏内贴图尺寸（每格 256px，方块数取能放下内容的块数）
        renderVariant(out, font, logo, "game_1_bj_big", 5, 256, false, BadgeStyle.BIG_BAR,
                "团结湖站", "Tuanjiehu Station", two);
        renderVariant(out, font, logo, "game_2_bj_big_pinyin", 5, 256, false, BadgeStyle.BIG_BAR,
                "团结湖站", "Tuanjiehu Zhan", two);
        renderVariant(out, font, logo, "game_3_bj_line4", 5, 256, true, BadgeStyle.CHIP,
                "团结湖站", "Tuanjiehu Station", two);
        renderVariant(out, font, logo, "game_4_bj_line4_pinyin", 5, 256, true, BadgeStyle.CHIP,
                "团结湖站", "Tuanjiehu Zhan", two);
        renderVariant(out, font, logo, "game_5_bj_s1", 5, 256, false, BadgeStyle.CHIP,
                "团结湖站", "Tuanjiehu Station", oneS1);
        renderVariant(out, font, logo, "game_6_bj_s1_pinyin", 5, 256, false, BadgeStyle.CHIP,
                "团结湖站", "Tuanjiehu Zhan", oneS1);

        // 3) 纯文字线路名（亦庄线 / S1 线）与混合场景
        final List<Badge> textOnly = List.of(
                new Badge("", "亦庄线", "YiZhuang Line", 0xE4007F),
                new Badge("", "S1线", "S1 Line", 0xA21C74));
        final List<Badge> mixed = List.of(
                new Badge("1", "号线", "Line 1", 0xC23A30),
                new Badge("", "亦庄线", "YiZhuang Line", 0xE4007F),
                new Badge("", "S1线", "S1 Line", 0xA21C74));
        write(out, "cmp_text_badges.png", BjSignCanvas.render(1425, 130, false, BadgeStyle.BIG_BAR,
                font, logo, "苹果园站", "Pingguoyuan Station", textOnly));
        write(out, "cmp_text_mixed.png", BjSignCanvas.render(1425, 130, false, BadgeStyle.BIG_BAR,
                font, logo, "苹果园站", "Pingguoyuan Station", mixed));
        write(out, "cmp_text_chip.png", BjSignCanvas.render(1433, 137, true, BadgeStyle.CHIP,
                font, logo, "团结湖站", "Tuanjiehu Station", textOnly));
        System.out.println("preview written to " + out.toAbsolutePath());
    }

    private static void renderVariant(Path out, Font font, BufferedImage logo, String name, int blocks,
                                      int size, boolean navy, BadgeStyle style, String cn, String en,
                                      List<Badge> badges) throws Exception {
        final BufferedImage image = BjSignCanvas.render(blocks * size, size, navy, style, font, logo, cn, en, badges);
        write(out, name + ".png", image);
        // 缩到牌高 130 便于直接看排版
        final BufferedImage small = new BufferedImage(image.getWidth() * 130 / size, 130, BufferedImage.TYPE_INT_ARGB);
        final java.awt.Graphics2D g = small.createGraphics();
        g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,
                java.awt.RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.drawImage(image, 0, 0, small.getWidth(), 130, null);
        g.dispose();
        write(out, name + "_small.png", small);
    }

    private static Font loadFont(Path path) throws Exception {
        try (InputStream in = Files.newInputStream(path)) {
            return Font.createFont(Font.TRUETYPE_FONT, in);
        }
    }

    /** 裁掉透明留白，使徽标外径紧贴图片边界。 */
    private static BufferedImage crop(BufferedImage source) {
        int minX = source.getWidth();
        int minY = source.getHeight();
        int maxX = -1;
        int maxY = -1;
        for (int y = 0; y < source.getHeight(); y++) {
            for (int x = 0; x < source.getWidth(); x++) {
                if ((source.getRGB(x, y) >>> 24) > 8) {
                    minX = Math.min(minX, x);
                    minY = Math.min(minY, y);
                    maxX = Math.max(maxX, x);
                    maxY = Math.max(maxY, y);
                }
            }
        }
        if (maxX < minX || maxY < minY) {
            return source;
        }
        return source.getSubimage(minX, minY, maxX - minX + 1, maxY - minY + 1);
    }

    private static void write(Path dir, String name, BufferedImage image) throws Exception {
        ImageIO.write(image, "PNG", dir.resolve(name).toFile());
    }
}
