/*
 * 移植自天津地铁 MTR3 适配版（Tianjin Metro MTR3 Adapted Edition）
 * 原作者：ZiYueCommentary 及贡献者；本文件为 MIT 许可下的二次修改。
 * 原文件：block/BlockPIDSTianjin.java
 */
package younin.use.block;

import mtr.block.BlockPIDSBaseHorizontal;
import mtr.block.IBlock;
import mtr.data.IPIDS;
import mtr.Items;
import mtr.mappings.BlockEntityMapper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import younin.use.UseBlockEntityTypes;
import younin.use.UseItems;
import mtr.client.ClientData;
import younin.use.client.ScrollingText;

import java.util.HashMap;
import java.util.Map;

/**
 * PIDS (Passenger Information Display System) — Tianjin Metro.
 * Double-sided screen displaying next/following train arrivals and an advertisement area.
 *
 * <p>Port of {@code BlockPidsBj} from the upstream Mapping API implementation.
 * Adapted to the non-Mapping MTR 1.20.1 API used by this Architectury project.</p>
 *
 * <p>Phase 1: block + base BlockEntity skeleton, inheriting MTR's
 * {@code IPIDS.TileEntityPIDS} for messages/platformIds and extending it with
 * the custom fields the original mod uses (categories, advertisements, scrolling text).
 * The {@code ScrollingText} and {@code ClientCache} dependencies are wired in
 * the {@code BlockEntity} but not used yet; the custom render in a later phase will
 * call them.</p>
 *
 * @author ZiYueCommentary (original Mapping-API implementation)
 * @author __Lingxii__ (Architectury multi-platform port)
 */
public class BlockPidsBj extends BlockPIDSBaseHorizontal {

    /**
     * Map of advertisement categories, loaded from {@code pids_tianjin_ads.json} at
     * client startup. Keyed by the long ID of the category.
     */
    public static final Map<Long, Category> CATEGORIES = new HashMap<>();

    public BlockPidsBj() {
        super();
    }

    public boolean canStoreData(BlockGetter world, BlockPos pos) {
        final Direction facing = IBlock.getStatePropertySafe(world, pos, net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING);
        return facing == Direction.NORTH || facing == Direction.EAST;
    }

    public BlockPos getBlockPosWithData(BlockGetter world, BlockPos pos) {
        if (canStoreData(world, pos)) {
            return pos;
        } else {
            return pos.relative(IBlock.getStatePropertySafe(world, pos, net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING));
        }
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter blockGetter, BlockPos pos, CollisionContext collisionContext) {
        return Shapes.block();
    }

    @Override
    public VoxelShape getOcclusionShape(BlockState state, BlockGetter blockGetter, BlockPos pos) {
        return Shapes.empty();
    }

    @Override
    public BlockEntityMapper createBlockEntity(BlockPos pos, BlockState state) {
        return new TileEntityBlockPidsBj(pos, state);
    }

    @Override
    public InteractionResult use(BlockState state, net.minecraft.world.level.Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        final BlockPos dataPos = getBlockPosWithData(world, pos);
        final net.minecraft.world.level.block.entity.BlockEntity be = world.getBlockEntity(dataPos);
        if (!(be instanceof TileEntityBlockPidsBj entity)) return InteractionResult.PASS;

        // 只有手持 MTR 刷子右键才打开配置界面（否则会挡住方块放置，例如显示屏柱）
        if (player.getItemInHand(hand).is(mtr.Items.BRUSH.get())) {
            if (world.isClientSide) {
                // 配置存在「存数据」的那一半方块上，界面必须拿数据坐标去找 BlockEntity
                net.minecraft.client.Minecraft.getInstance().setScreen(new younin.use.screen.PidsBjConfigScreen(dataPos));
            } else {
                entity.setChanged();
            }
            return InteractionResult.SUCCESS;
        }

        // URL click: send advertisement URL as clickable chat message
        if (entity.advertisement != null && entity.advertisement.url() != null) {
            if (!world.isClientSide) {
                final String url = entity.advertisement.url();
                final net.minecraft.network.chat.MutableComponent link = net.minecraft.network.chat.Component.literal(url)
                        .setStyle(net.minecraft.network.chat.Style.EMPTY
                                .withClickEvent(new net.minecraft.network.chat.ClickEvent(net.minecraft.network.chat.ClickEvent.Action.OPEN_URL, url))
                                .withUnderlined(true));
                player.sendSystemMessage(net.minecraft.network.chat.Component.translatable("chat.use.ad_link", link));
            }
            return InteractionResult.SUCCESS;
        }

        return InteractionResult.PASS;
    }

    /**
     * Server-side block entity holding PIDS configuration and the queued advertisement.
     * Inherits MTR's base PIDS storage ({@code messages}, {@code hideArrival},
     * {@code platformIds}, {@code displayPage}) and adds the tianjin-specific fields
     * (categories, categoryIndex, advertisementIndex, current advertisement).
     *
     * <p>Phase 1 only sets up data fields; the {@code ScrollingText} field is reserved
     * for the custom renderer in a later phase.</p>
     */
    public static class TileEntityBlockPidsBj extends IPIDS.TileEntityPIDS {

        protected final LongAdderList categories = new LongAdderList();
        protected int categoryIndex;
        protected int advertisementIndex;
        public BlockPidsBj.Advertisement advertisement;
        public final ScrollingText scrollingText;
        /**
         * Slim ticker bar used by the Line 2 layout ({@code pids_tianjin_2}).
         * The original {@link #scrollingText} is sized for a 158 x 47 box, which is far too
         * tall for the 172 x 8 ticker on the Line 2 board.
         */
        public final ScrollingText marqueeText;
        protected boolean useRealTime = true;
        /**
         * When set, the board hides the live arrivals and only shows the first and the last
         * departure of the day, taken from MTR's own schedule data.
         */
        protected boolean onlyFirstLastTrain = false;

        public static final String CATEGORIES_ID = "categories";
        public static final String CATEGORY_INDEX_ID = "category_index";
        public static final String ADVERTISEMENT_INDEX_ID = "advertisement_index";
        public static final String USE_REAL_TIME_ID = "use_real_time";
        public static final String ONLY_FIRST_LAST_TRAIN_ID = "only_first_last_train";

        /**
         * 引擎本身没有同步「首末班 / 实时」这两个开关的通道：MTR 的 PIDS 配置包只带
         * messages / hideArrival / platformIds / displayPage。这里把两个开关编进
         * {@code messages[0]} 的隐藏前缀里，借 MTR 的同步与 NBT 存盘让它真正持久化。
         * PIDS 的 messages 在本模组的版面里不显示，所以不会被看到。
         */
        private static final String FLAG_MARKER = "\u0001use:";
        /**
         * 同理，广告选择（类别 id 列表 + 类别下标 + 广告下标）编进 {@code messages[1]}。
         * 这样：客户端「完成」→ MTR 的 PIDS 配置包带到服务端 → 服务端 {@link #setData}
         * 解析后写 NBT / 同步回客户端，不依赖任何自定义网络包。
         */
        private static final String AD_MARKER = "\u0001usead:";


        public TileEntityBlockPidsBj(BlockPos pos, BlockState state) {
            this(UseBlockEntityTypes.PIDS_BJ.get(), pos, state);
        }

        /**
         * Constructor for subclasses (e.g. the single-row variant) that need their own
         * registered block entity type.
         */
        protected TileEntityBlockPidsBj(BlockEntityType<?> type, BlockPos pos, BlockState state) {
            super(type, pos, state);
            categories.add("use".hashCode());
            this.scrollingText = new ScrollingText(158F, 47F, 4, true);
            this.marqueeText = new ScrollingText(172F, 32F, 4, true);
        }

        @Override
        public int getMaxArrivals() {
            return 2;
        }

        @Override
        public int getLinesPerArrival() {
            return 1;
        }

        @Override
        public void setData(String[] messages, boolean[] hideArrival, java.util.Set<Long> platformIds, int displayPage) {
            super.setData(messages, hideArrival, platformIds, displayPage);
            // 配置包（客户端「完成」）里的标记是最新值，必须无条件以它为准
            readFlagMarker();
            readAdMarker();
            setChanged();
            syncData();
        }

        /**
         * Client-side only: apply data without sending it back to the server.
         * Prevents the local preview from racing the authoritative server write.
         */
        public void applyClientData(String[] messages, boolean[] hideArrival, java.util.Set<Long> platformIds, int displayPage) {
            super.setData(messages, hideArrival, platformIds, displayPage);
            readFlagMarker();
            readAdMarker();
            setChanged();
        }

        /**
         * 用一份完整配置覆盖本方块实体：MTR 的 messages / hideArrival / platformIds / displayPage
         * 加上本模组自己的「实时 / 首末班」开关与广告选择。
         *
         * <p>服务端收到配置包后调用它落值（{@code pushToClients = true} 会广播 NBT），
         * 客户端收到回包后也用它刷新本地状态（{@code pushToClients = false}）。</p>
         *
         * <p>这是「设置退出后恢复默认」的正式修法：此前服务端处理配置包时把两个开关写死成
         * {@code true/false}，还让 {@link #syncFlagMarker()} 用服务端上的旧值覆盖
         * {@code messages[1]} 里的广告选择，导致所有设置都被冲掉。</p>
         */
        public void applyConfig(String[] messages, boolean[] hideArrival, java.util.Set<Long> platformIds, int displayPage,
                                boolean useRealTime, boolean onlyFirstLastTrain, long[] categoryIds,
                                int categoryIndex, int advertisementIndex, boolean pushToClients) {
            this.useRealTime = useRealTime;
            this.onlyFirstLastTrain = onlyFirstLastTrain;
            this.categories.clear();
            if (categoryIds != null) {
                for (final long categoryId : categoryIds) {
                    this.categories.add(categoryId);
                }
            }
            this.categoryIndex = this.categories.isEmpty() ? 0 : Math.floorMod(categoryIndex, this.categories.size());
            this.advertisementIndex = Math.max(0, advertisementIndex);
            // 缓存的是上一次解析出来的广告对象，配置变了就必须失效
            this.advertisement = null;
            // 数组拷贝 + setChanged（服务端内部还会 syncData 广播 NBT）
            super.setData(messages, hideArrival, platformIds, displayPage);
            // 兼容：把两个开关与广告选择回写进 messages 的隐藏标记，旧存档仍能读到
            syncFlagMarker();
            setChanged();
            if (pushToClients) {
                syncData();
            }
        }

        /**
         * 带着开关标记的 messages 副本，供配置界面回传给服务端。
         */
        public String[] messagesWithFlags() {
            return messagesWithFlags(useRealTime, onlyFirstLastTrain, categories, categoryIndex, advertisementIndex);
        }

        /**
         * 按「即将保存的新值」生成带标记的 messages。界面必须用这个版本：
         * 若先用旧值生成再 setData，发回服务端的 messages[0] 里还是旧开关，
         * 服务端一回包就把勾选冲掉（表现为只闪一下）。
         *
         * <p>广告选择（类别 id + 两个下标）一并写进 {@code messages[1]}，
         * 这样它跟着 MTR 的 PIDS 配置包一起到服务端并落进 NBT。</p>
         */
        public String[] messagesWithFlags(boolean useRealTime, boolean onlyFirstLastTrain) {
            return messagesWithFlags(useRealTime, onlyFirstLastTrain, categories, categoryIndex, advertisementIndex);
        }

        public String[] messagesWithFlags(boolean useRealTime, boolean onlyFirstLastTrain,
                                          LongAdderList categories, int categoryIndex, int advertisementIndex) {
            final String[] copy = new String[messages.length];
            for (int i = 0; i < copy.length; i++) {
                copy[i] = getMessage(i);
            }
            if (copy.length > 0) {
                copy[0] = flagMarker(useRealTime, onlyFirstLastTrain);
            }
            if (copy.length > 1) {
                copy[1] = adMarker(categories, categoryIndex, advertisementIndex);
            }
            return copy;
        }

        private static String flagMarker(boolean useRealTime, boolean onlyFirstLastTrain) {
            return FLAG_MARKER + (onlyFirstLastTrain ? '1' : '0') + (useRealTime ? '1' : '0');
        }

        /** {@code <类别下标>;<广告下标>;<id,id,id>} —— 只存持久化需要的三个值。 */
        private static String adMarker(LongAdderList categories, int categoryIndex, int advertisementIndex) {
            final StringBuilder builder = new StringBuilder(AD_MARKER);
            builder.append(categoryIndex).append(';').append(advertisementIndex).append(';');
            for (int i = 0; i < categories.size(); i++) {
                if (i > 0) {
                    builder.append(',');
                }
                builder.append(categories.getLong(i));
            }
            return builder.toString();
        }

        /** 从 {@link #messages}[0] 的隐藏标记恢复两个开关（服务端同步 / 存盘重载都会走到）。 */
        private void readFlagMarker() {
            if (messages.length == 0 || messages[0] == null || !messages[0].startsWith(FLAG_MARKER)) {
                return;
            }
            final int at = FLAG_MARKER.length();
            if (messages[0].length() < at + 2) {
                return;
            }
            onlyFirstLastTrain = messages[0].charAt(at) == '1';
            useRealTime = messages[0].charAt(at + 1) == '1';
        }

        /**
         * 从 {@link #messages}[1] 的隐藏标记恢复广告选择。
         * 解析失败时保持原值（不能把玩家已经选好的广告清空）。
         */
        private void readAdMarker() {
            if (messages.length < 2 || messages[1] == null || !messages[1].startsWith(AD_MARKER)) {
                return;
            }
            final String[] parts = messages[1].substring(AD_MARKER.length()).split(";", -1);
            if (parts.length < 3) {
                return;
            }
            final int newCategoryIndex;
            final int newAdvertisementIndex;
            try {
                newCategoryIndex = Integer.parseInt(parts[0].trim());
                newAdvertisementIndex = Integer.parseInt(parts[1].trim());
            } catch (Exception e) {
                return;
            }
            final LongAdderList parsed = new LongAdderList();
            if (!parts[2].isEmpty()) {
                for (final String id : parts[2].split(",")) {
                    try {
                        parsed.add(Long.parseLong(id.trim()));
                    } catch (Exception e) {
                        return; // 半截数据不可信，整体丢弃
                    }
                }
            }
            categories.clear();
            categories.addAll(parsed);
            categoryIndex = newCategoryIndex;
            advertisementIndex = newAdvertisementIndex;
            // 缓存的是上一次解析出来的广告对象，选中的类别变了就必须失效
            advertisement = null;
        }

        @Override
        public void readCompoundTag(CompoundTag compoundTag) {
            super.readCompoundTag(compoundTag);
            categories.clear();
            final boolean hasCategories = compoundTag.contains(CATEGORIES_ID);
            final boolean hasCategoryIndex = compoundTag.contains(CATEGORY_INDEX_ID);
            final boolean hasAdvertisementIndex = compoundTag.contains(ADVERTISEMENT_INDEX_ID);
            if (hasCategories) {
                for (final long category : compoundTag.getLongArray(CATEGORIES_ID)) {
                    categories.add(category);
                }
            }
            if (hasCategoryIndex) {
                categoryIndex = compoundTag.getInt(CATEGORY_INDEX_ID);
            }
            if (hasAdvertisementIndex) {
                advertisementIndex = compoundTag.getInt(ADVERTISEMENT_INDEX_ID);
            }
            // 显式的布尔 NBT 才是权威值；旧存档/别处只写了 messages 标记时再用标记兜底
            final boolean hasUseRealTime = compoundTag.contains(USE_REAL_TIME_ID);
            final boolean hasOnlyFirstLast = compoundTag.contains(ONLY_FIRST_LAST_TRAIN_ID);
            if (hasUseRealTime) {
                useRealTime = compoundTag.getBoolean(USE_REAL_TIME_ID);
            }
            if (hasOnlyFirstLast) {
                onlyFirstLastTrain = compoundTag.getBoolean(ONLY_FIRST_LAST_TRAIN_ID);
            }
            if (!hasUseRealTime || !hasOnlyFirstLast) {
                readFlagMarker();
            }
            if (!hasCategories || !hasCategoryIndex || !hasAdvertisementIndex) {
                readAdMarker();
            }
            // 缓存的是上一次解析出来的广告对象，NBT 变了就必须失效
            advertisement = null;
            // 存盘时把当前值写回 messages，保证同步/重载都读到同一个值
            syncFlagMarker();
        }

        @Override
        public void writeCompoundTag(CompoundTag compoundTag) {
            super.writeCompoundTag(compoundTag);
            compoundTag.putLongArray(CATEGORIES_ID, new java.util.ArrayList<>(categories));
            compoundTag.putInt(CATEGORY_INDEX_ID, categoryIndex);
            compoundTag.putInt(ADVERTISEMENT_INDEX_ID, advertisementIndex);
            compoundTag.putBoolean(USE_REAL_TIME_ID, useRealTime);
            compoundTag.putBoolean(ONLY_FIRST_LAST_TRAIN_ID, onlyFirstLastTrain);
        }

        public LongAdderList getCategories() {
            return categories;
        }

        public int getCategoryIndex() {
            return categoryIndex;
        }

        public int getAdvertisementIndex() {
            return advertisementIndex;
        }

        public void setCategoryIndex(int index) {
            this.categoryIndex = index;
            this.advertisement = null;
            setChanged();
            syncData();
        }

        public void setAdvertisementIndex(int index) {
            this.advertisementIndex = index;
            setChanged();
            syncData();
        }

        public void setCategories(LongAdderList newCategories) {
            this.categories.clear();
            this.categories.addAll(newCategories);
            this.advertisement = null;
            setChanged();
            syncData();
        }

        public boolean isUseRealTime() {
            return useRealTime;
        }

        public void setUseRealTime(boolean useRealTime) {
            this.useRealTime = useRealTime;
            syncFlagMarker();
            setChanged();
            syncData();
        }

        public boolean isOnlyFirstLastTrain() {
            return onlyFirstLastTrain;
        }

        public void setOnlyFirstLastTrain(boolean onlyFirstLastTrain) {
            this.onlyFirstLastTrain = onlyFirstLastTrain;
            syncFlagMarker();
            setChanged();
            syncData();
        }

        private void syncFlagMarker() {
            if (messages.length > 0) {
                messages[0] = flagMarker(useRealTime, onlyFirstLastTrain);
            }
            if (messages.length > 1) {
                messages[1] = adMarker(categories, categoryIndex, advertisementIndex);
            }
        }

        /**
         * 界面选完广告后立刻写回本机方块实体：单人/客户端马上生效，
         * 下一次关闭配置界面时标记会随 MTR 的 PIDS 配置包送到服务端并落盘。
         */
        public void applyAdSelection(LongAdderList newCategories, int categoryIndex, int advertisementIndex) {
            categories.clear();
            categories.addAll(newCategories);
            this.categoryIndex = categories.isEmpty() ? 0 : Math.floorMod(categoryIndex, categories.size());
            this.advertisementIndex = Math.max(0, advertisementIndex);
            this.advertisement = null;
            syncFlagMarker();
            setChanged();
            syncData();
        }

        public void setData(String[] messages, boolean[] hideArrival, java.util.Set<Long> platformIds, int displayPage, boolean useRealTime) {
            setData(messages, hideArrival, platformIds, displayPage, useRealTime, false);
        }

        public void setData(String[] messages, boolean[] hideArrival, java.util.Set<Long> platformIds, int displayPage, boolean useRealTime, boolean onlyFirstLastTrain) {
            // 调用方随后会把这个数组发到服务端，所以标记必须在这里就写成新值
            if (messages.length > 0) {
                messages[0] = flagMarker(useRealTime, onlyFirstLastTrain);
            }
            super.setData(messages, hideArrival, platformIds, displayPage);
            this.useRealTime = useRealTime;
            this.onlyFirstLastTrain = onlyFirstLastTrain;
            syncFlagMarker();
            setChanged();
            syncData();
        }
    }

    /**
     * A single advertisement, holding an image, a text line, and an optional link.
     */
    public record Advertisement(ResourceLocation image, Component text, String url) {
    }

    /**
     * A named collection of {@link Advertisement}s with a display color.
     */
    public static class Category extends java.util.ArrayList<Advertisement> {
        public final long id;
        public final java.awt.Color color;
        public final Component name;
        public final Component description;

        public Category(long id, java.awt.Color color, Component name, Component description) {
            this.id = id;
            this.color = color;
            this.name = name;
            this.description = description;
        }
    }

    /**
     * Minimal long-specialised list used to mirror the upstream's {@code LongArrayList}
     * without depending on the upstream fastutil classpath.
     */
    public static class LongAdderList extends java.util.AbstractList<Long> {
        private final java.util.ArrayList<Long> delegate = new java.util.ArrayList<>();

        public boolean add(long value) {
            return delegate.add(value);
        }

        public void addAll(LongAdderList other) {
            delegate.addAll(other.delegate);
        }

        public long getLong(int index) {
            return delegate.get(index);
        }

        @Override
        public Long get(int index) {
            return delegate.get(index);
        }

        @Override
        public int size() {
            return delegate.size();
        }

        @Override
        public void clear() {
            delegate.clear();
        }
    }
}
