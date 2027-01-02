package younin.use.block;

import mtr.block.BlockRouteSignBase;
import mtr.block.BlockRouteSignStandingMetal;
import mtr.block.BlockRouteSignWallMetal;
import mtr.block.IBlock;
import mtr.mappings.BlockEntityMapper;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import younin.use.UseBlockEntityTypes;

/**
 * 北京路线牌：继承 MTR 原版两种无灯金属路线牌，外观/碰撞/放置/刷子交互全部复用原版，
 * 只把方块实体换成 USE 自己的类型，以便绑定自绘渲染器。
 *
 * <p>方块实体继承 {@link BlockRouteSignBase.TileEntityRouteSignBase}，因此 MTR 的刷子配置界面
 * （RailwaySignScreen / PacketTrainDataGuiServer）按 instanceof 写 platformId 的流程可以直接复用。</p>
 *
 * <p>持久化加固：MTR 只写 {@code platform_id} 一个键，若只写进了半格或客户端重进时读取异常，
 * 牌面会回退成「方块所在站台第一条线路」。这里额外用 {@code use_platform_id} 双写，
 * 并在 setPlatformId 时把同一方块上下两半格同步写入，读取时任取非零值。</p>
 */
public final class BlockRouteSignBj {

    private BlockRouteSignBj() {
    }

    public static class Wall extends BlockRouteSignWallMetal {
        @Override
        public BlockEntityMapper createBlockEntity(BlockPos pos, BlockState state) {
            return new TileWall(pos, state);
        }
    }

    public static class Standing extends BlockRouteSignStandingMetal {
        @Override
        public BlockEntityMapper createBlockEntity(BlockPos pos, BlockState state) {
            return new TileStanding(pos, state);
        }
    }

    /** 北京竖版路线牌（照片样式，独立于旧 S1 版式）：墙上。 */
    public static class VerticalWall extends BlockRouteSignWallMetal {
        @Override
        public BlockEntityMapper createBlockEntity(BlockPos pos, BlockState state) {
            return new TileVerticalWall(pos, state);
        }
    }

    /** 北京竖版路线牌（照片样式）：立柱。 */
    public static class VerticalStanding extends BlockRouteSignStandingMetal {
        @Override
        public BlockEntityMapper createBlockEntity(BlockPos pos, BlockState state) {
            return new TileVerticalStanding(pos, state);
        }
    }

    /** 共用的持久化基类：双键 NBT + 半格同步。 */
    public abstract static class TileBase extends BlockRouteSignBase.TileEntityRouteSignBase {
        private static final String KEY_OWN = "use_platform_id";
        private long ownPlatformId;

        protected TileBase(BlockEntityType<?> type, BlockPos pos, BlockState state) {
            super(type, pos, state);
        }

        /** 同一方块另一半格的位置：UPPER 取下方，LOWER 取上方。 */
        public BlockPos siblingPos() {
            final BlockState state = getBlockState();
            final boolean upper = IBlock.getStatePropertySafe(state, IBlock.HALF) == DoubleBlockHalf.UPPER;
            return upper ? worldPosition.below() : worldPosition.above();
        }

        @Override
        public long getPlatformId() {
            final long id = super.getPlatformId();
            return id != 0 ? id : ownPlatformId;
        }

        @Override
        public void setPlatformId(long platformId) {
            ownPlatformId = platformId;
            super.setPlatformId(platformId);
            System.out.println("[USE-RS] setPlatformId " + worldPosition + " -> " + platformId);
            // 同步写到另一半格的方块实体，避免上下半格数据不一致
            if (level != null) {
                final BlockEntity other = level.getBlockEntity(siblingPos());
                if (other instanceof TileBase otherTile && otherTile != this) {
                    if (otherTile.getPlatformId() != platformId) {
                        otherTile.setPlatformId(platformId);
                    } else {
                        otherTile.ownPlatformId = platformId;
                    }
                }
            }
        }

        @Override
        public void readCompoundTag(CompoundTag tag) {
            super.readCompoundTag(tag);
            ownPlatformId = tag.contains(KEY_OWN) ? tag.getLong(KEY_OWN) : super.getPlatformId();
            if (super.getPlatformId() == 0 && ownPlatformId != 0) {
                super.setPlatformId(ownPlatformId);
            }
        }

        @Override
        public void writeCompoundTag(CompoundTag tag) {
            super.writeCompoundTag(tag);
            tag.putLong(KEY_OWN, getPlatformId());
        }
    }

    public static class TileWall extends TileBase {
        public TileWall(BlockPos pos, BlockState state) {
            super(UseBlockEntityTypes.ROUTE_SIGN_BJ_WALL.get(), pos, state);
        }
    }

    public static class TileStanding extends TileBase {
        public TileStanding(BlockPos pos, BlockState state) {
            super(UseBlockEntityTypes.ROUTE_SIGN_BJ_STANDING.get(), pos, state);
        }
    }

    public static class TileVerticalWall extends TileBase {
        public TileVerticalWall(BlockPos pos, BlockState state) {
            super(UseBlockEntityTypes.ROUTE_SIGN_BJ_VERTICAL_WALL.get(), pos, state);
        }
    }

    public static class TileVerticalStanding extends TileBase {
        public TileVerticalStanding(BlockPos pos, BlockState state) {
            super(UseBlockEntityTypes.ROUTE_SIGN_BJ_VERTICAL_STANDING.get(), pos, state);
        }
    }
}
