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

        if (true) {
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
            readFlagMarker();
            setChanged();
            syncData();
        }

        /**
         * 带着开关标记的 messages 副本，供配置界面回传给服务端。
         */
        public String[] messagesWithFlags() {
            return messagesWithFlags(useRealTime, onlyFirstLastTrain);
        }

        /**
         * 按「即将保存的新值」生成带标记的 messages。界面必须用这个版本：
         * 若先用旧值生成再 setData，发回服务端的 messages[0] 里还是旧开关，
         * 服务端一回包就把勾选冲掉（表现为只闪一下）。
         */
        public String[] messagesWithFlags(boolean useRealTime, boolean onlyFirstLastTrain) {
            final String[] copy = new String[messages.length];
            for (int i = 0; i < copy.length; i++) {
                copy[i] = getMessage(i);
            }
            if (copy.length > 0) {
                copy[0] = flagMarker(useRealTime, onlyFirstLastTrain);
            }
            return copy;
        }

        private static String flagMarker(boolean useRealTime, boolean onlyFirstLastTrain) {
            return FLAG_MARKER + (onlyFirstLastTrain ? '1' : '0') + (useRealTime ? '1' : '0');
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

        @Override
        public void readCompoundTag(CompoundTag compoundTag) {
            super.readCompoundTag(compoundTag);
            categories.clear();
            final long[] categoriesArray = compoundTag.getLongArray(CATEGORIES_ID);
            for (final long category : categoriesArray) {
                categories.add(category);
            }
            categoryIndex = compoundTag.getInt(CATEGORY_INDEX_ID);
            advertisementIndex = compoundTag.getInt(ADVERTISEMENT_INDEX_ID);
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
            // 存盘时把当前开关写回 messages[0]，保证同步/重载都读到同一个值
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
