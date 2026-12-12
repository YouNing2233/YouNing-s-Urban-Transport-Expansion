package younin.use.block;

import mtr.Items;
import mtr.block.BlockPSDAPGBase;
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
import net.minecraft.world.level.block.Blocks;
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
    /** 整组吊板最大连续块数（防止异常存档导致无限循环）。 */
    private static final int MAX_GROUP_SIZE = 8;

    /** 与 TJM 一致：吊板不单独出物品，借用玻璃的物品图标。 */
    @Override
    public Item asItem() {
        return UseItems.PSD_GLASS_BEIJING_ITEM.get();
    }

    /**
     * 内容切换：
     * <ul>
     *   <li><strong>刷子右键</strong>：样式1(方向牌 ARROW) ↔ 样式2(站名牌 BLANK) 一次到位互切。
     *       这是用户约定的「样式1/2 用刷子切换」，必须一击切换，不能走四态循环
     *       （否则默认 NONE 按一次到 ARROW 仍是方向牌，看似切不动）。</li>
     *   <li><strong>剪刀</strong>：四态循环 NONE → ARROW → ROUTE(线路图) → BLANK → NONE，保留线路图选项。</li>
     * </ul>
     * 切换会沿吊板墙同步到整组，保证相邻吊板内容一致、能连成一整幅。
     *
     * <p>实现注意：走 MTR 的 {@link IBlock#checkHoldingItem}，它用 {@code player.isHolding} 判定
     * （主手副手都算），并且只在服务端执行逻辑、统一返回 SUCCESS，避免手写
     * {@code world.isClientSide} 分支在潜行时出现客户端认定已完成、不发包的丢同步问题。</p>
     */
    @Override
    public InteractionResult use(BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        // 只接管「刷子 / 剪刀」两种物品，其余物品交回 MTR 父类原生处理，避免误吞其他交互。
        if (!player.isHolding(Items.BRUSH.get()) && !player.isHolding(net.minecraft.world.item.Items.SHEARS)) {
            return super.use(state, world, pos, player, hand, hit);
        }
        return IBlock.checkHoldingItem(world, player, item -> {
            final EnumPersistent current = IBlock.getStatePropertySafe(state, PERSISTENT);
            final EnumPersistent next;
            if (item == Items.BRUSH.get()) {
                // 刷子：样式1(方向牌 ARROW) ↔ 样式2(站名牌 BLANK) 一次到位互切。
                // NONE / ROUTE 视为「当前不是站名牌」，一律先切到样式2；再按一次回样式1。
                next = (current == EnumPersistent.BLANK) ? EnumPersistent.ARROW : EnumPersistent.BLANK;
            } else {
                // 剪刀：四态循环，保留线路图
                next = switch (current) {
                    case NONE -> EnumPersistent.ARROW;
                    case ARROW -> EnumPersistent.ROUTE;
                    case ROUTE -> EnumPersistent.BLANK;
                    default -> EnumPersistent.NONE;
                };
            }
            setPersistentGroup(world, pos, next, state);
        }, null, Items.BRUSH.get(), net.minecraft.world.item.Items.SHEARS);
    }

    /** 把 persistent 同步到左右连续的整组吊板，保证整幅牌子内容一致、不会被切成「半个」。 */
    private void setPersistentGroup(Level world, BlockPos pos, EnumPersistent value, BlockState state) {
        applyPersistent(world, pos, value);
        final Direction facing = IBlock.getStatePropertySafe(state, FACING);
        for (Direction direction : new Direction[]{facing.getClockWise(), facing.getCounterClockWise()}) {
            for (int i = 1; i <= MAX_GROUP_SIZE; i++) {
                final BlockPos offsetPos = pos.relative(direction, i);
                if (world.getBlockState(offsetPos).getBlock() instanceof BlockPSDTopBeijing) {
                    applyPersistent(world, offsetPos, value);
                } else {
                    break;
                }
            }
        }
    }

    private static void applyPersistent(Level world, BlockPos pos, EnumPersistent value) {
        final BlockState state = world.getBlockState(pos);
        if (state.getBlock() instanceof BlockPSDTopBeijing && IBlock.getStatePropertySafe(state, PERSISTENT) != value) {
            world.setBlockAndUpdate(pos, state.setValue(PERSISTENT, value));
        }
    }

    /**
     * 必须覆盖：父类 {@code BlockPSDTop.updateShape} 里调的是 {@code BlockPSDTop.getActualState}（静态绑定），
     * 那只认 MTR 自己的门/玻璃类，不认 USE 的方块，导致玻璃被刷子连接后吊板的 side 不会跟着更新。
     */
    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState newState, LevelAccessor world, BlockPos pos, BlockPos posFrom) {
        if (direction == Direction.DOWN
                && IBlock.getStatePropertySafe(state, PERSISTENT) == EnumPersistent.NONE
                && !(newState.getBlock() instanceof BlockPSDAPGBase)) {
            return Blocks.AIR.defaultBlockState();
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
            if (blockBelow instanceof BlockPSDDoorBeijing) {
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
        if (fresh) {
            // MTR 的 ARROW_DIRECTION 默认 0 表示两侧都没有箭头，方向牌会空掉；放到 1 让默认画出左箭头
            neighborState = neighborState.setValue(ARROW_DIRECTION, 1);
        }
        if (facing != null) {
            neighborState = neighborState.setValue(FACING, facing);
        }
        if (side != null) {
            neighborState = neighborState.setValue(SIDE_EXTENDED, side);
        }
        return neighborState;
    }
}
