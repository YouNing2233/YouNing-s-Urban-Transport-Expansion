package younin.use.screen;

import mtr.client.ClientCache;
import mtr.client.ClientData;
import mtr.data.DataConverter;
import mtr.data.IGui;
import mtr.data.NameColorDataBase;
import mtr.data.Platform;
import mtr.data.RailwayData;
import mtr.data.Station;
import mtr.screen.DashboardListSelectorScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import younin.use.packet.UsePackets;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 站名牌（北京、22号线）配置界面：照搬天津站名牌的做法，直接用 MTR 自带的
 * {@link DashboardListSelectorScreen}（左侧全部站台、右侧已选、搜索框、完成按钮、单选）。
 */
public final class StationNameSelector {

    private StationNameSelector() {
    }

    public static void open(BlockPos pos, long currentPlatformId) {
        // 只列牌位所在站的站台（与 PIDS 配置界面的站台筛选一致）；站名牌是显示「本站」名的，
        // 列出全存档站台既难找也没意义。方块不在任何站内时回退为全部站台。
        final Station station = RailwayData.getStation(ClientData.STATIONS, ClientData.DATA_CACHE, pos);
        Iterable<Platform> platformPool = null;
        if (station != null && ClientData.DATA_CACHE != null) {
            try {
                platformPool = ClientData.DATA_CACHE.requestStationIdToPlatforms(station.id).values();
            } catch (Exception ignored) {
            }
        }
        if (platformPool == null) {
            // 方块不在任何站内（或站数据缺失）：回退为全部站台，保持旧行为
            platformPool = ClientData.PLATFORMS;
        }
        final List<NameColorDataBase> platforms = new ArrayList<>();
        if (platformPool != null && ClientData.DATA_CACHE != null) {
            for (final Platform platform : platformPool) {
                if (platform == null) {
                    continue;
                }
                // 同天津：站台名 + 该站台所经线路的终点站名
                final List<String> termini = new ArrayList<>();
                try {
                    final List<ClientCache.PlatformRouteDetails> details =
                            ClientData.DATA_CACHE.requestPlatformIdToRoutes(platform.id);
                    if (details != null) {
                        for (final ClientCache.PlatformRouteDetails detail : details) {
                            if (detail != null && detail.stationDetails != null && !detail.stationDetails.isEmpty()) {
                                termini.add(detail.stationDetails.get(detail.stationDetails.size() - 1).stationName);
                            }
                        }
                    }
                } catch (Exception ignored) {
                }
                platforms.add(new DataConverter(platform.id, platform.name + " " + IGui.mergeStations(termini), 0));
            }
        }
        final Set<Long> selectedIds = new HashSet<>();
        if (currentPlatformId != 0) {
            selectedIds.add(currentPlatformId);
        }
        Minecraft.getInstance().setScreen(new DashboardListSelectorScreen(() -> {
            final long platformId = selectedIds.isEmpty() ? 0L : selectedIds.iterator().next();
            UsePackets.sendStationNamePlatform(pos, platformId);
        }, platforms, selectedIds, true, false));
    }
}
