package younin.use.block;

import mtr.Items;
import mtr.block.BlockPSDAPGBase;
import mtr.block.BlockPSDAPGGlassEndBase;
import mtr.block.BlockPSDTop;
import mtr.block.IBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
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

    /**
     * 吊板显示内容（独立于 MTR 的 {@code PERSISTENT}）。
     *
     * <p>为什么不复用 {@code PERSISTENT}：MTR 里 {@code PERSISTENT=none} 用
     * {@code psd_top_*_base} 模型（y 0~16，完整一整块）；{@code PERSISTENT!=none} 用
     * {@code psd_top_*_persistent_base}（y 8.5~16，<strong>只有上半截</strong>）。
     * 也就是说 persistent 同时承担「模型」和「内容」两个职责，一旦用它切内容，
     * 牌子就会变成半截。因此这里新增独立 {@code STYLE} 属性只负责内容，
     * 让 {@code PERSISTENT} 永远保持 {@code none}，模型永远完整。</p>
     */
    public static final EnumProperty<Style> STYLE = EnumProperty.create("style", Style.class);

    /** 吊板内容类型。 */
    public enum Style implements StringRepresentable {
        /** 方向牌（按 ARROW_DIRECTION 画左/右/双/无箭头）。 */
        DIRECTION("direction"),
        /** 站名牌（样式2）。 */
        STATION_NAME("station_name"),
        /** 线路图。 */
        ROUTE("route");

        private final String name;

        Style(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(STYLE);
        super.createBlockStateDefinition(builder);
    }

    /** 与 TJM 一致：吊板不单独出物品，借用玻璃的物品图标。 */
    @Override
    public Item asItem() {
        return UseItems.PSD_GLASS_BEIJING_ITEM.get();
    }

    /**
     * 右键交互。两条轨道<strong>互不干扰</strong>，且 <strong>{@code PERSISTENT} 永远保持
     * {@code none}</strong>，保证吊板模型始终是完整一整块（不是半截）。
     *
     * <p><strong>刷子</strong>：五档循环（方向牌四档箭头 + 样式2 站名牌）：</p>
     * <ol>
     *   <li>方向牌 · 无箭头（ARROW_DIRECTION=0，<strong>默认</strong>）</li>
     *   <li>方向牌 · 左箭头（=1）</li>
     *   <li>方向牌 · 右箭头（=2）</li>
     *   <li>方向牌 · 双箭头（=3）</li>
     *   <li>样式2 站名牌（STYLE=STATION_NAME）</li>
     *   <li>再按回到第 1 档</li>
     * </ol>
     *
     * <p>内容走独立的 {@link #STYLE} 属性、{@code PERSISTENT} 恒为 {@code none}，
     * 所以第 5 档的站名牌同样是<strong>完整一整块</strong>，不会被截成半截。</p>
     *
     * <p><strong>剪刀</strong>：循环内容类型（改 {@link #STYLE}）：
     * 方向牌 → 站名牌(样式2) → 线路图 → 方向牌。</p>
     *
     * <p>MTR 的 {@code ARROW_DIRECTION} 是 0..3 的整型，渲染器按位解析：
     * {@code bit0=1} 画左箭头、{@code bit1=1} 画右箭头，故 0=无、1=左、2=右、3=双。</p>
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
            if (item == Items.BRUSH.get()) {
                // 刷子：五档循环
                // 方向牌·无箭头(0) -> 方向牌·左(1) -> 方向牌·右(2) -> 方向牌·双(3) -> 样式2 站名牌 -> 回到第1档
                // 因为内容走独立的 STYLE 属性、PERSISTENT 恒为 none，所以第5档的站名牌也是完整一整块。
                final Style currentStyle = IBlock.getStatePropertySafe(state, STYLE);
                final int arrow = IBlock.getStatePropertySafe(state, ARROW_DIRECTION);
                final BlockState next;
                if (currentStyle != Style.DIRECTION) {
                    // 非方向牌（站名牌 / 线路图）→ 回到第 1 档：方向牌 + 无箭头
                    next = withPersistentNone(state).setValue(STYLE, Style.DIRECTION).setValue(ARROW_DIRECTION, 0);
                } else if (arrow == 0) {
                    next = state.setValue(ARROW_DIRECTION, 1);
                } else if (arrow == 1) {
                    next = state.setValue(ARROW_DIRECTION, 2);
                } else if (arrow == 2) {
                    next = state.setValue(ARROW_DIRECTION, 3);
                } else {
                    // 双箭头之后 → 样式2 站名牌（完整模型，不再是半截）
                    next = state.setValue(STYLE, Style.STATION_NAME);
                }
                setGroupState(world, pos, withPersistentNone(next), state);
            } else {
                // 剪刀：循环内容类型 方向牌 -> 站名牌 -> 线路图 -> 方向牌
                final Style current = IBlock.getStatePropertySafe(state, STYLE);
                final Style next = switch (current) {
                    case DIRECTION -> Style.STATION_NAME;
                    case STATION_NAME -> Style.ROUTE;
                    default -> Style.DIRECTION;
                };
                setGroupState(world, pos, withPersistentNone(state).setValue(STYLE, next), state);
            }
        }, null, Items.BRUSH.get(), net.minecraft.world.item.Items.SHEARS);
    }

    /** 强制把 PERSISTENT 归为 none：persistent 非 none 会换成「只有上半截」的模型。 */
    private static BlockState withPersistentNone(BlockState state) {
        return IBlock.getStatePropertySafe(state, PERSISTENT) == EnumPersistent.NONE
                ? state
                : state.setValue(PERSISTENT, EnumPersistent.NONE);
    }

    /**
     * 把目标状态（{@link #STYLE} 与 {@link #ARROW_DIRECTION}）同步到左右连续的整组吊板，
     * 保证整幅牌子内容一致、不会被切成「半个」。
     *
     * <p>只搬运 STYLE、ARROW_DIRECTION 与 PERSISTENT(=none)，
     * facing / side / air_left / air_right 仍保留各块自身的值（它们由下方门决定，不能统一覆盖）。</p>
     */
    private void setGroupState(Level world, BlockPos pos, BlockState target, BlockState state) {
        applyGroupState(world, pos, target);
        final Direction facing = IBlock.getStatePropertySafe(state, FACING);
        for (Direction direction : new Direction[]{facing.getClockWise(), facing.getCounterClockWise()}) {
            for (int i = 1; i <= MAX_GROUP_SIZE; i++) {
                final BlockPos offsetPos = pos.relative(direction, i);
                if (world.getBlockState(offsetPos).getBlock() instanceof BlockPSDTopBeijing) {
                    applyGroupState(world, offsetPos, target);
                } else {
                    break;
                }
            }
        }
    }

    private static void applyGroupState(Level world, BlockPos pos, BlockState target) {
        final BlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof BlockPSDTopBeijing)) {
            return;
        }
        // 同步 STYLE、ARROW_DIRECTION，并把 PERSISTENT 归回 none（保证模型完整）。
        final BlockState updated = state
                .setValue(STYLE, IBlock.getStatePropertySafe(target, STYLE))
                .setValue(ARROW_DIRECTION, IBlock.getStatePropertySafe(target, ARROW_DIRECTION))
                .setValue(PERSISTENT, EnumPersistent.NONE);
        if (updated != state) {
            world.setBlockAndUpdate(pos, updated);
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
