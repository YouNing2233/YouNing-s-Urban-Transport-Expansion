package younin.use.packet;

import net.minecraft.resources.ResourceLocation;
import younin.use.Use;

/** USE 自己的网络通道 ID（与天津地铁的 tjmetro:* 完全隔离）。 */
public interface IPacket {
    ResourceLocation PACKET_UPDATE_PIDS_CONFIG = new ResourceLocation(Use.MOD_ID, "update_pids_config");
    ResourceLocation PACKET_OPEN_PIDS_SCREEN = new ResourceLocation(Use.MOD_ID, "open_pids_screen");
    ResourceLocation PACKET_UPDATE_PIDS_ADS_CONFIG = new ResourceLocation(Use.MOD_ID, "update_pids_ads_config");
    ResourceLocation PACKET_UPDATE_TIMETABLE = new ResourceLocation(Use.MOD_ID, "update_timetable");
    ResourceLocation PACKET_SET_ENTRANCE_EXIT = new ResourceLocation(Use.MOD_ID, "set_entrance_exit");
    ResourceLocation PACKET_SET_STATION_NAME_PLATFORM = new ResourceLocation(Use.MOD_ID, "set_station_name_platform");
    ResourceLocation PACKET_SET_RAILWAY_SIGN_WALL_BJ = new ResourceLocation(Use.MOD_ID, "set_railway_sign_wall_bj");
    ResourceLocation PACKET_SET_RAILWAY_SIGN_WALL_DOUBLE_BJ = new ResourceLocation(Use.MOD_ID, "set_railway_sign_wall_double_bj");
}
