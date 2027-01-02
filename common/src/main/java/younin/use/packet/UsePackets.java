package younin.use.packet;

import dev.architectury.networking.NetworkManager;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import younin.use.block.BlockPidsBj;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * PIDS 配置的服务端同步：C2S 修改 → 服务端落值 + 广播回客户端。
 *
 * <p>为什么不走 MTR 自己的 {@code PACKET_PIDS_UPDATE}：MTR 的包只带
 * messages / hideArrival / platformIds / displayPage，本模组多出来的
 * 「实时 / 首末班」开关与广告选择（类别列表 + 两个下标）没有位置放。
 * 之前是把它们偷偷编进 {@code messages[0]}/{@code messages[1]} 的隐藏标记里，
 * 服务端却从不解析、还硬编码 {@code useRealTime=true, onlyFirstLastTrain=false}，
 * 于是玩家一退出配置界面，所有设置都被冲回默认。</p>
 *
 * <p>现在这些字段直接作为独立字段随包发送，服务端拿到的就是要保存的值；
 * 落值后再主动回包给同维度的玩家，不依赖 {@code blockChanged} 是否重发 NBT。</p>
 */
public final class UsePackets {

    private UsePackets() {
    }

    public static void init() {
        // 只注册 C2S 接收器：部分服务端的 architectury 类加载与 9.2.14 不完全一致，
        // registerS2CReceiver 会 NoSuchMethodError 崩服；客户端更新一律走 BE syncData 的 NBT 同步。
        NetworkManager.registerReceiver(NetworkManager.Side.C2S, IPacket.PACKET_UPDATE_PIDS_CONFIG, UsePackets::onPidsConfigC2S);
        NetworkManager.registerReceiver(NetworkManager.Side.C2S, IPacket.PACKET_UPDATE_TIMETABLE, UsePackets::onTimetableC2S);
        NetworkManager.registerReceiver(NetworkManager.Side.C2S, IPacket.PACKET_SET_STATION_NAME_PLATFORM, UsePackets::onStationNamePlatformC2S);
        NetworkManager.registerReceiver(NetworkManager.Side.C2S, IPacket.PACKET_SET_ENTRANCE_EXIT, UsePackets::onEntranceExitC2S);
        NetworkManager.registerReceiver(NetworkManager.Side.C2S, IPacket.PACKET_SET_RAILWAY_SIGN_WALL_BJ, UsePackets::onRailwaySignWallBjC2S);
        NetworkManager.registerReceiver(NetworkManager.Side.C2S, IPacket.PACKET_SET_RAILWAY_SIGN_WALL_DOUBLE_BJ, UsePackets::onRailwaySignWallBjDoubleC2S);
    }

    /** PIDS 配置的一份完整快照（客户端 → 服务端 → 所有客户端）。 */
    private record PidsConfig(BlockPos pos, String[] messages, boolean[] hideArrival, long[] platformIds,
                              int displayPage, boolean useRealTime, boolean onlyFirstLastTrain,
                              long[] categoryIds, int categoryIndex, int advertisementIndex) {

        Set<Long> platformIdSet() {
            final Set<Long> set = new HashSet<>();
            for (final long id : platformIds) {
                set.add(id);
            }
            return set;
        }

        void write(FriendlyByteBuf buffer) {
            buffer.writeBlockPos(pos);
            buffer.writeVarInt(messages.length);
            for (final String message : messages) {
                buffer.writeUtf(message == null ? "" : message, 512);
            }
            buffer.writeVarInt(hideArrival.length);
            for (final boolean hidden : hideArrival) {
                buffer.writeBoolean(hidden);
            }
            buffer.writeVarInt(platformIds.length);
            for (final long id : platformIds) {
                buffer.writeLong(id);
            }
            buffer.writeVarInt(displayPage);
            // 以下是 MTR 的包装不下、之前被冲掉的那些字段
            buffer.writeBoolean(useRealTime);
            buffer.writeBoolean(onlyFirstLastTrain);
            buffer.writeVarInt(categoryIds.length);
            for (final long id : categoryIds) {
                buffer.writeLong(id);
            }
            buffer.writeVarInt(categoryIndex);
            buffer.writeVarInt(advertisementIndex);
        }

        static PidsConfig read(FriendlyByteBuf buffer) {
            final BlockPos pos = buffer.readBlockPos();
            final int messageCount = buffer.readVarInt();
            final String[] messages = new String[messageCount];
            for (int i = 0; i < messageCount; i++) {
                messages[i] = buffer.readUtf(512);
            }
            final int hideCount = buffer.readVarInt();
            final boolean[] hideArrival = new boolean[hideCount];
            for (int i = 0; i < hideCount; i++) {
                hideArrival[i] = buffer.readBoolean();
            }
            final int platformCount = buffer.readVarInt();
            final long[] platformIds = new long[platformCount];
            for (int i = 0; i < platformCount; i++) {
                platformIds[i] = buffer.readLong();
            }
            final int displayPage = buffer.readVarInt();
            final boolean useRealTime = buffer.readBoolean();
            final boolean onlyFirstLastTrain = buffer.readBoolean();
            final int categoryCount = buffer.readVarInt();
            final long[] categoryIds = new long[categoryCount];
            for (int i = 0; i < categoryCount; i++) {
                categoryIds[i] = buffer.readLong();
            }
            final int categoryIndex = buffer.readVarInt();
            final int advertisementIndex = buffer.readVarInt();
            return new PidsConfig(pos, messages, hideArrival, platformIds, displayPage, useRealTime,
                    onlyFirstLastTrain, categoryIds, categoryIndex, advertisementIndex);
        }
    }

    public static void sendPidsConfig(BlockPos pos, String[] messages, boolean[] hideArrival, long[] platformIds,
                                      int displayPage, boolean useRealTime, boolean onlyFirstLastTrain,
                                      long[] categoryIds, int categoryIndex, int advertisementIndex) {
        final FriendlyByteBuf buffer = new FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        new PidsConfig(pos, messages, hideArrival, platformIds, displayPage, useRealTime, onlyFirstLastTrain,
                categoryIds, categoryIndex, advertisementIndex).write(buffer);
        NetworkManager.sendToServer(IPacket.PACKET_UPDATE_PIDS_CONFIG, buffer);
    }

    private static void onPidsConfigC2S(FriendlyByteBuf buffer, NetworkManager.PacketContext context) {
        final PidsConfig config = PidsConfig.read(buffer);
        final ServerPlayer player = (ServerPlayer) context.getPlayer();
        player.server.execute(() -> {
            final ServerLevel level = player.serverLevel();
            final BlockEntity entity = level.getBlockEntity(config.pos());
            if (!(entity instanceof BlockPidsBj.TileEntityBlockPidsBj tile)) {
                return;
            }
            tile.applyConfig(config.messages(), config.hideArrival(), config.platformIdSet(), config.displayPage(),
                    config.useRealTime(), config.onlyFirstLastTrain(), config.categoryIds(),
                    config.categoryIndex(), config.advertisementIndex(), true);
            // 客户端更新由 applyConfig 内部 syncData() 的 NBT 同步下发（不再用 S2C 包广播）
        });
    }


    // ── 站名牌（北京、22号线）：选站台（pos + platformId，0=清除）──



    public static void sendStationNamePlatform(BlockPos pos, long platformId) {
        final FriendlyByteBuf buffer = new FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        buffer.writeBlockPos(pos);
        buffer.writeLong(platformId);
        NetworkManager.sendToServer(IPacket.PACKET_SET_STATION_NAME_PLATFORM, buffer);
    }

    private static void onStationNamePlatformC2S(FriendlyByteBuf buffer, NetworkManager.PacketContext context) {
        final BlockPos pos = buffer.readBlockPos();
        final long platformId = buffer.readLong();
        final ServerPlayer player = (ServerPlayer) context.getPlayer();
        player.server.execute(() -> {
            final ServerLevel level = player.serverLevel();
            final BlockEntity entity = level.getBlockEntity(pos);
            if (entity instanceof younin.use.block.BlockStationNameBj22.Tile tile) {
                // setPlatformId 内部会同步另一大半格并各自 syncData
                tile.setPlatformId(platformId);
            } else {
                younin.use.Use.LOGGER.warn("[USE] station name platform failed: no tile at {} (entity={})", pos, entity);
            }
        });
    }

    // ── 出入口站牌（北京）：设置出口字母/数字（只收 A-Z0-9，最多 3 位）──

    public static void sendEntranceExit(BlockPos pos, String exit) {
        final FriendlyByteBuf buffer = new FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        buffer.writeBlockPos(pos);
        buffer.writeUtf(exit == null ? "" : exit, 8);
        NetworkManager.sendToServer(IPacket.PACKET_SET_ENTRANCE_EXIT, buffer);
    }

    private static void onEntranceExitC2S(FriendlyByteBuf buffer, NetworkManager.PacketContext context) {
        final BlockPos pos = buffer.readBlockPos();
        final String exit = buffer.readUtf(8);
        final ServerPlayer player = (ServerPlayer) context.getPlayer();
        player.server.execute(() -> {
            final ServerLevel level = player.serverLevel();
            final BlockEntity entity = level.getBlockEntity(pos);
            if (entity instanceof younin.use.block.BlockEntranceSignBj.Tile tile) {
                tile.setExit(exit);
            } else {
                younin.use.Use.LOGGER.warn("[USE] entrance sign exit failed: no tile at {} (entity={})", pos, entity);
            }
        });
    }

    // ── 指示牌（北京、靠墙）/（北京、靠墙、双层）：标牌配置 ──

    public static void sendRailwaySignWallBj(BlockPos pos, Set<Long> selectedIds, String[] signIds) {
        final FriendlyByteBuf buffer = new FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        buffer.writeBlockPos(pos);
        buffer.writeVarInt(selectedIds.size());
        for (final long id : selectedIds) {
            buffer.writeLong(id);
        }
        buffer.writeVarInt(signIds.length);
        for (final String signId : signIds) {
            buffer.writeUtf(signId == null ? "" : signId, 512);
        }
        NetworkManager.sendToServer(IPacket.PACKET_SET_RAILWAY_SIGN_WALL_BJ, buffer);
    }

    private static void onRailwaySignWallBjC2S(FriendlyByteBuf buffer, NetworkManager.PacketContext context) {
        final BlockPos pos = buffer.readBlockPos();
        final Set<Long> selectedIds = new HashSet<>();
        final int selectedCount = buffer.readVarInt();
        for (int i = 0; i < selectedCount; i++) {
            selectedIds.add(buffer.readLong());
        }
        final String[] signIds = new String[buffer.readVarInt()];
        for (int i = 0; i < signIds.length; i++) {
            final String s = buffer.readUtf(512);
            signIds[i] = s.isEmpty() ? null : s;
        }
        final ServerPlayer player = (ServerPlayer) context.getPlayer();
        player.server.execute(() -> {
            final BlockEntity entity = player.serverLevel().getBlockEntity(pos);
            if (entity instanceof younin.use.block.BlockRailwaySignWallBj.TileSingle tile) {
                tile.setData(selectedIds, signIds);
            }
        });
    }

    public static void sendRailwaySignWallBjDouble(BlockPos pos, List<Set<Long>> selectedIdsList, String[][] signIds) {
        final FriendlyByteBuf buffer = new FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        buffer.writeBlockPos(pos);
        for (int line = 0; line < 2; line++) {
            final Set<Long> selectedIds = selectedIdsList.get(line);
            buffer.writeVarInt(selectedIds.size());
            for (final long id : selectedIds) {
                buffer.writeLong(id);
            }
        }
        for (int line = 0; line < 2; line++) {
            buffer.writeVarInt(signIds[line].length);
            for (final String signId : signIds[line]) {
                buffer.writeUtf(signId == null ? "" : signId, 512);
            }
        }
        NetworkManager.sendToServer(IPacket.PACKET_SET_RAILWAY_SIGN_WALL_DOUBLE_BJ, buffer);
    }

    private static void onRailwaySignWallBjDoubleC2S(FriendlyByteBuf buffer, NetworkManager.PacketContext context) {
        final BlockPos pos = buffer.readBlockPos();
        final List<Set<Long>> selectedIdsList = new java.util.ArrayList<>();
        for (int line = 0; line < 2; line++) {
            final Set<Long> set = new HashSet<>();
            final int count = buffer.readVarInt();
            for (int i = 0; i < count; i++) {
                set.add(buffer.readLong());
            }
            selectedIdsList.add(set);
        }
        final String[][] signIds = new String[2][];
        for (int line = 0; line < 2; line++) {
            signIds[line] = new String[buffer.readVarInt()];
            for (int i = 0; i < signIds[line].length; i++) {
                final String s = buffer.readUtf(512);
                signIds[line][i] = s.isEmpty() ? null : s;
            }
        }
        final ServerPlayer player = (ServerPlayer) context.getPlayer();
        player.server.execute(() -> {
            final BlockEntity entity = player.serverLevel().getBlockEntity(pos);
            if (entity instanceof younin.use.block.BlockRailwaySignWallBj.TileDouble tile) {
                tile.setData(selectedIdsList, signIds);
            }
        });
    }

    // ── 列车时刻表配置：pos + routeId（0=自动）+ 手填运行分钟数 ──

    public static void sendTimetableRoute(BlockPos pos, long routeId, int runMinutes) {
        final FriendlyByteBuf buffer = new FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        buffer.writeBlockPos(pos);
        buffer.writeLong(routeId);
        buffer.writeVarInt(runMinutes);
        NetworkManager.sendToServer(IPacket.PACKET_UPDATE_TIMETABLE, buffer);
    }

    private static void onTimetableC2S(FriendlyByteBuf buffer, NetworkManager.PacketContext context) {
        final BlockPos pos = buffer.readBlockPos();
        final long routeId = buffer.readLong();
        final int runMinutes = buffer.readVarInt();
        final ServerPlayer player = (ServerPlayer) context.getPlayer();
        player.server.execute(() -> {
            final ServerLevel level = player.serverLevel();
            final BlockEntity entity = level.getBlockEntity(pos);
            if (entity instanceof younin.use.block.BlockTimetableBj.Tile tile) {
                // 线路与运行时分一起写，只同步一次
                tile.applyConfig(routeId, runMinutes);
                younin.use.Use.LOGGER.info("[USE] timetable config applied on server: pos={} route={} minutes={} stored={}",
                        pos, routeId, runMinutes, tile.getRouteId());
            } else {
                younin.use.Use.LOGGER.warn("[USE] timetable config failed: no tile at {} (entity={})", pos, entity);
            }
        });
    }
}
