package younin.use.packet;

import dev.architectury.networking.NetworkManager;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import younin.use.block.BlockDisplayWall;

/** 显示屏的服务端同步：C2S 修改 → 服务端写方块实体（setChanged + syncData 广播给附近玩家）。 */
public final class UsePackets {

    private UsePackets() {
    }

    public static void init() {
        NetworkManager.registerReceiver(NetworkManager.Side.C2S, IPacket.PACKET_UPDATE_DISPLAY_CONFIG, UsePackets::onDisplayConfigC2S);
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, IPacket.PACKET_UPDATE_DISPLAY_CONFIG, UsePackets::onDisplayConfigS2C);
        NetworkManager.registerReceiver(NetworkManager.Side.C2S, IPacket.PACKET_UPDATE_PIDS_CONFIG, UsePackets::onPidsConfigC2S);
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, IPacket.PACKET_UPDATE_PIDS_CONFIG, UsePackets::onPidsConfigS2C);
    }

    public static void sendDisplayConfig(BlockPos pos, String text, int textColor, int bgColor) {
        final FriendlyByteBuf buffer = new FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        buffer.writeBlockPos(pos);
        buffer.writeUtf(text, 64);
        buffer.writeInt(textColor);
        buffer.writeInt(bgColor);
        NetworkManager.sendToServer(IPacket.PACKET_UPDATE_DISPLAY_CONFIG, buffer);
    }

    public static void sendPidsConfig(BlockPos pos, String[] messages, boolean[] hideArrival, long[] platformIds, int displayPage) {
        final FriendlyByteBuf buffer = new FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        buffer.writeBlockPos(pos);
        buffer.writeVarInt(messages.length);
        for (String message : messages) {
            buffer.writeUtf(message == null ? "" : message, 512);
        }
        buffer.writeVarInt(hideArrival.length);
        for (boolean hidden : hideArrival) {
            buffer.writeBoolean(hidden);
        }
        buffer.writeVarInt(platformIds.length);
        for (long id : platformIds) {
            buffer.writeLong(id);
        }
        buffer.writeVarInt(displayPage);
        NetworkManager.sendToServer(IPacket.PACKET_UPDATE_PIDS_CONFIG, buffer);
    }

    private static void onPidsConfigC2S(FriendlyByteBuf buffer, NetworkManager.PacketContext context) {
        final BlockPos pos = buffer.readBlockPos();
        final int msgCount = buffer.readVarInt();
        final String[] messages = new String[msgCount];
        for (int i = 0; i < msgCount; i++) {
            messages[i] = buffer.readUtf(512);
        }
        final int hideCount = buffer.readVarInt();
        final boolean[] hideArrival = new boolean[hideCount];
        for (int i = 0; i < hideCount; i++) {
            hideArrival[i] = buffer.readBoolean();
        }
        final int count = buffer.readVarInt();
        final java.util.Set<Long> platformIds = new java.util.HashSet<>();
        for (int i = 0; i < count; i++) {
            platformIds.add(buffer.readLong());
        }
        final int displayPage = buffer.readVarInt();
        final ServerPlayer player = (ServerPlayer) context.getPlayer();
        player.server.execute(() -> {
            final ServerLevel level = player.serverLevel();
            final BlockEntity entity = level.getBlockEntity(pos);
            if (entity instanceof younin.use.block.BlockPidsBj.TileEntityBlockPidsBj tile) {
                tile.setData(messages, hideArrival, platformIds, displayPage, true, false);
            }
        });
    }

    private static void onPidsConfigS2C(FriendlyByteBuf buffer, NetworkManager.PacketContext context) {
        final BlockPos pos = buffer.readBlockPos();
        final int msgCount = buffer.readVarInt();
        final String[] messages = new String[msgCount];
        for (int i = 0; i < msgCount; i++) {
            messages[i] = buffer.readUtf(512);
        }
        final int hideCount = buffer.readVarInt();
        final boolean[] hideArrival = new boolean[hideCount];
        for (int i = 0; i < hideCount; i++) {
            hideArrival[i] = buffer.readBoolean();
        }
        final int count = buffer.readVarInt();
        final java.util.Set<Long> platformIds = new java.util.HashSet<>();
        for (int i = 0; i < count; i++) {
            platformIds.add(buffer.readLong());
        }
        final int displayPage = buffer.readVarInt();
        context.queue(() -> {
            if (net.minecraft.client.Minecraft.getInstance().level != null
                    && net.minecraft.client.Minecraft.getInstance().level.getBlockEntity(pos) instanceof younin.use.block.BlockPidsBj.TileEntityBlockPidsBj tile) {
                tile.setData(messages, hideArrival, platformIds, displayPage, true, false);
            }
        });
    }

    private static void onDisplayConfigC2S(FriendlyByteBuf buffer, NetworkManager.PacketContext context) {
        final BlockPos pos = buffer.readBlockPos();
        final String text = buffer.readUtf(64);
        final int textColor = buffer.readInt();
        final int bgColor = buffer.readInt();
        final ServerPlayer player = (ServerPlayer) context.getPlayer();
        player.server.execute(() -> {
            final ServerLevel level = player.serverLevel();
            final BlockEntity entity = level.getBlockEntity(pos);
            if (entity instanceof BlockDisplayWall.Tile tile) {
                tile.setData(text, textColor, bgColor);
            }
        });
    }

    private static void onDisplayConfigS2C(FriendlyByteBuf buffer, NetworkManager.PacketContext context) {
        final BlockPos pos = buffer.readBlockPos();
        final String text = buffer.readUtf(64);
        final int textColor = buffer.readInt();
        final int bgColor = buffer.readInt();
        context.queue(() -> {
            if (net.minecraft.client.Minecraft.getInstance().level != null
                    && net.minecraft.client.Minecraft.getInstance().level.getBlockEntity(pos) instanceof BlockDisplayWall.Tile tile) {
                tile.setDataClient(text, textColor, bgColor);
            }
        });
    }
}
