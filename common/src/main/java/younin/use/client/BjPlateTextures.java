package younin.use.client;

import com.mojang.blaze3d.platform.NativeImage;
import mtr.client.ClientData;
import mtr.data.IGui;
import mtr.data.Platform;
import mtr.data.Route;
import mtr.data.Station;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import younin.use.Use;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static mtr.data.IGui.ARGB_BLACK;
import static mtr.data.IGui.ARGB_WHITE;

/**
 * 北京款门顶灯箱 / 玻璃线路图的动态贴图。
 *
 * <p>比例取自设计稿 {@code DOOR/门顶灯箱_预览.html}：面板高 227.5px（= 7/16 格 × 520），
 * 底部色带 11.3%；样式1 箭头 31.3%、文字 23.7%/10%；样式2 线号 17.8%/7.5%、站名 28.2%/12.2%；
 * 线路图线宽 4%、站名 45° 6.2%/4.4%、圆点 5.5%、换乘图标 15.6%、指针高 20%。</p>
 *
 * <p>站名、线路名、线路色、终点站全部通过 MTR 的 {@link ClientData} 读取，不写死任何数据。</p>
 */
public final class BjPlateTextures {

    /** 贴图像素高度：比实际显示尺寸高一倍，缩小采样后文字才不糊。 */
    public static final int PLATE_HEIGHT = 456;
    /** 每格对应的像素宽度（PX_PER_BLOCK）。 */
    public static final int PX_PER_BLOCK = 1040;

    /** 取不到线路色时的兜底。 */
    private static final int FALLBACK_BAR_COLOR = 0xFFB4642D;
    private static final int INK_COLOR = 0xFF141414;
    private static final int PASSED_COLOR = 0xFFA8A8A8;
    private static final int CURRENT_COLOR = 0xFFE60012;
    private static final int PASSED_DOT_COLOR = 0xFF6E6E6E;

    private static final long TTL_MILLIS = 60_000L;

    private static final ResourceLocation ARROW_LEFT = new ResourceLocation(Use.MOD_ID, "textures/block/arrow_left.png");
    private static final ResourceLocation ARROW_RIGHT = new ResourceLocation(Use.MOD_ID, "textures/block/arrow_right.png");
    private static final ResourceLocation TRANSFER_ICON = new ResourceLocation(Use.MOD_ID, "textures/block/transfer.png");
    private static final float ARROW_ASPECT = 104F / 79F;

    private static final Map<String, Entry> CACHE = new HashMap<>();

    private BjPlateTextures() {
    }

    private record Entry(ResourceLocation resourceLocation, long timestamp) {
    }

    private record LineInfo(String number, int color) {
    }

    // ── 样式1 · 方向牌 ─────────────────────────────────────────

    public static ResourceLocation directionArrow(long platformId, boolean hasLeft, boolean hasRight, float aspectRatio) {
        if (platformId == 0 || aspectRatio <= 0) {
            return null;
        }
        return get("bj_arrow_" + platformId + "_" + hasLeft + "_" + hasRight + "_" + aspectRatio, () -> {
            final int height = PLATE_HEIGHT;
            final int width = Math.max(1, Math.round(height * aspectRatio));
            final int contentHeight = height;

            final NativeImage image = createBoard(width, height);

            final String destinationCn = getDestinationCn(platformId);
            final String destinationEn = getDestinationEn(platformId);
            final int arrowHeight = Math.round(height * 0.313F);
            final int arrowWidth = Math.round(arrowHeight * ARROW_ASPECT);
            final int titleFontCjk = Math.round(height * 0.237F);
            final int titleFont = Math.round(height * 0.178F);
            final int englishFont = Math.round(height * 0.10F);
            final int gap = Math.round(height * 0.30F);

            final String titleText = destinationCn.isEmpty() ? "终点站" : "开往 " + destinationCn;
            final PlateText.Text title = PlateText.createWithUseFont(titleText, width, contentHeight, titleFontCjk, titleFont, 0, IGui.HorizontalAlignment.LEFT);
            final PlateText.Text english = destinationEn.isEmpty() ? PlateText.EMPTY
                    : PlateText.createWithUseFont(destinationEn, width, (int) (contentHeight * 0.32F), englishFont * 3 / 2, englishFont, 0, IGui.HorizontalAlignment.LEFT);

            final int textBlockWidth = Math.max(title.renderWidth(), english.renderWidth());
            // 两侧各自预留箭头宽度；两侧都有箭头时文字才能真正居中
            final int leftBlock = hasLeft ? arrowWidth + gap : 0;
            final int rightBlock = hasRight ? arrowWidth + gap : 0;
            final int totalWidth = leftBlock + textBlockWidth + rightBlock;
            final int startX = Math.max(0, (width - totalWidth) / 2);

            final int lineGap = Math.round(height * 0.03F);
            final int textBlockHeight = title.height() + (english.isEmpty() ? 0 : lineGap + english.height());
            final int titleTop = Math.max(0, (contentHeight - textBlockHeight) / 2);
            final int textX = startX + leftBlock;

            if (hasLeft) {
                blitArrow(image, startX, (contentHeight - arrowHeight) / 2, arrowWidth, arrowHeight, false);
            }
            if (hasRight) {
                blitArrow(image, startX + leftBlock + textBlockWidth + gap, (contentHeight - arrowHeight) / 2, arrowWidth, arrowHeight, true);
            }

            PlateText.drawString(image, title, textX, titleTop, IGui.HorizontalAlignment.LEFT, IGui.VerticalAlignment.TOP, 0, INK_COLOR, false);
            if (!english.isEmpty()) {
                PlateText.drawString(image, english, textX, titleTop + title.height() + lineGap, IGui.HorizontalAlignment.LEFT, IGui.VerticalAlignment.TOP, 0, INK_COLOR, false);
            }
            return image;
        });
    }

    // ── 样式2 · 站名牌 ─────────────────────────────────────────

    public static ResourceLocation stationNamePlate(long platformId, float aspectRatio) {
        if (platformId == 0 || aspectRatio <= 0) {
            return null;
        }
        // key 带 v2：文案改为「N号线」后需要让旧缓存失效（缓存不在重启时自动清空）
        return get("bj_station_v2_" + platformId + "_" + aspectRatio, () -> {
            final int height = PLATE_HEIGHT;
            final int width = Math.max(1, Math.round(height * aspectRatio));
            final int contentHeight = height;

            final NativeImage image = createBoard(width, height);

            final String stationCn = getStationNameCn(platformId);
            final String stationEn = getStationNameEn(platformId);
            final LineInfo mainLine = getMainLine(platformId);
            final String lineNumber = mainLine == null ? "" : mainLine.number;
            // 站名牌上的中文线路标识要带「号线」二字（如「11号线」），英文为「Line 11」
            final String lineName = lineNumber.isEmpty() ? "" : lineNumber + "号线";
            final String lineNameEn = lineNumber.isEmpty() ? "" : "Line " + lineNumber;
            final int lineColor = mainLine == null ? FALLBACK_BAR_COLOR : mainLine.color();

            final int badgeFontCjk = Math.round(height * 0.178F);
            final int badgeFont = Math.round(height * 0.128F);
            final int badgeEnglishFont = Math.round(height * 0.075F);
            final int nameFontCjk = Math.round(height * 0.282F);
            final int nameFont = Math.round(height * 0.226F);
            final int nameEnglishFont = Math.round(height * 0.122F);
            final int gap = Math.round(height * 0.40F);

            final PlateText.Text badge = PlateText.createWithUseFont(lineName, width, contentHeight, badgeFontCjk, badgeFont, 0, IGui.HorizontalAlignment.CENTER);
            final PlateText.Text badgeEn = PlateText.createWithUseFont(lineNameEn, width, contentHeight, badgeEnglishFont * 3 / 2, badgeEnglishFont, 0, IGui.HorizontalAlignment.CENTER);
            final PlateText.Text nameCn = PlateText.createWithUseFont(stationCn, width, contentHeight, nameFontCjk, nameFont, 0, IGui.HorizontalAlignment.CENTER);
            final PlateText.Text nameEn = PlateText.createWithUseFont(stationEn, width, (int) (contentHeight * 0.4F), nameEnglishFont * 3 / 2, nameEnglishFont, 0, IGui.HorizontalAlignment.CENTER);

            final int badgeWidth = Math.max(badge.renderWidth(), badgeEn.renderWidth());
            final int nameWidth = Math.max(nameCn.renderWidth(), nameEn.renderWidth());
            final int totalWidth = badgeWidth * 2 + nameWidth + gap * 2;
            final int startX = Math.max(0, (width - totalWidth) / 2);

            final int badgeGap = Math.round(height * 0.02F);
            final int badgeBlockHeight = badge.height() + badgeGap + badgeEn.height();
            final int badgeTop = Math.max(0, (contentHeight - badgeBlockHeight) / 2);

            final int nameGap = Math.round(height * 0.025F);
            final int nameBlockHeight = nameCn.height() + nameGap + nameEn.height();
            final int nameTop = Math.max(0, (contentHeight - nameBlockHeight) / 2);

            final int leftBadgeX = startX;
            PlateText.drawString(image, badge, leftBadgeX, badgeTop, IGui.HorizontalAlignment.LEFT, IGui.VerticalAlignment.TOP, 0, lineColor, false);
            PlateText.drawString(image, badgeEn, leftBadgeX, badgeTop + badge.height() + badgeGap, IGui.HorizontalAlignment.LEFT, IGui.VerticalAlignment.TOP, 0, lineColor, false);

            final int nameX = startX + badgeWidth + gap;
            PlateText.drawString(image, nameCn, nameX, nameTop, IGui.HorizontalAlignment.LEFT, IGui.VerticalAlignment.TOP, 0, INK_COLOR, false);
            PlateText.drawString(image, nameEn, nameX, nameTop + nameCn.height() + nameGap, IGui.HorizontalAlignment.LEFT, IGui.VerticalAlignment.TOP, 0, INK_COLOR, false);

            final int rightBadgeX = nameX + nameWidth + gap;
            PlateText.drawString(image, badge, rightBadgeX, badgeTop, IGui.HorizontalAlignment.LEFT, IGui.VerticalAlignment.TOP, 0, lineColor, false);
            PlateText.drawString(image, badgeEn, rightBadgeX, badgeTop + badge.height() + badgeGap, IGui.HorizontalAlignment.LEFT, IGui.VerticalAlignment.TOP, 0, lineColor, false);

            return image;
        });
    }

    // ── 线路图 ─────────────────────────────────────────────────

    /**
     * 线路图：横跨 {@code blocks} 块吊板的一整幅图，渲染器按块切 UV。
     *
     * @param flip 行进方向朝右（刷子切到右箭头 arrow_direction==2 时生效）。
     *             对齐 MTR 原生 {@code RouteMapGenerator.generateRouteMap} 的语义：
     *             默认（无箭头 / 左箭头）行进方向朝左——前方站画在左边、终点在最左，已驶过站（灰）在右；
     *             flip 时整幅镜像，前方站画在右边。
     */
    public static ResourceLocation routeMap(long platformId, int blocks, boolean flip) {
        final Route route = findRoute(platformId);
        if (route == null || blocks < 1) {
            return null;
        }
        return get("bj_route_" + platformId + "_" + blocks + "_" + flip + "_" + routeFingerprint(route), () -> {
            final int height = PLATE_HEIGHT;
            final int width = PX_PER_BLOCK * blocks;
            final int contentHeight = height;

            final NativeImage image = createBoard(width, height);

            final int count = route.platformIds.size();
            if (count <= 0) {
                return image;
            }

            final float x0 = width * 0.075F;
            final float x1 = width * 0.925F;
            final float centerY = contentHeight * 0.68F;
            final float step = count > 1 ? (x1 - x0) / (count - 1) : 0;
            final float railHeight = height * 0.058F;
            final float dotSize = height * 0.085F;
            final float iconSize = height * 0.156F;
            final int nameFontCjk = Math.round(height * 0.100F);
            final int nameFont = Math.round(height * 0.050F);

            // 轨道线
            PlateText.drawLine(image, x0, centerY, x1, centerY, railHeight, ARGB_BLACK | route.color);

            int currentIndex = -1;
            for (int i = 0; i < count; i++) {
                if (route.platformIds.get(i).platformId == platformId) {
                    currentIndex = i;
                    break;
                }
            }

            // 站名按可用间距自动隔站标注
            final float nameSpan = nameFontCjk * 5.5F;
            final int skip = Math.max(1, (int) Math.ceil(nameSpan * 0.85F / Math.max(1F, step)));
            for (int i = 0; i < count; i++) {
                final long pid = route.platformIds.get(i).platformId;
                // 行进方向对齐 MTR：默认朝左（终点在左、已过站灰色在右），flip（右箭头）时镜像朝右
                final float x = flip ? x0 + step * i : x1 - step * i;
                // 换乘 = 除本线外还有别的线路；同一条线的上下行两个 Route 不算换乘（避免"自己换乘自己"）
                final List<LineInfo> otherLines = getOtherLines(pid, route);
                final boolean isTransfer = !otherLines.isEmpty();

                // 指针只画其他线路，不含本线：当前是 11 号线时显示"换乘 1 号线"，不再显示"11/1"
                if (isTransfer) {
                    drawPointer(image, x, centerY, otherLines, height, dotSize);
                }

                if (isTransfer) {
                    try {
                        PlateText.blit(image, TRANSFER_ICON, Math.round(x - iconSize / 2), Math.round(centerY - iconSize / 2), Math.round(iconSize), Math.round(iconSize));
                    } catch (Exception e) {
                        Use.LOGGER.warn("Unable to draw the transfer icon", e);
                    }
                } else if (i == currentIndex) {
                    PlateText.fillCircle(image, x, centerY, dotSize * 0.62F, CURRENT_COLOR);
                    PlateText.fillCircle(image, x, centerY, dotSize * 0.62F - Math.max(2, height * 0.013F), ARGB_WHITE);
                } else if (currentIndex >= 0 && i < currentIndex) {
                    PlateText.fillCircle(image, x, centerY, dotSize / 2, PASSED_DOT_COLOR);
                } else {
                    PlateText.fillCircle(image, x, centerY, dotSize / 2, INK_COLOR);
                    PlateText.fillCircle(image, x, centerY, dotSize / 2 - Math.max(1, height * 0.011F), ARGB_WHITE);
                }

                if (i % skip == 0 || isTransfer || i == currentIndex) {
                    final int color = i == currentIndex ? CURRENT_COLOR
                            : (currentIndex >= 0 && i < currentIndex ? PASSED_COLOR : INK_COLOR);
                    // 不再按包围盒压缩字号（之前 6 字站名被压到 6.8%，看起来"字号始终不变"）；
                    // 宽度上限放到整幅宽、高度给足，让 15% 真正生效
                    final float anchorY = centerY - height * 0.185F;
                    final int maxNameWidth = width;
                    final int maxNameHeight = Math.max(24, Math.round(anchorY * 1.6F));
                    final PlateText.Text text = PlateText.createWithUseFont(getStationName(pid), maxNameWidth, maxNameHeight, nameFontCjk, nameFont, 0, IGui.HorizontalAlignment.LEFT);
                    // 起点再向站点左上方偏移，45° 斜排不压线、也不从右侧出界
                    PlateText.drawStringRotated(image, text, x - height * 0.030F, anchorY, 45, color);
                }
            }

            return image;
        });
    }

    /** 换乘指针：多块并排组成一个整体收尖的指针，单条更宽。 */
    private static void drawPointer(NativeImage image, float centerX, float centerY, List<LineInfo> lines, int height, float dotSize) {
        final int count = lines.size();
        final float unit = count == 1 ? height * 0.072F : height * 0.056F;
        final float totalWidth = unit * count;
        final float left = centerX - totalWidth / 2F;
        final float top = centerY + dotSize * 0.28F;
        final float pointerHeight = height * 0.200F;
        final float tipStart = 0.82F;
        final float baseBottom = top + pointerHeight * tipStart;
        final float tipBottom = top + pointerHeight;

        for (int i = 0; i < count; i++) {
            final float segmentLeft = left + i * unit;
            final int color = lines.get(i).color();

            // 矩形主体
            PlateText.fillRect(image, Math.round(segmentLeft), Math.round(top), Math.round(unit), Math.max(1, Math.round(baseBottom - top)), color);

            // 收尖部分：按列计算该列的底边，延续本段颜色
            for (int px = (int) Math.floor(segmentLeft); px < (int) Math.ceil(segmentLeft + unit); px++) {
                final float relative = (px + 0.5F - left) / totalWidth;
                final float columnBottom = baseBottom + (1F - Math.abs(relative - 0.5F) * 2F) * (tipBottom - baseBottom);
                for (int py = (int) Math.floor(baseBottom); py < (int) Math.ceil(columnBottom); py++) {
                    PlateText.drawPixelSafe(image, px, py, color);
                }
            }

            // 白字线号
            final int numberFont = Math.round(height * 0.040F);
            final PlateText.Text number = PlateText.createWithUseFont(lines.get(i).number(), Math.round(unit), Math.round(pointerHeight), numberFont * 3 / 2, numberFont, 0, IGui.HorizontalAlignment.CENTER);
            PlateText.drawString(image, number, Math.round(segmentLeft + unit / 2), Math.round(top + pointerHeight * 0.35F), IGui.HorizontalAlignment.CENTER, IGui.VerticalAlignment.TOP, 0, ARGB_WHITE, false);
        }

        // 指针下方两行文字：换乘 X/Y 号线 + Transfer to Line X/Y
        final StringBuilder cjk = new StringBuilder();
        final StringBuilder latin = new StringBuilder();
        for (int i = 0; i < count; i++) {
            if (i > 0) {
                cjk.append('/');
                latin.append('/');
            }
            cjk.append(lines.get(i).number());
            latin.append(lines.get(i).number());
        }
        final int labelFont = Math.round(height * 0.034F);
        final int labelFontEn = Math.round(height * 0.026F);
        final float labelTop = tipBottom + height * 0.008F;

        final PlateText.Text labelCn = PlateText.createWithUseFont("换乘 " + cjk + " 号线", (int) (totalWidth * 4.5F), Math.round(height * 0.06F), labelFont, labelFont * 3 / 4, 0, IGui.HorizontalAlignment.CENTER);
        PlateText.drawString(image, labelCn, Math.round(centerX), Math.round(labelTop), IGui.HorizontalAlignment.CENTER, IGui.VerticalAlignment.TOP, 0, INK_COLOR, false);

        final PlateText.Text labelEn = PlateText.createWithUseFont("Transfer to Line " + latin, (int) (totalWidth * 4.5F), Math.round(height * 0.05F), labelFontEn * 3 / 2, labelFontEn, 0, IGui.HorizontalAlignment.CENTER);
        PlateText.drawString(image, labelEn, Math.round(centerX), Math.round(labelTop + labelFont + height * 0.008F), IGui.HorizontalAlignment.CENTER, IGui.VerticalAlignment.TOP, 0, INK_COLOR, false);
    }

    // ── 数据读取（全部走 MTR API）──────────────────────────────

    /**
     * 线路数据指纹：站数 + 每站站名。线路被增删站或改站名后指纹变化，
     * 缓存 key 随之变化，贴图会自动重建，不需要等 60 秒过期。
     */
    private static String routeFingerprint(Route route) {
        int hash = route.platformIds.size() * 31 + (route.name == null ? 0 : route.name.hashCode());
        for (int i = 0; i < route.platformIds.size(); i++) {
            final Station station = ClientData.DATA_CACHE.platformIdToStation.get(route.platformIds.get(i).platformId);
            hash = hash * 31 + (station == null || station.name == null ? 0 : station.name.hashCode());
        }
        return route.id + "_" + Integer.toHexString(hash);
    }

    /**
     * 选线路：照抄 TJM {@code getRouteStream} 的规则——排除隐藏线路，按线路色排序，
     * 优先选「当前站不是该线终点」的线路，避免一站台多线路时取到错误的那条。
     */
    private static Route findRoute(long platformId) {
        final List<Route> candidates = new ArrayList<>();
        final List<Route> terminating = new ArrayList<>();
        for (Route route : ClientData.ROUTES) {
            if (!route.containsPlatformId(platformId) || route.isHidden) {
                continue;
            }
            final int index = route.getPlatformIdIndex(platformId);
            if (index >= 0 && index < route.platformIds.size() - 1) {
                candidates.add(route);
            } else {
                terminating.add(route);
            }
        }
        final List<Route> pool = candidates.isEmpty() ? terminating : candidates;
        if (pool.isEmpty()) {
            return null;
        }
        pool.sort((a, b) -> a.color == b.color ? a.compareTo(b) : a.color - b.color);
        return pool.get(0);
    }

    private static String getStationName(long platformId) {
        final Station station = ClientData.DATA_CACHE.platformIdToStation.get(platformId);
        return station == null || station.name == null ? "" : station.name;
    }

    private static String getStationNameCn(long platformId) {
        return firstPart(getStationName(platformId));
    }

    private static String getStationNameEn(long platformId) {
        return secondPart(getStationName(platformId));
    }

    private static String getDestination(long platformId) {
        for (Route route : ClientData.ROUTES) {
            if (!route.containsPlatformId(platformId)) {
                continue;
            }
            final int index = route.getPlatformIdIndex(platformId);
            if (index < 0) {
                continue;
            }
            String destination = route.getDestination(index);
            if (destination == null || destination.isEmpty()) {
                final Station terminus = ClientData.DATA_CACHE.platformIdToStation.get(route.platformIds.get(route.platformIds.size() - 1).platformId);
                destination = terminus == null ? "" : terminus.name;
            }
            if (destination != null && !destination.isEmpty()) {
                return destination;
            }
        }
        return "";
    }

    private static String getDestinationCn(long platformId) {
        return firstPart(getDestination(platformId));
    }

    private static String getDestinationEn(long platformId) {
        final String english = secondPart(getDestination(platformId));
        return english.isEmpty() ? "" : "To " + english;
    }

    private static LineInfo getMainLine(long platformId) {
        final List<LineInfo> lines = getTransferLines(platformId);
        return lines.isEmpty() ? null : lines.get(0);
    }

    /**
     * 该站（不含本线）可换乘的其他线路（按线号去重）。
     *
     * <p>换乘按<strong>站</strong>判定，与 MTR 原生 {@code RouteMapGenerator.getInterchangeRoutes}
     * 一致：换乘站各线路有各自的站台（站台 id 不同），按站台 id 用 {@code containsPlatformId}
     * 过滤永远查不到其他线路，换乘指针会整幅消失。因此先取本站全部站台 id，
     * 再遍历线路看是否经过其中任意一个站台。</p>
     */
    private static List<LineInfo> getOtherLines(long platformId, Route currentRoute) {
        final List<LineInfo> result = new ArrayList<>();
        final Station station = ClientData.DATA_CACHE.platformIdToStation.get(platformId);
        if (station == null) {
            return result;
        }
        final Set<Long> stationPlatformIds = new HashSet<>();
        final Map<Long, Platform> stationPlatforms = ClientData.DATA_CACHE.requestStationIdToPlatforms(station.id);
        if (stationPlatforms != null) {
            for (final Platform platform : stationPlatforms.values()) {
                stationPlatformIds.add(platform.id);
            }
        }
        final String currentNumber = toLineNumber(currentRoute.name);
        for (Route route : ClientData.ROUTES) {
            if (route.isHidden) {
                continue;
            }
            boolean servesStation = false;
            for (final long pid : stationPlatformIds) {
                if (route.containsPlatformId(pid)) {
                    servesStation = true;
                    break;
                }
            }
            if (!servesStation) {
                continue;
            }
            final String number = toLineNumber(route.name);
            // 同一条线（上下行两个 Route、id 不同但线号相同）不算换乘
            if (number.equals(currentNumber)) {
                continue;
            }
            boolean duplicate = false;
            for (LineInfo existing : result) {
                if (existing.number().equals(number)) {
                    duplicate = true;
                    break;
                }
            }
            if (!duplicate) {
                result.add(new LineInfo(number, ARGB_BLACK | route.color));
            }
        }
        return result;
    }

    /**
     * 经过该站台的所有线路（含本线），<strong>按线号去重</strong>。
     *
     * <p>MTR 里同一条线常存在上下行两个 Route 对象，若按「线号+颜色」去重，
     * 同一站台会凑出两条同名线路，表现为「自己换乘自己」。</p>
     */
    private static List<LineInfo> getTransferLines(long platformId) {
        final List<LineInfo> result = new ArrayList<>();
        final java.util.Set<String> seen = new java.util.HashSet<>();
        for (Route route : ClientData.ROUTES) {
            if (!route.containsPlatformId(platformId)) {
                continue;
            }
            final String name = route.name == null ? "" : route.name;
            final String number = toLineNumber(name);
            final String key = number.isEmpty() ? name : number;
            if (key.isEmpty() || !seen.add(key)) {
                continue;
            }
            result.add(new LineInfo(key, ARGB_BLACK | route.color));
        }
        return result;
    }

    private static String extractNumber(String name) {
        final StringBuilder digits = new StringBuilder();
        for (int i = 0; i < name.length(); i++) {
            final char c = name.charAt(i);
            if (c >= '0' && c <= '9') {
                digits.append(c);
            }
        }
        return digits.toString();
    }

    /** 线路号：优先取阿拉伯数字；纯中文数字（"一号线"）则转换，避免显示成 "一号线 号线"。 */
    private static String toLineNumber(String name) {
        final String cjk = firstPart(name);
        final String digits = extractNumber(cjk);
        if (!digits.isEmpty()) {
            return digits;
        }
        return convertChineseNumber(cjk);
    }

    /** "一号线"→1、"十一号线"→11、"二十一号线"→21；解析失败时原样返回。 */
    private static String convertChineseNumber(String text) {
        final String table = "一二三四五六七八九";
        final int hao = text.indexOf('号');
        final String part = hao > 0 ? text.substring(0, hao) : text;
        if (part.isEmpty()) {
            return text;
        }
        final int ten = part.indexOf('十');
        if (ten < 0) {
            final int digit = table.indexOf(part.charAt(0));
            return digit >= 0 ? String.valueOf(digit + 1) : text;
        }
        int value = 0;
        if (ten > 0) {
            final int digit = table.indexOf(part.charAt(0));
            if (digit < 0) {
                return text;
            }
            value += (digit + 1) * 10;
        } else {
            value += 10;
        }
        if (ten + 1 < part.length()) {
            final int digit = table.indexOf(part.charAt(ten + 1));
            if (digit >= 0) {
                value += digit + 1;
            }
        }
        return String.valueOf(value);
    }

    private static String firstPart(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        final int index = text.indexOf('|');
        return index < 0 ? text : text.substring(0, index);
    }

    private static String secondPart(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        final int index = text.indexOf('|');
        return index < 0 || index + 1 >= text.length() ? "" : text.substring(index + 1);
    }

    // ── 绘制辅助与缓存 ─────────────────────────────────────────

    private static NativeImage createBoard(int width, int height) {
        final NativeImage image = new NativeImage(NativeImage.Format.RGBA, width, height, false);
        PlateText.fill(image, ARGB_WHITE);
        return image;
    }

    private static void blitArrow(NativeImage image, int x, int y, int width, int height, boolean right) {
        try {
            PlateText.blit(image, right ? ARROW_RIGHT : ARROW_LEFT, x, y, width, height);
        } catch (Exception e) {
            Use.LOGGER.warn("Unable to draw the Beijing plate arrow", e);
        }
    }

    private static ResourceLocation get(String key, java.util.function.Supplier<NativeImage> supplier) {
        final long now = System.currentTimeMillis();
        final Entry cached = CACHE.get(key);
        if (cached != null && now - cached.timestamp() < TTL_MILLIS) {
            return cached.resourceLocation();
        }

        final NativeImage image;
        try {
            image = supplier.get();
        } catch (Exception e) {
            Use.LOGGER.warn("Unable to generate the Beijing plate texture {}", key, e);
            return null;
        }

        if (image == null) {
            return null;
        }

        final ResourceLocation resourceLocation = new ResourceLocation(Use.MOD_ID, "dynamic/bj_plate_" + Integer.toHexString(key.hashCode()));
        final DynamicTexture texture = new DynamicTexture(image);
        texture.setFilter(false, false);
        Minecraft.getInstance().getTextureManager().register(resourceLocation, texture);
        CACHE.put(key, new Entry(resourceLocation, now));
        return resourceLocation;
    }

    /** 清空缓存（资源重载时调用）。 */
    public static void clear() {
        for (Entry entry : CACHE.values()) {
            Minecraft.getInstance().getTextureManager().release(entry.resourceLocation());
        }
        CACHE.clear();
    }
}
