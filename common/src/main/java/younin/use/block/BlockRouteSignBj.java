package younin.use.block;

import mtr.block.BlockRouteSignBase;
import mtr.block.BlockRouteSignStandingMetal;
import mtr.block.BlockRouteSignWallMetal;
import mtr.mappings.BlockEntityMapper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import younin.use.UseBlockEntityTypes;

/**
 * 北京路线牌：继承 MTR 原版两种无灯金属路线牌，外观/碰撞/放置/刷子交互全部复用原版，
 * 只把方块实体换成 USE 自己的类型，以便绑定自绘渲染器。
 *
 * <p>方块实体继承 {@link BlockRouteSignBase.TileEntityRouteSignBase}，因此 MTR 的刷子配置界面
 * （RailwaySignScreen / PacketTrainDataGuiServer）按 instanceof 写 platformId 的流程可以直接复用。</p>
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

    public static class TileWall extends BlockRouteSignBase.TileEntityRouteSignBase {
        public TileWall(BlockPos pos, BlockState state) {
            super(UseBlockEntityTypes.ROUTE_SIGN_BJ_WALL.get(), pos, state);
        }
    }

    public static class TileStanding extends BlockRouteSignBase.TileEntityRouteSignBase {
        public TileStanding(BlockPos pos, BlockState state) {
            super(UseBlockEntityTypes.ROUTE_SIGN_BJ_STANDING.get(), pos, state);
        }
    }
}
