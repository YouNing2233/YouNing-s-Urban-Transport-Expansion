package younin.use.packet;

import net.minecraft.resources.ResourceLocation;
import younin.use.Use;

/** USE 自己的网络通道 ID（与天津地铁的 tjmetro:* 完全隔离）。 */
public interface IPacket {
    ResourceLocation PACKET_UPDATE_PIDS_CONFIG = new ResourceLocation(Use.MOD_ID, "update_pids_config");
    ResourceLocation PACKET_UPDATE_DISPLAY_CONFIG = new ResourceLocation(Use.MOD_ID, "update_display_config");
    ResourceLocation PACKET_OPEN_PIDS_SCREEN = new ResourceLocation(Use.MOD_ID, "open_pids_screen");
    ResourceLocation PACKET_UPDATE_PIDS_ADS_CONFIG = new ResourceLocation(Use.MOD_ID, "update_pids_ads_config");
    ResourceLocation PACKET_UPDATE_PIDS_TIANJIN_CONFIG = new ResourceLocation(Use.MOD_ID, "update_pids_config");
}
