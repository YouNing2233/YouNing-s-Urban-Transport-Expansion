package younin.use.block;

import mtr.block.IBlock;
import mtr.mappings.BlockDirectionalMapper;
import mtr.mappings.BlockEntityClientSerializableMapper;
import mtr.mappings.BlockEntityMapper;
import mtr.mappings.EntityBlockMapper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import younin.use.UseBlockEntityTypes;
import younin.use.UseItems;
import younin.use.client.UseClientHooks;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED;

/**
 * 指示牌（北京、靠墙）/（北京、靠墙、双层）：移植自 TJM 的「指示牌（天津）」与「指示牌（天津、双层）」，
 * 保留 TJM 同款 2~13 格奇偶长度体系、多格拼接与黑色端块/中间块模型，但：
 *
 * <ul>
 *   <li><strong>去掉中间那根竖直吊杆</strong>（碰撞箱与模型都不再有 pole），改为一端靠墙悬臂伸出；</li>
 *   <li>牌面内容渲染与标牌库全部走 MTR 原生 {@code RenderRailwaySign.drawSign}，不带天津专属标牌/字体；</li>
 *   <li>刷子右键配置界面由客户端直开（{@link UseClientHooks#openRailwaySignWallBj}），
 *       保存走 USE 自己的 C2S 包 + BE {@code syncData()}，绝不注册 S2C 接收器（避免崩服）。</li>
 * </ul>
 *
 * <p>牌面朝向 {@code FACING}（正对通道），牌身沿 {@code FACING.getClockWise()} 延伸；
 * 同一组牌由 2 个端块（各持一个 BE）与中间若干 Middle 块组成，数据只在起点端块的 BE 里，
 * 渲染器从起点端块一次性绘制整条牌面。</p>
 */
public abstract class BlockRailwaySignWallBj extends BlockDirectionalMapper
        implements EntityBlockMapper, IBlock, SimpleWaterloggedBlock {

    public final int length;
    public final boolean isOdd;
    public final boolean doubleSided;
    /** 中间块由 length=0、isOdd=false 构造，无 BE。 */
    public final boolean isMiddle;

    public static final float SMALL_SIGN_PERCENTAGE = 0.75F;

    /** 是否靠墙端（放置时直接靠墙的那一端）：true 的端模型向墙侧延伸到方块边界。 */
    public static final BooleanProperty MOUNTED = BooleanProperty.create("mounted");

    protected BlockRailwaySignWallBj(Properties properties, int length, boolean isOdd, boolean doubleSided, boolean isMiddle) {
        super(properties);
        this.length = length;
        this.isOdd = isOdd;
        this.doubleSided = doubleSided;
        this.isMiddle = isMiddle;
        registerDefaultState(defaultBlockState().setValue(WATERLOGGED, false).setValue(MOUNTED, true));
    }

    @Override
    public InteractionResult use(BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!player.getItemInHand(hand).is(mtr.Items.BRUSH.get())) {
            return InteractionResult.PASS;
        }
        if (world.isClientSide) {
            final List<BlockPos> ends = findEnds(world, pos, state);
            BlockPos preferred = null;
            for (final BlockPos end : ends) {
                final BlockEntity be = world.getBlockEntity(end);
                if (be instanceof TileSingle tile && tile.hasAnySignIds()) {
                    preferred = end;
                    break;
                }
            }
            if (preferred == null && !ends.isEmpty()) {
                preferred = ends.get(0);
            }
            if (preferred != null) {
                UseClientHooks.openRailwaySignWallBj(preferred, doubleSided);
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState newState, LevelAccessor world, BlockPos pos, BlockPos posFrom) {
        final Direction facing = IBlock.getStatePropertySafe(state, FACING);
        final boolean isNext = (direction == facing.getClockWise()) || state.is(middleBlock()) && (direction == facing.getCounterClockWise());
        if (isNext && !(newState.getBlock() instanceof BlockRailwaySignWallBj)) {
            return net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
        }
        return state;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        // 贴在墙上放置时：牌身沿点击面的法线方向（垂直于墙）伸出，牌面正对通道；
        // 点在竖直面上（如地面）时退回旧逻辑：牌面朝玩家、牌身向一侧伸出。
        final Direction clicked = ctx.getClickedFace();
        final Direction chainDir = clicked.getAxis().isHorizontal() ? clicked : ctx.getHorizontalDirection().getClockWise();
        return IBlock.isReplaceable(ctx, chainDir, getMiddleLength() + 2)
                ? defaultBlockState().setValue(FACING, chainDir.getCounterClockWise()).setValue(MOUNTED, true) : null;
    }

    @Override
    public void playerWillDestroy(Level world, BlockPos pos, BlockState state, Player player) {
        for (final BlockPos endPos : findEnds(world, pos, state)) {
            if (!endPos.equals(pos)) {
                IBlock.onBreakCreative(world, player, endPos);
            }
        }
        super.playerWillDestroy(world, pos, state, player);
    }

    @Override
    public void setPlacedBy(Level world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (world.isClientSide) {
            return;
        }
        final Direction facing = IBlock.getStatePropertySafe(state, FACING);
        final Block middle = middleBlock();
        for (int i = 1; i <= getMiddleLength(); i++) {
            world.setBlock(pos.relative(facing.getClockWise(), i),
                    middle.defaultBlockState().setValue(FACING, facing), 3);
        }
        // 另一端用本方块自身（FACING 反向），与 TJM IRailwaySign.setPlacedBy 一致
        world.setBlock(pos.relative(facing.getClockWise(), getMiddleLength() + 1),
                state.getBlock().defaultBlockState().setValue(FACING, facing.getOpposite()).setValue(MOUNTED, false), 3);
        world.updateNeighborsAt(pos, net.minecraft.world.level.block.Blocks.AIR);
        state.updateNeighbourShapes(world, pos, 3);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter getter, BlockPos pos, CollisionContext context) {
        final Direction facing = IBlock.getStatePropertySafe(state, FACING);
        if (isMiddle) {
            return IBlock.getVoxelShapeByDirection(0, 0, 7, 16, doubleSided ? 16 : 9, 9, facing);
        }
        // 靠墙端（mounted）模型延伸到方块靠墙边界 0，自由端保持 TJM 原始范围
        final double x1 = isMounted(state) ? 0 : getXStart() - 0.5;
        return IBlock.getVoxelShapeByDirection(x1, 0, 7, 16, doubleSided ? 16 : 9, 9, facing);
    }

    /** 与 TJM BlockRailwaySignTianjin.getXStart 一致（决定端块牌面横向起点）。 */
    public int getXStart() {
        return switch (length % 4) {
            case 1 -> isOdd ? 4 : 12;
            case 2 -> isOdd ? 0 : 8;
            case 3 -> isOdd ? 12 : 4;
            default -> isOdd ? 8 : 0;
        };
    }

    protected int getMiddleLength() {
        return (length - (4 - getXStart() / 4)) / 2;
    }

    /** 中间块（无 BE，所有长度共用）。 */
    protected abstract Block middleBlock();

    public boolean isMounted(BlockState state) {
        return !isMiddle && state.getValue(MOUNTED);
    }

    /** 从任意一格沿牌身轴向往返扫描，返回该组牌的所有端块（各持一个 BE，分别渲染两个面）。 */
    public static List<BlockPos> findEnds(Level world, BlockPos pos, BlockState state) {
        final List<BlockPos> result = new ArrayList<>();
        final Direction facing = IBlock.getStatePropertySafe(state, FACING);
        if (state.getBlock() instanceof BlockRailwaySignWallBj sign && !sign.isMiddle) {
            result.add(pos);
        }
        for (final Direction dir : new Direction[]{facing.getClockWise(), facing.getCounterClockWise()}) {
            for (int i = 1; i < 16; i++) {
                final BlockPos check = pos.relative(dir, i);
                final BlockState checkState = world.getBlockState(check);
                if (!(checkState.getBlock() instanceof BlockRailwaySignWallBj sign)) {
                    break;
                }
                if (!sign.isMiddle) {
                    if (!result.contains(check)) {
                        result.add(check);
                    }
                    break;
                }
            }
        }
        return result;
    }

    /** 服务端保存单层牌面：两个端块 BE 一起写入并各自 syncData，正反两面都显示。 */
    public static void applySignData(Level world, BlockPos pos, Set<Long> selectedIds, String[] signIds) {
        for (final BlockPos end : findEnds(world, pos, world.getBlockState(pos))) {
            final BlockEntity be = world.getBlockEntity(end);
            if (be instanceof TileDouble) {
                continue;
            }
            if (be instanceof TileSingle tile) {
                tile.setData(selectedIds, signIds);
            }
        }
    }

    /** 服务端保存双层牌面：两个端块 BE 一起写入并各自 syncData。 */
    public static void applySignDataDouble(Level world, BlockPos pos, List<Set<Long>> selectedIds, String[][] signIds) {
        for (final BlockPos end : findEnds(world, pos, world.getBlockState(pos))) {
            final BlockEntity be = world.getBlockEntity(end);
            if (be instanceof TileDouble tile) {
                tile.setData(selectedIds, signIds);
            }
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, BlockGetter getter, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(mtr.mappings.Text.translatable("tooltip.mtr.railway_sign_length", length)
                .withStyle(net.minecraft.ChatFormatting.GRAY));
        tooltip.add(mtr.mappings.Text.translatable(isOdd ? "tooltip.mtr.railway_sign_odd" : "tooltip.mtr.railway_sign_even")
                .withStyle(net.minecraft.ChatFormatting.GRAY));
    }

    @Override
    public String getDescriptionId() {
        return doubleSided ? "block.use.railway_sign_wall_double_bj" : "block.use.railway_sign_wall_bj";
    }

    @Override
    public FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, WATERLOGGED, MOUNTED);
    }

    @Override
    public BlockEntityMapper createBlockEntity(BlockPos pos, BlockState state) {
        if (isMiddle) {
            return null;
        }
        return doubleSided ? new TileDouble(pos, state) : new TileSingle(pos, state);
    }

    // ── 具体方块子类 ─────────────────────────────────────────

    public static class Single extends BlockRailwaySignWallBj {
        public Single(int length, boolean isOdd) {
            this(Properties.of().mapColor(net.minecraft.world.level.material.MapColor.COLOR_GRAY)
                    .requiresCorrectToolForDrops().strength(2).lightLevel(state -> 15), length, isOdd);
        }

        public Single(Properties properties, int length, boolean isOdd) {
            super(properties, length, isOdd, false, false);
        }

        @Override
        protected Block middleBlock() {
            return UseItems.RAILWAY_SIGN_WALL_BJ_MIDDLE.get();
        }
    }

    public static class Double extends BlockRailwaySignWallBj {
        public Double(int length, boolean isOdd) {
            this(Properties.of().mapColor(net.minecraft.world.level.material.MapColor.COLOR_GRAY)
                    .requiresCorrectToolForDrops().strength(2).lightLevel(state -> 15), length, isOdd);
        }

        public Double(Properties properties, int length, boolean isOdd) {
            super(properties, length, isOdd, true, false);
        }

        @Override
        protected Block middleBlock() {
            return UseItems.RAILWAY_SIGN_WALL_DOUBLE_BJ_MIDDLE.get();
        }
    }

    public static class MiddleSingle extends BlockRailwaySignWallBj {
        public MiddleSingle() {
            super(Properties.of().mapColor(net.minecraft.world.level.material.MapColor.COLOR_GRAY)
                    .requiresCorrectToolForDrops().strength(2).lightLevel(state -> 15), 0, false, false, true);
        }

        @Override
        protected Block middleBlock() {
            return this;
        }
    }

    public static class MiddleDouble extends BlockRailwaySignWallBj {
        public MiddleDouble() {
            super(Properties.of().mapColor(net.minecraft.world.level.material.MapColor.COLOR_GRAY)
                    .requiresCorrectToolForDrops().strength(2).lightLevel(state -> 15), 0, false, true, true);
        }

        @Override
        protected Block middleBlock() {
            return this;
        }
    }

    // ── 方块实体 ─────────────────────────────────────────────

    /**
     * 单层牌 BE：{@code signIds} 长度 = 牌格数，{@code selectedIds} 为全局选择集。
     * NBT 键与 TJM 保持一致（{@code selected_ids} / {@code sign_length0..N}），
     * 写入后调 {@code syncData()} 下发客户端。
     */
    public static class TileSingle extends BlockEntityClientSerializableMapper {
        private static final String KEY_SELECTED_IDS = "selected_ids";
        private static final String KEY_SIGN_LENGTH = "sign_length";
        protected final Set<Long> selectedIds = new HashSet<>();
        protected final String[] signIds;

        public TileSingle(BlockPos pos, BlockState state) {
            this(UseBlockEntityTypes.RAILWAY_SIGN_WALL_BJ.get(), pos, state);
        }

        protected TileSingle(BlockEntityType<?> type, BlockPos pos, BlockState state) {
            super(type, pos, state);
            final int len = state.getBlock() instanceof BlockRailwaySignWallBj sign && !sign.isMiddle ? sign.length : 0;
            this.signIds = new String[len];
        }

        @Override
        public void readCompoundTag(CompoundTag tag) {
            super.readCompoundTag(tag);
            selectedIds.clear();
            Arrays.stream(tag.getLongArray(KEY_SELECTED_IDS)).forEach(selectedIds::add);
            for (int i = 0; i < signIds.length; i++) {
                final String signId = tag.getString(KEY_SIGN_LENGTH + i);
                signIds[i] = signId.isEmpty() ? null : signId;
            }
        }

        @Override
        public void writeCompoundTag(CompoundTag tag) {
            super.writeCompoundTag(tag);
            tag.putLongArray(KEY_SELECTED_IDS, new ArrayList<>(selectedIds));
            for (int i = 0; i < signIds.length; i++) {
                tag.putString(KEY_SIGN_LENGTH + i, signIds[i] == null ? "" : signIds[i]);
            }
        }

        public void setData(Set<Long> selectedIds, String[] signTypes) {
            this.selectedIds.clear();
            this.selectedIds.addAll(selectedIds);
            if (signIds.length == signTypes.length) {
                System.arraycopy(signTypes, 0, signIds, 0, signTypes.length);
            }
            setChanged();
            syncData();
        }

        public Set<Long> getSelectedIds() {
            return selectedIds;
        }

        public String[] getSignIds() {
            return signIds;
        }

        public boolean hasAnySignIds() {
            for (final String signId : signIds) {
                if (signId != null) {
                    return true;
                }
            }
            return false;
        }
    }

    /** 双层牌 BE：上下两行各一套 signIds 与 selectedIds。 */
    public static class TileDouble extends TileSingle {
        private static final String KEY_SELECTED_IDS_1 = "selected_ids_1";
        private static final String KEY_SIGN_LENGTH_1 = "sign_length_1";
        private final Set<Long> selectedIds1 = new HashSet<>();
        private final String[][] signIds2;

        public TileDouble(BlockPos pos, BlockState state) {
            super(UseBlockEntityTypes.RAILWAY_SIGN_WALL_DOUBLE_BJ.get(), pos, state);
            final int len = getSignIds().length;
            signIds2 = new String[2][len];
            signIds2[0] = getSignIds();
        }

        @Override
        public void readCompoundTag(CompoundTag tag) {
            super.readCompoundTag(tag);
            selectedIds1.clear();
            Arrays.stream(tag.getLongArray(KEY_SELECTED_IDS_1)).forEach(selectedIds1::add);
            for (int i = 0; i < signIds2[1].length; i++) {
                final String signId = tag.getString(KEY_SIGN_LENGTH_1 + i);
                signIds2[1][i] = signId.isEmpty() ? null : signId;
            }
            signIds2[0] = getSignIds();
        }

        @Override
        public void writeCompoundTag(CompoundTag tag) {
            super.writeCompoundTag(tag);
            tag.putLongArray(KEY_SELECTED_IDS_1, new ArrayList<>(selectedIds1));
            for (int i = 0; i < signIds2[1].length; i++) {
                tag.putString(KEY_SIGN_LENGTH_1 + i, signIds2[1][i] == null ? "" : signIds2[1][i]);
            }
        }

        public void setData(List<Set<Long>> selectedIdsList, String[][] signTypes) {
            if (selectedIdsList.size() >= 2) {
                getSelectedIds().clear();
                getSelectedIds().addAll(selectedIdsList.get(0));
                selectedIds1.clear();
                selectedIds1.addAll(selectedIdsList.get(1));
            }
            if (signTypes.length == 2 && signIds2[0].length == signTypes[0].length && signIds2[1].length == signTypes[1].length) {
                System.arraycopy(signTypes[0], 0, signIds2[0], 0, signTypes[0].length);
                System.arraycopy(signTypes[1], 0, signIds2[1], 0, signTypes[1].length);
            }
            setChanged();
            syncData();
        }

        public List<Set<Long>> getSelectedIdsList() {
            return List.of(getSelectedIds(), selectedIds1);
        }

        public String[][] getSignIds2() {
            return signIds2;
        }

        @Override
        public boolean hasAnySignIds() {
            for (final String[] row : signIds2) {
                for (final String signId : row) {
                    if (signId != null) {
                        return true;
                    }
                }
            }
            return false;
        }
    }
}
