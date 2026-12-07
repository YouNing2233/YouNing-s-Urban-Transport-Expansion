package younin.use.client;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.font.GlyphVector;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * 北京地铁出入口站名牌的 AWT 绘制器（纯 AWT，不依赖 Minecraft，便于离线预览与像素比对）。
 *
 * <p>版式（以牌高 130px 为基准，所有尺寸按贴图高度等比缩放，内容整体水平居中）：</p>
 * <pre>
 *   [ 北京地铁徽标 ]      站名 / 英文行      [ 线路徽标组... ]
 * </pre>
 *
 * <p>所有文本按“墨迹框”定位（而不是按基线），保证与示例图的像素位置一致。</p>
 *
 * <ul>
 *   <li>{@link BadgeStyle#BIG_BAR}：大号线路号 + 「号线」 + 小字 "Line X"，下方为线路色直角色条。</li>
 *   <li>{@link BadgeStyle#CHIP}：线路色圆角色块，块内白色「X号线」+ 小字 "Line X"。</li>
 *   <li>{@code navy} 为真时使用深蓝底板（#24305A）与深蓝外框（#0B162D），否则纯黑底板。</li>
 * </ul>
 */
public final class BjSignCanvas {

    /** 线路徽标样式。 */
    public enum BadgeStyle {
        /** 大号数字 + 「号线」 + 底部色条。 */
        BIG_BAR,
        /** 线路色圆角色块（块内白字）。 */
        CHIP
    }

    /** 线路徽标数据：数字部分（可为空）、中文后缀、拉丁文行、线路颜色（0xRRGGBB）。 */
    public record Badge(String number, String suffix, String latin, int color) {
        public Badge {
            number = number == null ? "" : number;
            suffix = suffix == null ? "" : suffix;
            latin = latin == null ? "" : latin;
        }
    }

    /** 版式基准高度：示例图黑底版为 130px 高，其余尺寸按比例换算。 */
    private static final float REF = 130F;

    private static final Color BACKGROUND_BLACK = new Color(0x000000);
    private static final Color BACKGROUND_NAVY = new Color(0x24305A);
    private static final Color NAVY_BORDER = new Color(0x0B162D);
    private static final Color WHITE = new Color(0xFFFFFF);

    // ── 站名 ──
    /** 北京地铁徽标外径 / 牌高。 */
    private static final float LOGO_SIZE = 95F / REF;
    /** 徽标右缘到站名文字块的间距。 */
    private static final float LOGO_TEXT_GAP = 45F / REF;
    /** 站名中文字号（示例图实测 40px）。 */
    private static final float CN_SIZE = 40F / REF;
    /** 站名中文墨迹上沿相对牌面竖直中线的偏移（示例图 34-65）。 */
    private static final float CN_INK_TOP = -31F / REF;
    /** 站名英文行字号（示例图实测 27px）。 */
    private static final float EN_SIZE = 27F / REF;
    /** 站名英文行墨迹上沿相对牌面竖直中线的偏移（示例图 78-65）。 */
    private static final float EN_INK_TOP = 13F / REF;

    // ── 大号色条款（BIG_BAR，取自黑底示例图） ──
    /** 站名文字块右缘到徽标组的间距。 */
    private static final float BAR_TEXT_GAP = 95F / REF;
    private static final float BAR_NUMBER_SIZE = 40F / REF;
    private static final float BAR_NUMBER_INK_TOP = -21F / REF;
    private static final float BAR_NUMBER_LEFT = 2F / REF;
    private static final float BAR_SUFFIX_SIZE = 25F / REF;
    private static final float BAR_SUFFIX_INK_TOP = -24F / REF;
    /** 「号线」左缘到色条左缘的固定距离（示例图中 1 位数与 2 位数一致）。 */
    private static final float BAR_SUFFIX_LEFT = 37F / REF;
    private static final float BAR_LATIN_SIZE = 13F / REF;
    private static final float BAR_LATIN_INK_TOP = 0F / REF;
    private static final float BAR_LATIN_RIGHT = 4F / REF;
    private static final float BAR_TOP = 11F / REF;
    private static final float BAR_HEIGHT = 23F / REF;
    private static final float BAR_MIN_WIDTH = 84F / REF;
    private static final float BAR_BADGE_GAP = 11F / REF;

    // ── 圆角色块（CHIP，取自深蓝示例图，按 130 归一化） ──
    /** 站名文字块右缘到徽标组的间距。 */
    private static final float CHIP_TEXT_GAP = 33F / REF;
    private static final float CHIP_NUMBER_SIZE = 31F / REF;
    private static final float CHIP_NUMBER_INK_TOP = 6.2F / REF;
    private static final float CHIP_SUFFIX_SIZE = 15.4F / REF;
    private static final float CHIP_SUFFIX_INK_TOP = 6.2F / REF;
    private static final float CHIP_LATIN_SIZE = 8.6F / REF;
    private static final float CHIP_LATIN_INK_TOP = 19.5F / REF;
    /** 纯文字线路（亦庄线 / S1线）在色块里的拉丁行位置，比号码版略上。 */
    private static final float CHIP_TEXT_LATIN_INK_TOP = 14F / REF;
    private static final float CHIP_PAD = 6.6F / REF;
    private static final float CHIP_INNER_GAP = 3F / REF;
    private static final float CHIP_TOP = 3.3F / REF;
    private static final float CHIP_HEIGHT = 27.5F / REF;
    private static final float CHIP_RADIUS = 4.3F / REF;
    private static final float CHIP_BADGE_GAP = 6.6F / REF;

    private BjSignCanvas() {
    }

    /**
     * 绘制整幅站名牌。
     *
     * @param widthPx  贴图宽度（方块数 × 贴图高度，每格取正方形）
     * @param heightPx 贴图高度（与单格方块贴图边长相同）
     * @param navy     是否深蓝底板
     * @param style    线路徽标样式
     * @param baseFont 等线字体（由调用方从模组资源载入）
     * @param logo     北京地铁徽标（白色、透明底，可含透明留白）
     * @param cn       站名中文行（如「团结湖站」）
     * @param en       站名英文行（如「Tuanjiehu Station」/「Tuanjiehu Zhan」）
     * @param badges   线路徽标列表（按显示顺序，可为空）
     */
    public static BufferedImage render(int widthPx, int heightPx, boolean navy, BadgeStyle style,
                                       Font baseFont, BufferedImage logo,
                                       String cn, String en, List<Badge> badges) {
        final int width = Math.max(1, widthPx);
        final int height = Math.max(1, heightPx);
        final BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        final Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_ALPHA_INTERPOLATION, RenderingHints.VALUE_ALPHA_INTERPOLATION_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);

        paintBackground(g, width, height, navy);

        // 先按基准高度排版；若内容比牌面宽，则整体等比缩小后重排。
        final float margin = Math.max(2F, width * 0.004F);
        final float available = width - margin * 2F;
        float h = height;
        Metrics metrics = new Metrics(g, h, style, baseFont, cn, en, badges);
        for (int attempt = 0; attempt < 5 && metrics.contentWidth > available; attempt++) {
            h = Math.max(height * 0.2F, h * (available / metrics.contentWidth));
            metrics = new Metrics(g, h, style, baseFont, cn, en, badges);
        }

        paintContent(g, width, height, style, logo, cn, en, badges, metrics);
        g.dispose();
        return image;
    }

    // ─────────────────────────────── 背景 ───────────────────────────────

    private static void paintBackground(Graphics2D g, int width, int height, boolean navy) {
        if (!navy) {
            g.setColor(BACKGROUND_BLACK);
            g.fillRect(0, 0, width, height);
            return;
        }
        g.setColor(NAVY_BORDER);
        g.fillRect(0, 0, width, height);
        final int border = Math.max(1, Math.round(height * 9F / REF));
        g.setColor(BACKGROUND_NAVY);
        g.fillRect(border, border, Math.max(1, width - border * 2), Math.max(1, height - border * 2));
    }

    // ─────────────────────────────── 墨迹工具 ───────────────────────────────

    private static GlyphVector glyphs(Graphics2D g, Font font, String text) {
        final FontRenderContext frc = g.getFontRenderContext();
        return font.createGlyphVector(frc, text == null ? "" : text);
    }

    /** 文本的紧墨迹框（原点在基线起点）。 */
    private static Rectangle2D ink(Graphics2D g, Font font, String text) {
        return glyphs(g, font, text).getVisualBounds();
    }

    private static float inkWidth(Graphics2D g, Font font, String text) {
        if (text == null || text.isEmpty()) {
            return 0F;
        }
        return (float) ink(g, font, text).getWidth();
    }

    /** 对齐方式。 */
    private enum Align { LEFT, CENTER, RIGHT }

    /**
     * 把文本的墨迹框放到指定位置：{@code x} 为对齐参考线，{@code inkTop} 为墨迹上沿。
     */
    private static void drawInk(Graphics2D g, Font font, String text, float x, float inkTop, Align align) {
        if (text == null || text.isEmpty()) {
            return;
        }
        final Rectangle2D box = ink(g, font, text);
        final float baselineX;
        switch (align) {
            case LEFT -> baselineX = x - (float) box.getX();
            case RIGHT -> baselineX = x - (float) (box.getX() + box.getWidth());
            default -> baselineX = x - (float) (box.getX() + box.getWidth() / 2D);
        }
        g.setFont(font);
        g.drawString(text, baselineX, inkTop - (float) box.getY());
    }

    // ─────────────────────────────── 版式测量 ───────────────────────────────

    /** 一次版式测量结果（像素）。 */
    private static final class Metrics {
        final float h;
        final float centerY;
        final float logoSize;
    final float nameHeight;
        final float logoTextGap;
        final float textBadgeGap;
        final Font cnFont;
        final Font enFont;
        final Font numberFont;
        final Font suffixFont;
        final Font latinFont;
        final float cnWidth;
        final float enWidth;
        final float textWidth;
        final float contentWidth;
        final float badgeGap;
        final float[] badgeWidth;
        final float[] bigWidth;
        final float[] suffixWidth;
        final float[] latinWidth;

        Metrics(Graphics2D g, float h, BadgeStyle style, Font baseFont, String cn, String en, List<Badge> badges) {
            this.h = h;
            this.centerY = h / 2F;
            this.logoSize = LOGO_SIZE * h;
        // 站名整块（中文 + 英文）的墨迹高度，LOGO 与徽标都按它对齐
        this.nameHeight = (EN_INK_TOP + EN_SIZE + 4F / REF - CN_INK_TOP) * h;
            this.logoTextGap = LOGO_TEXT_GAP * h;
            final boolean bar = style == BadgeStyle.BIG_BAR;
            this.textBadgeGap = (bar ? BAR_TEXT_GAP : CHIP_TEXT_GAP) * h;
            this.cnFont = baseFont.deriveFont(Font.PLAIN, CN_SIZE * h);
            this.enFont = baseFont.deriveFont(Font.PLAIN, EN_SIZE * h);
            this.numberFont = baseFont.deriveFont(Font.PLAIN, (bar ? BAR_NUMBER_SIZE : CHIP_NUMBER_SIZE) * h);
            this.suffixFont = baseFont.deriveFont(Font.PLAIN, (bar ? BAR_SUFFIX_SIZE : CHIP_SUFFIX_SIZE) * h);
            this.latinFont = baseFont.deriveFont(Font.PLAIN, (bar ? BAR_LATIN_SIZE : CHIP_LATIN_SIZE) * h);
            this.cnWidth = inkWidth(g, cnFont, cn);
            this.enWidth = inkWidth(g, enFont, en);
            this.textWidth = Math.max(cnWidth, enWidth);
            this.badgeGap = (bar ? BAR_BADGE_GAP : CHIP_BADGE_GAP) * h;

            final int count = badges == null ? 0 : badges.size();
            this.badgeWidth = new float[count];
            this.bigWidth = new float[count];
            this.suffixWidth = new float[count];
            this.latinWidth = new float[count];
            float badgesWidth = 0F;
            for (int i = 0; i < count; i++) {
                final Badge badge = badges.get(i);
                final boolean hasNumber = !badge.number().isEmpty();
                this.bigWidth[i] = hasNumber ? inkWidth(g, numberFont, badge.number())
                        : inkWidth(g, suffixFont, badge.suffix());
                this.suffixWidth[i] = hasNumber ? inkWidth(g, suffixFont, badge.suffix()) : 0F;
                this.latinWidth[i] = inkWidth(g, latinFont, badge.latin());
                if (bar) {
                    if (hasNumber) {
                        final float suffixLeft = Math.max(BAR_SUFFIX_LEFT * h,
                                BAR_NUMBER_LEFT * h + bigWidth[i] + 4F / REF * h);
                        float w = Math.max(BAR_MIN_WIDTH * h, suffixLeft + suffixWidth[i] + BAR_NUMBER_LEFT * h);
                        w = Math.max(w, latinWidth[i] + BAR_LATIN_RIGHT * h * 2F + BAR_MIN_WIDTH * h * 0.15F);
                        this.badgeWidth[i] = w;
                    } else {
                        // 纯文字线路（亦庄线 / S1线）：中文名与拉丁名共用宽度，不再按「号码 + 号线」算
                        float w = Math.max(bigWidth[i], latinWidth[i]) + 6F / REF * h * 2F;
                        this.badgeWidth[i] = Math.max(w, latinWidth[i] + 6F / REF * h * 2F);
                    }
                } else {
                    if (hasNumber) {
                        final float rightColumn = Math.max(suffixWidth[i], latinWidth[i]);
                        this.badgeWidth[i] = CHIP_PAD * h * 2F + bigWidth[i]
                                + (!badge.suffix().isEmpty() ? CHIP_INNER_GAP * h : 0F) + rightColumn;
                    } else {
                        this.badgeWidth[i] = CHIP_PAD * h * 2F + Math.max(bigWidth[i], latinWidth[i]);
                    }
                }
                badgesWidth += badgeWidth[i] + (i > 0 ? badgeGap : 0F);
            }
            this.contentWidth = logoSize + logoTextGap + textWidth
                    + (count > 0 ? textBadgeGap + badgesWidth : 0F);
        }
    }

    // ─────────────────────────────── 绘制 ───────────────────────────────

    private static void paintContent(Graphics2D g, int width, int height, BadgeStyle style,
                                     BufferedImage logo, String cn, String en,
                                     List<Badge> badges, Metrics m) {
        // 站名在牌子正中（与 TJM 一致），LOGO 与线路徽标向两侧展开
        final float textCenter = width / 2F;
        final float textLeft = textCenter - m.textWidth / 2F;
        final float logoSize = m.nameHeight;
        final float logoX = textLeft - m.logoTextGap - logoSize;

        // 徽标：以 logoSize 为外框等比居中绘制。
        if (logo != null) {
            final float box = logoSize;
            final float scale = Math.min(box / logo.getWidth(), box / logo.getHeight());
            final float dw = logo.getWidth() * scale;
            final float dh = logo.getHeight() * scale;
            g.drawImage(logo, Math.round(logoX + (box - dw) / 2F), Math.round(m.centerY - dh / 2F),
                    Math.round(dw), Math.round(dh), null);
        }

        // 站名中文 + 英文行（两行共用同一水平中心）。
        g.setColor(WHITE);
        drawInk(g, m.cnFont, cn, textCenter, m.centerY + CN_INK_TOP * m.h, Align.CENTER);
        drawInk(g, m.enFont, en, textCenter, m.centerY + EN_INK_TOP * m.h, Align.CENTER);

        if (badges == null || badges.isEmpty()) {
            return;
        }
        float x = textCenter + m.textWidth / 2F + m.textBadgeGap;
        for (int i = 0; i < badges.size(); i++) {
            if (style == BadgeStyle.BIG_BAR) {
                paintBarBadge(g, badges.get(i), m, i, x);
            } else {
                paintChipBadge(g, badges.get(i), m, i, x);
            }
            x += m.badgeWidth[i] + m.badgeGap;
        }
    }

    /** 大号数字 + 「号线」+ 色条。 */
    private static void paintBarBadge(Graphics2D g, Badge badge, Metrics m, int index, float x) {
        final float h = m.h;
        final float barTop = m.centerY + BAR_TOP * h;
        final boolean hasNumber = !badge.number().isEmpty();

        g.setColor(new Color(badge.color() & 0xFFFFFF));
        g.fillRect(Math.round(x), Math.round(barTop),
                Math.max(1, Math.round(m.badgeWidth[index])), Math.max(1, Math.round(BAR_HEIGHT * h)));

        g.setColor(WHITE);
        final float inkTop = m.centerY + BAR_NUMBER_INK_TOP * h;
        final float suffixLeft = hasNumber
                ? Math.max(x + BAR_SUFFIX_LEFT * h, x + BAR_NUMBER_LEFT * h + m.bigWidth[index] + 4F / REF * h)
                : x + BAR_NUMBER_LEFT * h;
        if (hasNumber) {
            drawInk(g, m.numberFont, badge.number(), x + BAR_NUMBER_LEFT * h, inkTop, Align.LEFT);
            drawInk(g, m.suffixFont, badge.suffix(), suffixLeft,
                    m.centerY + BAR_SUFFIX_INK_TOP * h, Align.LEFT);
        } else {
            // 纯文字线路：中文名用后缀字号，拉丁名紧贴其下
            drawInk(g, m.suffixFont, badge.suffix(),
                    x + BAR_NUMBER_LEFT * h, m.centerY + BAR_SUFFIX_INK_TOP * h, Align.LEFT);
        }
        // 纯文字线路：拉丁名左对齐画在中文名下方；号码版仍右对齐
        drawInk(g, m.latinFont, badge.latin(),
                hasNumber ? x + m.badgeWidth[index] - BAR_LATIN_RIGHT * h : x + BAR_NUMBER_LEFT * h,
                m.centerY + BAR_LATIN_INK_TOP * h, hasNumber ? Align.RIGHT : Align.LEFT);
    }

    /** 线路色圆角色块。 */
    private static void paintChipBadge(Graphics2D g, Badge badge, Metrics m, int index, float x) {
        final float h = m.h;
        final float chipTop = m.centerY + CHIP_TOP * h;
        final float pad = CHIP_PAD * h;
        final float width = m.badgeWidth[index];
        final boolean hasNumber = !badge.number().isEmpty();
        final float radius = CHIP_RADIUS * h;

        g.setColor(new Color(badge.color() & 0xFFFFFF));
        g.fillRoundRect(Math.round(x), Math.round(chipTop), Math.max(1, Math.round(width)),
                Math.max(1, Math.round(CHIP_HEIGHT * h)), Math.round(radius * 2F), Math.round(radius * 2F));

        g.setColor(WHITE);
        final float rightColumnLeft = x + pad + m.bigWidth[index]
                + (hasNumber && !badge.suffix().isEmpty() ? CHIP_INNER_GAP * h : 0F);
        if (hasNumber) {
            drawInk(g, m.numberFont, badge.number(), x + pad, m.centerY + CHIP_NUMBER_INK_TOP * h, Align.LEFT);
            drawInk(g, m.suffixFont, badge.suffix(), rightColumnLeft,
                    m.centerY + CHIP_SUFFIX_INK_TOP * h, Align.LEFT);
        } else {
            drawInk(g, m.suffixFont, badge.suffix(), x + pad,
                    m.centerY + CHIP_SUFFIX_INK_TOP * h, Align.LEFT);
        }
        drawInk(g, m.latinFont, badge.latin(),
                hasNumber ? x + width - pad : x + pad,
                m.centerY + (hasNumber ? CHIP_LATIN_INK_TOP : CHIP_TEXT_LATIN_INK_TOP) * h,
                hasNumber ? Align.RIGHT : Align.LEFT);
    }
}
