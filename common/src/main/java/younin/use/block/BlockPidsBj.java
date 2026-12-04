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
import younin.use.UseItems;
import mtr.client.ClientData;
import younin.use.client.ScrollingText;
import younin.use.packet.PacketGuiServer;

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

        if (player.isHolding(Items.BRUSH.get()) || player.isHolding(ItemList.WRENCH.get())) {
            if (!world.isClientSide) {
                entity.setChanged();
                PacketGuiServer.openPIDSTianjinScreenS2C((net.minecraft.server.level.ServerPlayer) player, dataPos);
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

        public TileEntityBlockPidsBj(BlockPos pos, BlockState state) {
            this(BlockEntityTypes.PIDS_BJ_TILE_ENTITY.get(), pos, state);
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
            setChanged();
            syncData();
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
            if (compoundTag.contains(USE_REAL_TIME_ID)) {
                useRealTime = compoundTag.getBoolean(USE_REAL_TIME_ID);
            }
            if (compoundTag.contains(ONLY_FIRST_LAST_TRAIN_ID)) {
                onlyFirstLastTrain = compoundTag.getBoolean(ONLY_FIRST_LAST_TRAIN_ID);
            }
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
            setChanged();
            syncData();
        }

        public boolean isOnlyFirstLastTrain() {
            return onlyFirstLastTrain;
        }

        public void setOnlyFirstLastTrain(boolean onlyFirstLastTrain) {
            this.onlyFirstLastTrain = onlyFirstLastTrain;
            setChanged();
            syncData();
        }

        public void setData(String[] messages, boolean[] hideArrival, java.util.Set<Long> platformIds, int displayPage, boolean useRealTime) {
            setData(messages, hideArrival, platformIds, displayPage, useRealTime, false);
        }

        public void setData(String[] messages, boolean[] hideArrival, java.util.Set<Long> platformIds, int displayPage, boolean useRealTime, boolean onlyFirstLastTrain) {
            super.setData(messages, hideArrival, platformIds, displayPage);
            this.useRealTime = useRealTime;
            this.onlyFirstLastTrain = onlyFirstLastTrain;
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
