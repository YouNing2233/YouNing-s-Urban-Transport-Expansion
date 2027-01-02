package younin.use.client;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.font.TextLayout;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.stream.Collectors;

/** 北京竖版路线牌。传入完整站序，首行为开往方向的终点。 */
public final class BeijingRouteCanvas {
    public record Line(String cn, String en, int color) {}
    public record Stop(String cn, String en, List<Line> transfers, boolean current) {}

    private static final Color INK = new Color(0x101D3A);
    private static final Color GRAY = new Color(0x949BA4);
    private static final double AXIS = 317;
    private final Font font;
    private final BufferedImage transfer;

    public BeijingRouteCanvas(Font font, BufferedImage transfer) {
        this.font = font;
        this.transfer = transfer;
    }

    /** 整幅牌面连续绘制，跨方块时按 UV 裁切。方向位 1 为左，2 为右。 */
    public BufferedImage render(int width, int height, Line line, List<Stop> stops, int mask) {
        if (stops.isEmpty()) throw new IllegalArgumentException("Empty route");
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
            g.scale(width / 640.0, width / 640.0);
            double h = height * 640.0 / width;
            int count = stops.size();
            double density = Math.min(1, Math.max(0, (count - 10) / 15.0));
            double top = h * (0.218 - 0.068 * density);
            Color route = new Color(line.color());
            g.setColor(Color.WHITE);
            g.fill(new Rectangle2D.Double(0, 0, 640, h));
            header(g, stops.get(0), mask, route, top);
            badge(g, line, route, top + 24);
            double start = top + Math.min(155, h * 0.108) - 24 * density;
            double end = h - Math.min(142, h * 0.087) + 22 * density;
            double pitch = (end - start) / Math.max(1, count - 1);
            boolean compact = pitch < 72;
            double scale = Math.min(1, pitch / 55);
            double first = count == 1 ? (start + end) / 2 : start;
            boolean passed = false;
            for (int i = 0; i < count; i++) {
                Stop stop = stops.get(i);
                double y = first + i * pitch;
                if (i + 1 < count) {
                    g.setColor(passed || stop.current() ? GRAY : route);
                    g.fill(new Rectangle2D.Double(AXIS - 9 * scale, y, 18 * scale, pitch + 0.5));
                }
                // 相邻站没有换乘时，可借用其左侧半行。相邻两组最多各借半行。
                double transferSpace = pitch;
                if (compact && stop.transfers().size() > 1) {
                    boolean above = i == 0 ? y - (top + 90) >= pitch : stops.get(i - 1).transfers().isEmpty();
                    boolean below = i == count - 1 ? h - 46 - y >= pitch : stops.get(i + 1).transfers().isEmpty();
                    if (above && below) transferSpace *= 2;
                }
                row(g, stop, y, scale, route, passed, compact, pitch, transferSpace);
                passed |= stop.current();
            }
            g.setColor(route);
            g.fill(new Rectangle2D.Double(20, h - 46, 600, 39));
        } finally {
            g.dispose();
        }
        return image;
    }

    private void header(Graphics2D g, Stop dest, int mask, Color route, double h) {
        g.setColor(route.darker());
        g.fill(new Rectangle2D.Double(0, 0, 640, h));
        // 斜向浅色条纹（左下到右上，与照片一致）
        g.setColor(new Color(255, 236, 236, 30));
        final double period = 640 * 0.076;
        final double stripe = period * 0.44;
        final double shear = h * 0.38;
        for (double x = -shear - period; x < 640 + period; x += period) {
            final Path2D band = new Path2D.Double();
            band.moveTo(x, h);
            band.lineTo(x + stripe, h);
            band.lineTo(x + stripe + shear, 0);
            band.lineTo(x + shear, 0);
            band.closePath();
            g.fill(band);
        }
        g.setColor(Color.WHITE);
        double s = h / 375;
        if ((mask & 1) != 0) arrow(g, 50, h * .273, 1.7 * s, 0);
        if ((mask & 2) != 0) arrow(g, 590, h * .273, 1.7 * s, Math.PI);
        double size = Math.min(79, h * .237);
        double prefix = text(g, "开往", 50, h * .68, size, 170, false, false);
        text(g, dest.cn(), 50 + prefix + 24, h * .68, size, 516 - prefix, true, false);
        if (!dest.en().isBlank()) text(g, "To " + dest.en(), 52, h * .88, 36 * s, 540, true, false);
    }

    private void badge(Graphics2D g, Line line, Color route, double y) {
        g.setColor(INK);
        int split = 0;
        while (split < line.cn().length() && line.cn().charAt(split) < 128) split++;
        double w = text(g, line.cn().substring(0, split), 16, y + 22, 52, 94, true, false);
        double suffix = text(g, line.cn().substring(split), 21 + w, y + 13, 23, 140, true, false);
        double en = text(g, line.en(), 21 + w, y + 37, 15, 140, true, false);
        g.setColor(route);
        g.fill(new Rectangle2D.Double(15, y + 51, w + Math.max(suffix, en) + 10, 15));
    }

    private void row(Graphics2D g, Stop stop, double y, double s, Color route, boolean passed,
                     boolean compact, double pitch, double transferSpace) {
        Color ink = passed ? GRAY : INK;
        List<Line> lines = stop.transfers();
        if (!lines.isEmpty()) {
            double thickness = 23 * s;
            Path2D tip = new Path2D.Double();
            tip.moveTo(AXIS, y - thickness / 2);
            tip.lineTo(274, y - thickness / 2);
            tip.lineTo(264, y);
            tip.lineTo(274, y + thickness / 2);
            tip.lineTo(AXIS, y + thickness / 2);
            tip.closePath();
            g.setClip(tip);
            for (int i = 0; i < lines.size(); i++) {
                g.setColor(passed ? GRAY : new Color(lines.get(i).color()));
                g.fill(new Rectangle2D.Double(263, y - thickness / 2 + i * thickness / lines.size(),
                        55, thickness / lines.size() + 0.5));
            }
            g.setClip(null);
            g.setColor(ink);
            if (compact) {
                double gap = Math.min(pitch, transferSpace / lines.size());
                for (int i = 0; i < lines.size(); i++) {
                    Line line = lines.get(i);
                    transferText(g, line.cn(), line.en(), y + (i - (lines.size() - 1) / 2.0) * gap,
                            Math.min(1, gap / 51));
                }
            } else {
                String cn = lines.stream().map(Line::cn).collect(Collectors.joining("/"));
                String en = lines.stream().map(Line::en).filter(v -> !v.isBlank()).collect(Collectors.joining("/"));
                transferText(g, cn, en, y, s);
            }
        }
        double r = (lines.isEmpty() ? 14 : 17) * s;
        Ellipse2D dot = new Ellipse2D.Double(AXIS - r, y - r, 2 * r, 2 * r);
        g.setColor(Color.WHITE);
        g.fill(dot);
        if (lines.isEmpty()) {
            g.setColor(ink);
            g.setStroke(new BasicStroke((float) (3.4 * s)));
            g.draw(dot);
        } else {
            AffineTransform at = AffineTransform.getTranslateInstance(AXIS - r, y - r);
            at.scale(2 * r / transfer.getWidth(), 2 * r / transfer.getHeight());
            g.drawImage(transfer, at, null);
        }
        boolean here = stop.current();
        if (compact) {
            compactName(g, stop, y, Math.min(1, pitch / 45), route, ink);
            return;
        }
        double x = here ? 376 : 375;
        double size = (here ? 28 : 32) * s;
        double enSize = (here ? 16 : 19) * s;
        if (here) {
            double w = Math.max(bounds(g, stop.cn(), size, true), bounds(g, stop.en(), enSize, true));
            g.setColor(route);
            g.fill(new RoundRectangle2D.Double(x - 9, y - 32 * s, Math.min(245, w) + 18, 64 * s, 10, 10));
            g.setColor(INK);
            arrow(g, 350, y - 16 * s, .23 * s, Math.PI / 2);
        }
        g.setColor(here ? Color.WHITE : ink);
        text(g, stop.cn(), x, y - (stop.en().isBlank() ? 0 : 11 * s), size, 245, true, false);
        text(g, stop.en(), x, y + 19 * s, enSize, 245, true, false);
    }

    private void transferText(Graphics2D g, String cn, String en, double y, double s) {
        text(g, "换乘" + cn, 248, y - (en.isBlank() ? 0 : 10 * s), 23 * s, 235, true, true);
        if (!en.isBlank()) text(g, "Transfer to " + en, 248, y + 15 * s, 15 * s, 235, true, true);
    }

    /** 密集版中文、英文同排。长英文只在词间折行，仍占用同一个站距。 */
    private void compactName(Graphics2D g, Stop stop, double y, double s, Color route, Color ink) {
        double x = 363;
        double cnSize = 30 * s;
        double enSize = 17 * s;
        double cnWidth = Math.min(stop.en().isBlank() ? 258 : 165, bounds(g, stop.cn(), cnSize, false));
        double offset = cnWidth + 12 * s;
        double room = 258 - offset;
        String first = stop.en().strip();
        String second = "";
        double enWidth = bounds(g, first, enSize, false);
        if (enWidth > room) {
            String full = first;
            for (int i = 1; i < full.length() - 1; i++) {
                if (full.charAt(i) != ' ') continue;
                String a = full.substring(0, i).strip();
                String b = full.substring(i + 1).strip();
                double w = Math.max(bounds(g, a, enSize, false), bounds(g, b, enSize, false));
                if (w < enWidth) {
                    first = a;
                    second = b;
                    enWidth = w;
                }
            }
        }
        if (stop.current()) {
            double w = first.isEmpty() ? cnWidth : offset + Math.min(room, enWidth);
            g.setColor(route);
            g.fill(new RoundRectangle2D.Double(x - 6, y - 20 * s, w + 12, 40 * s, 6, 6));
            g.setColor(INK);
            arrow(g, 344, y - 12 * s, .23 * s, Math.PI / 2);
        }
        g.setColor(stop.current() ? Color.WHITE : ink);
        text(g, stop.cn(), x, y, cnSize, cnWidth, false, false);
        text(g, first, x + offset, y + (second.isEmpty() ? 6 : -9) * s, enSize, room, false, false);
        text(g, second, x + offset, y + 9 * s, enSize, room, false, false);
    }

    private static void arrow(Graphics2D g, double x, double y, double scale, double rotation) {
        Path2D p = new Path2D.Double();
        p.moveTo(0, 0);
        p.lineTo(45, -43);
        p.lineTo(72, -43);
        p.lineTo(38, -9);
        p.lineTo(100, -9);
        p.lineTo(100, 9);
        p.lineTo(38, 9);
        p.lineTo(72, 43);
        p.lineTo(45, 43);
        p.closePath();
        AffineTransform at = AffineTransform.getTranslateInstance(x, y);
        at.rotate(rotation);
        at.scale(scale, scale);
        g.fill(at.createTransformedShape(p));
    }

    private double bounds(Graphics2D g, String value, double size, boolean bold) {
        return value.isBlank() ? 0 : layout(g, value, size, bold).getBounds().getWidth();
    }

    private TextLayout layout(Graphics2D g, String value, double size, boolean bold) {
        return new TextLayout(value, font.deriveFont(bold ? Font.BOLD : Font.PLAIN, (float) size), g.getFontRenderContext());
    }

    /** 按墨迹居中，超宽时仅压缩本行，避免长英文侵入邻站。 */
    private double text(Graphics2D g, String value, double x, double y, double size, double limit, boolean bold, boolean right) {
        if (value.isBlank()) return 0;
        TextLayout layout = layout(g, value, size, bold);
        Rectangle2D b = layout.getBounds();
        double w = Math.min(limit, b.getWidth());
        if (w <= 0) return 0;
        AffineTransform old = g.getTransform();
        g.translate(right ? x - w : x, y);
        g.scale(w / b.getWidth(), 1);
        layout.draw(g, (float) -b.getX(), (float) -b.getCenterY());
        g.setTransform(old);
        return w;
    }
}
