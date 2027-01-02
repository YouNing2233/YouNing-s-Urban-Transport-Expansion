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
 * 「高站台门（北京、12 号线）」与「高站台门玻璃（北京、12 号线）」<strong>专用吊板</strong>：
 * 门上方固定显示站名牌（样式2，同原 8 号线款式）；12 号线玻璃上方固定显示 12 号线版北京 PSD 灯箱线路图
 * （站名上下交替 + 换乘色带，见 {@code BjPlateTextures#routeMap12}）。
 * 注册 id 沿用历史值 {@code psd_top_station_name_beijing_8}，以免已放置方块丢失。
 *
 * <p>与 {@link BlockPSDTopBeijing} 的区别只在右键交互：</p>
 * <ul>
 *   <li><strong>刷子</strong>：完全无反应，不会切出其它样式。</li>
 *   <li><strong>剪刀</strong>：在<strong>整格</strong>（{@code PERSISTENT=none}，默认）与<strong>半格挂牌</strong>
 *       （{@code PERSISTENT=BLANK}）之间互切，内容由下方方块决定（门=站名牌 / 玻璃=线路图），不随剪刀改变。</li>
 * </ul>
 *
 * <p>外观复用北京吊板的渲染器；渲染器识别本方块后按下方方块画站名牌或 12 号线线路图，{@code PERSISTENT} 只负责整格/半格。</p>
 */
public class BlockPSDTopStationNameBeijing8 extends BlockPSDTopBeijing
{
    /** 与 TJM 一致：吊板不单独出物品，借用 12 号线玻璃的物品图标。 */
    @Override
    public net.minecraft.world.item.Item asItem() {
        return younin.use.UseItems.PSD_GLASS_BEIJING_12_ITEM.get();
    }

    @Override
    public InteractionResult use(BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        // 刷子：完全不起作用（PASS 表示本方块不处理，交还给后续逻辑，视觉上没有任何反应）
        if (player.isHolding(mtr.Items.BRUSH.get())) {
            return InteractionResult.PASS;
        }
        // 剪刀：在「整格（none）」与「半格挂牌（blank）」之间互切，内容由下方方块决定（门=站名牌 / 玻璃=线路图）
        if (player.isHolding(net.minecraft.world.item.Items.SHEARS)) {
            return IBlock.checkHoldingItem(world, player, item -> {
                final EnumPersistent current = IBlock.getStatePropertySafe(state, PERSISTENT);
                final EnumPersistent next = current == EnumPersistent.NONE ? EnumPersistent.BLANK : EnumPersistent.NONE;
                world.setBlockAndUpdate(pos, state.setValue(PERSISTENT, next));
            }, null, net.minecraft.world.item.Items.SHEARS);
        }
        return super.use(state, world, pos, player, hand, hit);
    }

    /**
     * 必须覆盖父类：父类 {@code updateShape} 返回的是 {@link BlockPSDTopBeijing#getActualState} 的结果，
     * 那是<strong>普通北京吊板</strong>的方块状态，会把本专用吊板换成普通吊板。
     * 这里保留自身方块类型与 persistent，只刷新 facing / side / air 等由下方门决定的属性。
     *
     * <p>与普通吊板一致：<strong>不再因下方方块消失而变空气</strong>，拆门后吊板与站名牌内容都保留。</p>
     */
    @Override
    public BlockState updateShape(BlockState state, net.minecraft.core.Direction direction, BlockState newState,
                                  net.minecraft.world.level.LevelAccessor world, BlockPos pos, BlockPos posFrom) {
        // 自愈：本吊板的 PERSISTENT 只允许 none/blank（刷子无效、剪刀只在两者间切）。
        // 早期剪刀同步 bug 会把普通吊板的 arrow/route 误写进来，导致玻璃拆除后吊板既不消失、
        // 内容也错乱；这里遇到非法值直接钳回 none（有支撑则继续正常显示）。
        EnumPersistent persistent = IBlock.getStatePropertySafe(state, PERSISTENT);
        if (persistent == EnumPersistent.ARROW || persistent == EnumPersistent.ROUTE) {
            state = state.setValue(PERSISTENT, EnumPersistent.NONE);
        }
        // 与普通吊板一致：整格（PERSISTENT=none）失去下方支撑就消失；半格挂牌独立悬挂、保留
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
        // 直接复用北京吊板的 BE 类型：渲染器 RenderPSDTopBeijing 固定绑定
        // BlockPSDTopBeijing.TileEntityPSDTopBeijing，用同一个类型最省事、也不需要额外注册。
        return new BlockPSDTopBeijing.TileEntityPSDTopBeijing(pos, state);
    }
}
