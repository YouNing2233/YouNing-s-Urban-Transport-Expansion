package younin.use.screen;

import mtr.client.ClientCache;
import mtr.client.ClientData;
import mtr.data.DataConverter;
import mtr.data.IGui;
import mtr.data.NameColorDataBase;
import mtr.data.Platform;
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
        final List<NameColorDataBase> platforms = new ArrayList<>();
        if (ClientData.PLATFORMS != null && ClientData.DATA_CACHE != null) {
            for (final Platform platform : ClientData.PLATFORMS) {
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
