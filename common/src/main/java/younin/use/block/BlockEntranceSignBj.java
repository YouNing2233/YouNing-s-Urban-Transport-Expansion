package younin.use.block;

import mtr.block.IBlock;
import mtr.mappings.BlockEntityClientSerializableMapper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import younin.use.UseBlockEntityTypes;

/**
 * 出入口站牌（北京）：单格贴墙正方形牌面（1×1 满幅）。
 *
 * <p>牌面内容由方块实体渲染器按 MTR 数据动态绘制：站名、线路与线路色直接取方块所在
 * 车站的 MTR 数据；出口字母/数字（默认 A，1~3 位）存在方块实体里，用刷子右键打开
 * 输入界面修改（只接受 A-Z、0-9）。方块本身不发光（lightLevel 默认 0）。</p>
 */
public class BlockEntranceSignBj extends HorizontalDirectionalBlock implements EntityBlock {

    public BlockEntranceSignBj() {
        super(Properties.of().requiresCorrectToolForDrops().strength(2).noOcclusion());
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    /**
     * 放置：必须点墙的侧面（与站名牌一致），FACING 指向墙内。
     * 此前用玩家视角方向（getHorizontalDirection），边走边放时朝向会偏离墙面，
     * 牌面斜着浮在空中；现在牌面永远垂直于所点的墙面。
     */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        final Direction face = ctx.getClickedFace();
        if (face.getAxis().isVertical()) {
            return null;
        }
        final Direction facing = face.getOpposite();
        if (ctx.getLevel().getBlockState(ctx.getClickedPos().relative(facing)).isAir()) {
            return null;
        }
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return IBlock.getVoxelShapeByDirection(0, 0, 0, 16, 16, 1, IBlock.getStatePropertySafe(state, FACING));
    }

    @Override
    public InteractionResult use(BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!player.getItemInHand(hand).is(mtr.Items.BRUSH.get())) {
            return InteractionResult.PASS;
        }
        if (world.isClientSide) {
            final BlockEntity entity = world.getBlockEntity(pos);
            final String exit = entity instanceof Tile tile ? tile.getExit() : "A";
            younin.use.client.UseClientHooks.openEntranceExit(pos, exit);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Tile(pos, state);
    }

    /** 存出口编号（字母/数字，最多 3 位，默认 "A"）。 */
    public static class Tile extends BlockEntityClientSerializableMapper {
        private static final String KEY_EXIT = "exit";
        private String exit = "A";

        public Tile(BlockPos pos, BlockState state) {
            super(UseBlockEntityTypes.ENTRANCE_SIGN_BJ.get(), pos, state);
        }

        public String getExit() {
            return exit;
        }

        public void setExit(String value) {
            final String cleaned = sanitize(value);
            if (cleaned.equals(exit)) {
                return;
            }
            exit = cleaned;
            syncData();
        }

        @Override
        public void readCompoundTag(CompoundTag tag) {
            super.readCompoundTag(tag);
            exit = tag.contains(KEY_EXIT) ? sanitize(tag.getString(KEY_EXIT)) : "A";
        }

        @Override
        public void writeCompoundTag(CompoundTag tag) {
            super.writeCompoundTag(tag);
            tag.putString(KEY_EXIT, exit);
        }

        /** 只保留大写字母 A-Z 与数字 0-9，最多 3 位；为空则回退 "A"。 */
        public static String sanitize(String raw) {
            if (raw == null) {
                return "A";
            }
            final StringBuilder sb = new StringBuilder(3);
            for (int i = 0; i < raw.length() && sb.length() < 3; i++) {
                final char c = Character.toUpperCase(raw.charAt(i));
                if ((c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9')) {
                    sb.append(c);
                }
            }
            return sb.length() == 0 ? "A" : sb.toString();
        }
    }
}
