package signpreview;

import younin.use.client.BeijingRouteCanvas;
import younin.use.client.BeijingRouteCanvas.Line;
import younin.use.client.BeijingRouteCanvas.Stop;

import javax.imageio.ImageIO;
import java.awt.Font;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** 离线样例，仅供校对版面。站序、颜色及换乘示例均不打入模组。 */
public final class BeijingRoutePreview {
    private static Line line(int n, int color) {
        return new Line(n + "号线", "Line " + n, color);
    }

    public static void main(String[] args) throws Exception {
        Path assets = Path.of("common/src/main/resources/assets/use");
        Path out = Files.createDirectories(Path.of("build/beijing-route"));
        Font font = Font.createFont(Font.TRUETYPE_FONT, assets.resolve("font/dengxian.ttf").toFile());
        BeijingRouteCanvas canvas = new BeijingRouteCanvas(font,
                ImageIO.read(assets.resolve("textures/block/transfer.png").toFile()));
        Line route = line(3, 0xC52B3E);
        Line ten = line(10, 0x009AC2);
        Line twelve = line(12, 0xA45B25);
        Line seventeen = line(17, 0x00A19B);
        List<Stop> stops = List.of(
                new Stop("东坝北", "Dongbabei", List.of(twelve), false),
                new Stop("东坝", "Dongba", List.of(), false),
                new Stop("东坝南", "Dongbanan", List.of(), false),
                new Stop("姚家园", "Yaojiayuan", List.of(), false),
                new Stop("朝阳站", "Chaoyang Railway Station", List.of(), false),
                new Stop("石佛营", "Shifoying", List.of(), false),
                new Stop("朝阳公园", "Chaoyang Park", List.of(line(14, 0xD6A7A1)), false),
                new Stop("团结湖", "Tuanjiehu", List.of(ten), false),
                new Stop("工人体育场", "Workers' Stadium", List.of(seventeen), false),
                new Stop("东四十条", "Dongsi Shitiao", List.of(line(2, 0x005B9E)), true));
        ImageIO.write(canvas.render(640, 1720, route, stops, 1), "png", out.resolve("line3.png").toFile());
        for (int mask = 0; mask < 4; mask++) {
            List<Stop> order = new ArrayList<>(stops);
            if ((mask & 1) == 0) Collections.reverse(order);
            ImageIO.write(canvas.render(704, 1344, route, order, mask), "png", out.resolve("model-" + mask + ".png").toFile());
        }
        // 仅用长线路样本检验站名折行、连续换乘和同站多线换乘。
        String[] names = {
                "环球度假区|Universal Resort", "花庄|Huazhuang", "土桥|Tu Qiao", "临河里|Linheli",
                "梨园|Liyuan", "九棵树|Jiukeshu", "果园|Guoyuan", "通州北苑|Tongzhou Beiyuan",
                "八里桥|Bali Qiao", "管庄|Guanzhuang", "双桥|Shuangqiao", "传媒大学|Communication Univ. of China",
                "高碑店|Gaobeidian", "四惠东|Sihui Dong(E)", "四惠|Sihui", "大望路|Dawang Lu",
                "国贸|Guomao", "永安里|Yonganli", "建国门|Jianguomen", "东单|Dongdan",
                "王府井|Wangfujing", "天安门东|Tiananmen Dong", "天安门西|Tiananmen Xi", "西单|Xidan",
                "复兴门|Fuxingmen", "南礼士路|Nanlishi Lu", "木樨地|Muxidi", "军事博物馆|Military Museum",
                "公主坟|Gongzhufen", "万寿路|Wanshou Lu", "五棵松|Wukesong", "玉泉路|Yuquan Lu",
                "八宝山|Babaoshan", "八角游乐园|Bajiao Amusement Park", "古城|Gucheng", "苹果园|Pingguoyuan"
        };
        List<Stop> dense = new ArrayList<>();
        for (String name : names) {
            String[] parts = name.split("[|]");
            List<Line> lines = switch (parts[0]) {
                case "环球度假区", "花庄" -> List.of(line(7, 0xF5AE72));
                case "大望路" -> List.of(line(14, 0xD6A7A1));
                case "国贸", "公主坟" -> List.of(ten);
                case "永安里" -> List.of(seventeen);
                case "建国门", "复兴门" -> List.of(line(2, 0x005B9E));
                case "东单" -> List.of(line(5, 0xAA1760));
                case "王府井" -> List.of(line(8, 0x009B77));
                case "西单" -> List.of(line(4, 0x008891));
                case "木樨地" -> List.of(line(16, 0x76A337));
                case "军事博物馆" -> List.of(line(9, 0x95BE27));
                case "苹果园" -> List.of(line(6, 0xB38337), new Line("S1线", "Line S1", 0xB44C29));
                default -> List.of();
            };
            dense.add(new Stop(parts[0], parts[1], lines, parts[0].equals("苹果园")));
        }
        Line one = line(1, 0xC52B3E);
        ImageIO.write(canvas.render(1280, 3440, one, dense, 0), "png", out.resolve("dense.png").toFile());
        ImageIO.write(canvas.render(1408, 2688, one, dense, 0), "png", out.resolve("dense-model.png").toFile());
        System.out.println(out.toAbsolutePath());
    }
}
