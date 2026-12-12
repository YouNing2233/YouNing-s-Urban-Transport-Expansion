package younin.use.block;

import mtr.block.BlockPSDTop;
import mtr.block.IBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import static mtr.block.IBlock.SIDE_EXTENDED;
import static net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING;

/**
 * 高站台门（北京、8 号线）<strong>专用吊板</strong>：固定显示样式2（站名牌）。
 *
 * <p>与 {@link BlockPSDTopBeijing} 的区别只在右键交互：</p>
 * <ul>
 *   <li><strong>刷子</strong>：完全无反应，不会切出其它样式（直接返回 {@code FAIL}，连父类都不走）。</li>
 *   <li><strong>剪刀</strong>：立即切换成样式2 站名牌（{@code PERSISTENT=BLANK}）；再剪一下回到默认的完整薄片。</li>
 * </ul>
 *
 * <p>外观复用北京吊板的渲染器，所以牌面画法与样式2 完全一致。</p>
 */
public class BlockPSDTopStationNameBeijing8 extends BlockPSDTopBeijing
{
    /** 与 TJM 一致：吊板不单独出物品，借用玻璃的物品图标。 */
    @Override
    public net.minecraft.world.item.Item asItem() {
        return younin.use.UseItems.PSD_GLASS_BEIJING_ITEM.get();
    }

    @Override
    public InteractionResult use(BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        // 刷子：完全不起作用（PASS 表示本方块不处理，交还给后续逻辑，视觉上没有任何反应）
        if (player.isHolding(mtr.Items.BRUSH.get())) {
            return InteractionResult.PASS;
        }
        // 剪刀：只在「样式2 站名牌」与「默认完整薄片」之间互切
        if (player.isHolding(net.minecraft.world.item.Items.SHEARS)) {
            return IBlock.checkHoldingItem(world, player, item -> {
                final EnumPersistent current = IBlock.getStatePropertySafe(state, PERSISTENT);
                final EnumPersistent next = current == EnumPersistent.BLANK ? EnumPersistent.NONE : EnumPersistent.BLANK;
                world.setBlockAndUpdate(pos, state.setValue(PERSISTENT, next));
            }, null, net.minecraft.world.item.Items.SHEARS);
        }
        return super.use(state, world, pos, player, hand, hit);
    }

    /**
     * 必须覆盖父类：父类 {@code updateShape} 返回的是 {@link BlockPSDTopBeijing#getActualState} 的结果，
     * 那是<strong>普通北京吊板</strong>的方块状态，会把本专用吊板换成普通吊板。
     * 这里保留自身方块类型与 persistent，只刷新 facing / side / air 等由下方门决定的属性。
     */
    @Override
    public BlockState updateShape(BlockState state, net.minecraft.core.Direction direction, BlockState newState,
                                  net.minecraft.world.level.LevelAccessor world, BlockPos pos, BlockPos posFrom) {
        if (direction == net.minecraft.core.Direction.DOWN
                && IBlock.getStatePropertySafe(state, PERSISTENT) == EnumPersistent.NONE
                && !(newState.getBlock() instanceof mtr.block.BlockPSDAPGBase)) {
            return net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
        }
        // 以普通北京吊板算出 facing / side / air，再套回本方块，保持自身类型
        final BlockState generic = getActualState(world, pos);
        BlockState updated = state
                .setValue(FACING, IBlock.getStatePropertySafe(generic, FACING))
                .setValue(SIDE_EXTENDED, IBlock.getStatePropertySafe(generic, SIDE_EXTENDED))
                .setValue(BlockPSDTop.AIR_LEFT, IBlock.getStatePropertySafe(generic, BlockPSDTop.AIR_LEFT))
                .setValue(BlockPSDTop.AIR_RIGHT, IBlock.getStatePropertySafe(generic, BlockPSDTop.AIR_RIGHT));
        return updated;
    }

    @Override
    public mtr.mappings.BlockEntityMapper createBlockEntity(BlockPos pos, BlockState state) {
        return new TileEntityPSDTopStationNameBeijing8(pos, state);
    }

    /**
     * 必须继承 {@link BlockPSDTop.TileEntityRouteBase}（与北京吊板一致），
     * 否则渲染器拿不到站点数据、画不出站名牌。
     */
    public static class TileEntityPSDTopStationNameBeijing8 extends BlockPSDTop.TileEntityRouteBase
    {
        public TileEntityPSDTopStationNameBeijing8(BlockPos pos, BlockState state) {
            super(younin.use.UseBlockEntityTypes.PSD_TOP_STATION_NAME_BEIJING_8.get(), pos, state);
        }
    }
}
