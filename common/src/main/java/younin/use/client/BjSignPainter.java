package younin.use.client;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import younin.use.Use;
import younin.use.block.BlockStationNameBj;

import javax.imageio.ImageIO;
import java.awt.Font;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.List;

/**
 * 北京地铁「站名（出入口）」整幅贴图的烘焙器。
 *
 * <p>与天津版一致：整块牌子只生成一张贴图，每个方块按 1/total 的 UV 切片绘制。
 * 真正的版式由 {@link BjSignCanvas} 负责（纯 AWT，可离线预览），
 * 这里只负责从模组资源载入等线字体与北京地铁徽标，并把 AWT 图转成 {@link NativeImage}。</p>
 */
public final class BjSignPainter {

    /** 单格贴图边长：每格在方块面上是一个正方形，因此贴图宽 = 方块数 × 本值。 */
    public static final int BLOCK_PX = 256;

    private static Font baseFont;
    private static BufferedImage logo;
    private static boolean logoLoaded;

    private BjSignPainter() {
    }

    /**
     * 烘焙一张整幅站名牌贴图。
     *
     * @param style  方块样式（决定底板与徽标样式）
     * @param pinyin 是否为拼音版（英文行以「Zhan」结尾）
     * @param total  牌子横跨的方块数
     * @param cn     站名中文行
     * @param en     站名英文行
     * @param badges 线路徽标
     */
    public static NativeImage paint(BlockStationNameBj.Style style, boolean pinyin, int total,
                                    String cn, String en, List<BjSignCanvas.Badge> badges) {
        final int blocks = Math.max(1, total);
        final BufferedImage image = BjSignCanvas.render(BLOCK_PX * blocks, BLOCK_PX,
                style == BlockStationNameBj.Style.NAVY_CHIPS,
                style == BlockStationNameBj.Style.BLACK_BIG ? BjSignCanvas.BadgeStyle.BIG_BAR : BjSignCanvas.BadgeStyle.CHIP,
                baseFont(), logo(), cn, en, badges);
        return toNative(image);
    }

    // ─────────────────────────────── 资源 ───────────────────────────────

    /** 等线字体（与站名牌文字一致）。 */
    public static synchronized Font baseFont() {
        if (baseFont == null) {
            try (InputStream stream = Minecraft.getInstance().getResourceManager()
                    .getResource(new ResourceLocation(Use.MOD_ID, "font/dengxian.ttf")).orElseThrow().open()) {
                baseFont = Font.createFont(Font.TRUETYPE_FONT, stream);
            } catch (Exception e) {
                baseFont = new Font(Font.SANS_SERIF, Font.PLAIN, 12);
            }
        }
        return baseFont;
    }

    /** 北京地铁徽标（白色、透明底），已裁掉四周的透明留白。 */
    public static synchronized BufferedImage logo() {
        if (!logoLoaded) {
            logoLoaded = true;
            try (InputStream stream = Minecraft.getInstance().getResourceManager()
                    .getResource(new ResourceLocation(Use.MOD_ID, "textures/block/logo_white.png")).orElseThrow().open()) {
                logo = trimTransparent(ImageIO.read(stream));
            } catch (Exception e) {
                logo = null;
            }
        }
        return logo;
    }

    /** 裁掉图片四周的透明留白，使图形紧贴边界（版式按外接尺寸等比缩放）。 */
    private static BufferedImage trimTransparent(BufferedImage source) {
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

    /** 把 AWT 图转成 NativeImage（ARGB -> ABGR）。 */
    public static NativeImage toNative(BufferedImage img) {
        final NativeImage nativeImage = new NativeImage(NativeImage.Format.RGBA, img.getWidth(), img.getHeight(), false);
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                final int argb = img.getRGB(x, y);
                nativeImage.setPixelRGBA(x, y, ((argb & 0xFF000000)) | ((argb & 0xFF) << 16) | (argb & 0xFF00) | ((argb >> 16) & 0xFF));
            }
        }
        return nativeImage;
    }
}
