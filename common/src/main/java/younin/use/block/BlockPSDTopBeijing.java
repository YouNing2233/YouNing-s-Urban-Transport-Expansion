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
 * <p>内容切换：<strong>剪刀</strong>循环 NONE → ARROW(样式1方向牌) → ROUTE(线路图) → BLANK(样式2站名牌)；
 * <strong>刷子</strong>保留 MTR 原生行为（切换箭头左右）。门上方默认方向牌，玻璃上方默认线路图。</p>
 */
public class BlockPSDTopBeijing extends BlockPSDTop
{
    /** 与 TJM 一致：吊板不单独出物品，借用玻璃的物品图标。 */
    @Override
    public Item asItem() {
        return UseItems.PSD_GLASS_BEIJING_ITEM.get();
    }

    /**
     * 内容切换用<strong>剪刀</strong>：NONE → ARROW(样式1方向牌) → ROUTE(线路图) → BLANK(样式2站名牌) → NONE。
     *
     * <p>刷子保持 MTR 原生行为（切换箭头左右），不再被样式切换占用。
     * 切换会沿吊板墙 propagate 到整组，保证相邻吊板内容一致、能连成一整幅。</p>
     */
    @Override
    public InteractionResult use(BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        final Item held = player.getItemInHand(hand).getItem();
        // 剪刀，或潜行 + 刷子 → 切换样式；普通刷子保持 MTR 原生（切箭头左右）
        final boolean switchStyle = held == net.minecraft.world.item.Items.SHEARS
                || (held == Items.BRUSH.get() && player.isShiftKeyDown());
        if (switchStyle) {
            if (!world.isClientSide) {
                final EnumPersistent current = IBlock.getStatePropertySafe(state, PERSISTENT);
                final EnumPersistent next = switch (current) {
                    case NONE -> EnumPersistent.ARROW;
                    case ARROW -> EnumPersistent.ROUTE;
                    case ROUTE -> EnumPersistent.BLANK;
                    default -> EnumPersistent.NONE;
                };
                setPersistentGroup(world, pos, next, state);
            }
            return InteractionResult.SUCCESS;
        }
        return super.use(state, world, pos, player, hand, hit);
    }

    /** 把 persistent 同步到左右连续的整组吊板（照抄 MTR 的 propagate 用法）。 */
    private void setPersistentGroup(Level world, BlockPos pos, EnumPersistent value, BlockState state) {
        world.setBlockAndUpdate(pos, world.getBlockState(pos).setValue(PERSISTENT, value));
        final Direction facing = IBlock.getStatePropertySafe(state, FACING);
        propagate(world, pos, facing.getClockWise(), offsetPos -> world.setBlockAndUpdate(offsetPos, world.getBlockState(offsetPos).setValue(PERSISTENT, value)), 1);
        propagate(world, pos, facing.getCounterClockWise(), offsetPos -> world.setBlockAndUpdate(offsetPos, world.getBlockState(offsetPos).setValue(PERSISTENT, value)), 1);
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
