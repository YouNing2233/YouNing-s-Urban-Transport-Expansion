package younin.use.block;

import mtr.Items;
import mtr.block.BlockPSDAPGBase;
import mtr.block.BlockPSDAPGDoorBase;
import mtr.block.BlockPSDAPGGlassEndBase;
import mtr.block.BlockPSDTop;
import mtr.block.IBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import younin.use.UseItems;
import younin.use.block.flag.BlockFlagPSDBeijing;

import static mtr.block.IBlock.SIDE;
import static mtr.block.IBlock.SIDE_EXTENDED;
import static net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING;

/**
 * 北京款吊板（屏蔽门上方灯箱面板）。
 *
 * <p>照抄 TJM 的 {@code BlockPSDTopTianjin}：吊板<strong>不是独立物品</strong>，
 * 而是在放置门 / 玻璃 / 玻璃端时由 {@code ItemPSDAPGBeijingBase} 自动放到第 3 格。
 * 方块状态与 blockstate 全部沿用 MTR 原生 {@link BlockPSDTop}，不新增属性。</p>
 *
 * <p>内容切换：<strong>刷子直接右键</strong>在样式1(方向牌 ARROW) ↔ 样式2(站名牌 BLANK)之间一次到位互切；
 * <strong>剪刀</strong>四态循环 NONE → ARROW → ROUTE(线路图) → BLANK → NONE（保留线路图选项）。</p>
 *
 * <p>注：曾用「潜行 + 刷子」作为切换入口，实测潜行时交互被抑制、刷子右键无响应，
 * 因此改为刷子直接右键即切换；刷子在本模组吊板上不再保留 MTR 原生切箭头行为。</p>
 */
public class BlockPSDTopBeijing extends BlockPSDTop
{
    /** 与 TJM 一致：吊板不单独出物品，借用玻璃的物品图标。 */
    @Override
    public Item asItem() {
        return UseItems.PSD_GLASS_BEIJING_ITEM.get();
    }

    /**
     * 右键交互，对照 TJM 的 {@code BlockPSDTopTianjin.use}（去掉扳手，本模组吊板不提供扳手功能）：
     *
     * <ul>
     *   <li><strong>刷子</strong>：只循环箭头方向 {@code ARROW_DIRECTION}（0 无 → 1 左 → 2 右 → 3 双 → 0），
     *       并同步到左右各 1 格。</li>
     *   <li><strong>剪刀</strong>：切换 {@code PERSISTENT}——「完整薄片（none）↔ 突出挂牌（arrow / route / blank）」，
     *       切上去时按下方方块决定内容：门→ARROW（方向牌）、玻璃→ROUTE（线路图）、玻璃端→BLANK（样式2 站名牌）。
     *       同样同步到左右各 1 格，保证一扇门的 2 格吊板一起切换。</li>
     * </ul>
     *
     * <p>注意：{@code PERSISTENT != none} 时模型是 {@code psd_top_*_persistent_base}（只有上半截），
     * 这是 MTR/TJM 的原始设计，不是缺陷。</p>
     */
    @Override
    public InteractionResult use(BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return IBlock.checkHoldingItem(world, player, item -> {
            final Direction facing = IBlock.getStatePropertySafe(state, FACING);
            if (item == Items.BRUSH.get()) {
                // 刷子：循环箭头，并把同样的箭头值同步到左右各 1 格
                final BlockState updated = state.cycle(ARROW_DIRECTION);
                final int arrow = IBlock.getStatePropertySafe(updated, ARROW_DIRECTION);
                world.setBlockAndUpdate(pos, updated);
                for (Direction direction : new Direction[]{facing.getClockWise(), facing.getCounterClockWise()}) {
                    final BlockPos side = pos.relative(direction);
                    final BlockState sideState = world.getBlockState(side);
                    if (sideState.getBlock() instanceof BlockPSDTopBeijing && IBlock.getStatePropertySafe(sideState, ARROW_DIRECTION) != arrow) {
                        world.setBlockAndUpdate(side, sideState.setValue(ARROW_DIRECTION, arrow));
                    }
                }
            } else {
                // 剪刀：在「完整薄片 none」与「突出挂牌」之间切换，一扇门的 2 格一起切。
                // 每格按自己下方方块算内容类型（门→方向牌、玻璃→线路图、玻璃端→站名牌），
                // 不能把点击格的类型直接抄给邻格——否则门上方的吊板会被设成玻璃才有的线路图样式。
                final boolean shouldBePersistent = IBlock.getStatePropertySafe(state, PERSISTENT) == EnumPersistent.NONE;
                final EnumPersistent targetType = persistentForBelow(world, pos);
                setState(world, pos, shouldBePersistent);
                for (Direction direction : new Direction[]{facing.getClockWise(), facing.getCounterClockWise()}) {
                    final BlockPos side = pos.relative(direction);
                    final BlockState sideState = world.getBlockState(side);
                    // 12 号线专用吊板自己管理 PERSISTENT（只接受 none/blank），不同步
                    if (sideState.getBlock() instanceof BlockPSDTopBeijing
                            && !(sideState.getBlock() instanceof BlockPSDTopStationNameBeijing8)) {
                        final EnumPersistent newValue;
                        if (!shouldBePersistent) {
                            newValue = EnumPersistent.NONE;
                        } else {
                            final EnumPersistent sideType = persistentForBelow(world, side);
                            newValue = sideType == EnumPersistent.NONE ? targetType : sideType;
                        }
                        if (IBlock.getStatePropertySafe(sideState, PERSISTENT) != newValue) {
                            world.setBlockAndUpdate(side, sideState.setValue(PERSISTENT, newValue));
                        }
                    }
                }
            }
        }, null, Items.BRUSH.get(), net.minecraft.world.item.Items.SHEARS);
    }

    /**
     * 按下方方块算出「挂牌时该用哪种内容」：门 → ARROW（方向牌）、玻璃端 → BLANK（样式2 站名牌）、
     * 玻璃 → ROUTE（线路图）。下方没有 PSD 时返回 {@code NONE} 作为未知哨兵。
     */
    protected static EnumPersistent persistentForBelow(Level world, BlockPos pos) {
        final Block blockBelow = world.getBlockState(pos.below()).getBlock();
        if (blockBelow instanceof BlockPSDAPGDoorBase) {
            return EnumPersistent.ARROW;
        }
        if (blockBelow instanceof BlockPSDGlassEndBeijing) {
            return EnumPersistent.BLANK;
        }
        if (blockBelow instanceof BlockPSDAPGBase) {
            return EnumPersistent.ROUTE;
        }
        return EnumPersistent.NONE;
    }

    /**
     * 照抄 TJM：按下方方块把 PERSISTENT 设为 none 或对应的挂牌类型。
     * 门 → ARROW（方向牌）；玻璃 → ROUTE（线路图）；玻璃端 → BLANK（样式2 站名牌）。
     *
     * <p>下方没有 PSD 时（例如玻璃已被拆走）不再改动，保留原有内容标记，牌面内容不会丢。</p>
     */
    protected void setState(Level world, BlockPos pos, boolean shouldBePersistent) {
        if (!(world.getBlockState(pos.below()).getBlock() instanceof BlockFlagPSDBeijing)) {
            return;
        }
        final EnumPersistent target = shouldBePersistent ? persistentForBelow(world, pos) : EnumPersistent.NONE;
        world.setBlockAndUpdate(pos, world.getBlockState(pos).setValue(PERSISTENT, target));
    }

    /**
     * 必须覆盖：父类 {@code BlockPSDTop.updateShape} 里调的是 {@code BlockPSDTop.getActualState}（静态绑定），
     * 那只认 MTR 自己的门/玻璃类，不认 USE 的方块，导致玻璃被刷子连接后吊板的 side 不会跟着更新。
     *
     * <p><strong>完整吊板（{@code PERSISTENT=none}）依赖下方方块支撑</strong>：下方被拆掉后就该跟着消失，
     * 否则会凭空悬着一块没有内容的空板。<strong>半格挂牌（{@code PERSISTENT != none}）是独立悬挂的</strong>，
     * 下方拆掉也保留，并继续显示原来的方向牌 / 线路图 / 站名牌内容。</p>
     */
    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState newState, LevelAccessor world, BlockPos pos, BlockPos posFrom) {
        if (direction == Direction.DOWN
                && IBlock.getStatePropertySafe(state, PERSISTENT) == EnumPersistent.NONE
                && !(newState.getBlock() instanceof BlockPSDAPGBase)) {
            // 完整吊板失去支撑 → 消失
            return net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
        }
        return getActualState(world, pos);
    }

    @Override
    public mtr.mappings.BlockEntityMapper createBlockEntity(BlockPos pos, BlockState state) {
        return new TileEntityPSDTopBeijing(pos, state);
    }

    /**
     * 照抄 TJM {@code BlockPSDTopTianjin.TileEntityPSDTopTianjin}：
     * 必须继承 {@link BlockPSDTop.TileEntityRouteBase}（接受 BlockEntityType），
     * 不能继承 {@code TileEntityPSDTop}——后者只有 (BlockPos, BlockState) 构造器且写死 MTR 的类型。
     */
    public static class TileEntityPSDTopBeijing extends BlockPSDTop.TileEntityRouteBase
    {
        public TileEntityPSDTopBeijing(BlockPos pos, BlockState state) {
            super(younin.use.UseBlockEntityTypes.PSD_TOP_BEIJING.get(), pos, state);
        }
    }

    /**
     * 依据下方那一格（门 / 玻璃 / 玻璃端）的状态，推导吊板应有的 facing / side / air_left / air_right。
     * 逐行对照 TJM {@code BlockPSDTopTianjin.getActualState}。
     */
    public static BlockState getActualState(LevelAccessor world, BlockPos pos) {
        Direction facing = null;
        IBlock.EnumSide side = null;
        boolean airLeft = false, airRight = false;

        final BlockState stateBelow = world.getBlockState(pos.below());
        final Block blockBelow = stateBelow.getBlock();
        if (blockBelow instanceof BlockFlagPSDBeijing) {
            // 门（含普通北京款 / 12 号线款）读 SIDE；玻璃 / 玻璃端读 SIDE_EXTENDED。
            if (blockBelow instanceof BlockPSDAPGDoorBase) {
                side = IBlock.getStatePropertySafe(stateBelow, SIDE);
            } else {
                side = IBlock.getStatePropertySafe(stateBelow, SIDE_EXTENDED);
            }

            if (blockBelow instanceof BlockPSDGlassEndBeijing) {
                if (IBlock.getStatePropertySafe(stateBelow, BlockPSDAPGGlassEndBase.TOUCHING_LEFT) == BlockPSDAPGGlassEndBase.EnumPSDAPGGlassEndSide.AIR) {
                    airLeft = true;
                }
                if (IBlock.getStatePropertySafe(stateBelow, BlockPSDAPGGlassEndBase.TOUCHING_RIGHT) == BlockPSDAPGGlassEndBase.EnumPSDAPGGlassEndSide.AIR) {
                    airRight = true;
                }
            }

            facing = IBlock.getStatePropertySafe(stateBelow, FACING);
        }

        final BlockState oldState = world.getBlockState(pos);
        final boolean fresh = !(oldState.getBlock() instanceof BlockPSDTop);
        BlockState neighborState = (fresh ? UseItems.PSD_TOP_BEIJING.get().defaultBlockState() : oldState)
                .setValue(AIR_LEFT, airLeft)
                .setValue(AIR_RIGHT, airRight);
        // ARROW_DIRECTION 保持 MTR 原生默认值 0 = 无箭头，由刷子循环「无→左→右→双→无」切换。
        if (facing != null) {
            neighborState = neighborState.setValue(FACING, facing);
        }
        if (side != null) {
            neighborState = neighborState.setValue(SIDE_EXTENDED, side);
        }
        return neighborState;
    }
}
