/*
 * 移植自天津地铁 MTR3 适配版（Tianjin Metro MTR3 Adapted Edition）
 * 原作者：ZiYueCommentary 及贡献者；本文件为 MIT 许可下的二次修改。
 * 原文件：block/BlockPIDSTianjinSingle.java
 */
package younin.use.block;

import mtr.block.IBlock;
import mtr.mappings.BlockEntityMapper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import younin.use.UseBlockEntityTypes;

import org.jetbrains.annotations.Nullable;

/**
 * Single-row (single-face) PIDS — Tianjin Metro.
 * The screen occupies two blocks: the data block ({@code should_render=true}) stores the
 * configuration and renders the front face, while the block placed to its right
 * ({@code should_render=false}) is only a dummy half that renders nothing.
 *
 * <p>Port of {@code BlockPidsBjSingle} from the upstream Mapping API implementation.
 * Adapted to the non-Mapping MTR 1.20.1 API used by this Architectury project.</p>
 *
 * @author ZiYueCommentary (original Mapping-API implementation)
 * @author __Lingxii__ (Architectury multi-platform port)
 * @see BlockPidsBj
 */
public class BlockPidsBjSingle extends BlockPidsBj {

    public static final BooleanProperty SHOULD_RENDER = BooleanProperty.create("should_render");

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState newState, LevelAccessor world, BlockPos pos, BlockPos posFrom) {
        // Never break the screen on neighbour updates (the dummy half is managed by setPlacedBy/playerWillDestroy).
        return state;
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        final Direction direction = ctx.getHorizontalDirection();
        return IBlock.isReplaceable(ctx, direction.getClockWise(), 2)
                ? defaultBlockState().setValue(FACING, direction).setValue(SHOULD_RENDER, true)
                : null;
    }

    @Override
    public boolean canStoreData(BlockGetter world, BlockPos pos) {
        return IBlock.getStatePropertySafe(world, pos, SHOULD_RENDER);
    }

    @Override
    public BlockPos getBlockPosWithData(BlockGetter world, BlockPos pos) {
        if (canStoreData(world, pos)) {
            return pos;
        } else {
            final Direction direction = IBlock.getStatePropertySafe(world, pos, FACING);
            return pos.relative(IBlock.getStatePropertySafe(world, pos, SHOULD_RENDER) ? direction.getClockWise() : direction.getCounterClockWise());
        }
    }

    @Override
    public void setPlacedBy(Level world, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack itemStack) {
        if (!world.isClientSide) {
            final Direction direction = IBlock.getStatePropertySafe(state, FACING);
            world.setBlock(pos.relative(direction.getClockWise()), defaultBlockState().setValue(FACING, direction).setValue(SHOULD_RENDER, false), 3);
            world.updateNeighborsAt(pos, Blocks.AIR);
            state.updateNeighbourShapes(world, pos, 3);
        }
    }

    @Override
    public void playerWillDestroy(Level world, BlockPos pos, BlockState state, Player player) {
        final Direction direction = IBlock.getStatePropertySafe(state, FACING);
        // Break the counterpart half; the base class must not be called here because it would
        // remove the block in front of the screen (pos.relative(FACING)) instead of the dummy half.
        IBlock.onBreakCreative(world, player, pos.relative(IBlock.getStatePropertySafe(state, SHOULD_RENDER) ? direction.getClockWise() : direction.getCounterClockWise()));
        world.destroyBlock(pos, false, player);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(SHOULD_RENDER);
    }

    @Override
    public BlockEntityMapper createBlockEntity(BlockPos pos, BlockState state) {
        return new TileEntityBlockPidsBjSingle(pos, state);
    }

    /**
     * Single-row PIDS block entity. Extends the main PIDS tile entity (so the shared config
     * screen and packets keep working) but is registered with its own block entity type.
     */
    public static class TileEntityBlockPidsBjSingle extends TileEntityBlockPidsBj {

        public TileEntityBlockPidsBjSingle(BlockPos pos, BlockState state) {
            super(BlockEntityTypes.PIDS_BJ_SINGLE_TILE_ENTITY.get(), pos, state);
        }

        /**
         * Constructor for subclasses that register their own block entity type
         * (for example the Line 2 single-faced variant).
         */
        protected TileEntityBlockPidsBjSingle(net.minecraft.world.level.block.entity.BlockEntityType<?> type, BlockPos pos, BlockState state) {
            super(type, pos, state);
        }
    }
}
