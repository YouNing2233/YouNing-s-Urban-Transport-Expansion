package younin.use.block;

import mtr.mappings.BlockEntityMapper;
import mtr.mappings.Text;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * 站名投影仪（北京、22号线）：行为与 {@link BlockStationNameProjectorBj} 完全一致（贴墙薄片、
 * 刷子右键切换缩放），唯一区别是渲染器用「演示春风楷」字体绘制站名。
 *
 * <p>独立方块实体类型，见 {@code UseBlockEntityTypes.STATION_NAME_PROJECTOR_BJ_22}。</p>
 */
public class BlockStationNameProjectorBj22 extends BlockStationNameProjectorBj {

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Tile(pos, state);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable BlockGetter world, List<Component> tooltip, TooltipFlag options) {
        tooltip.add(Text.translatable("tooltip.use.station_name_projector_bj_22").withStyle(ChatFormatting.GRAY));
    }

    public static class Tile extends BlockEntityMapper {
        public Tile(BlockPos pos, BlockState state) {
            super(younin.use.UseBlockEntityTypes.STATION_NAME_PROJECTOR_BJ_22.get(), pos, state);
        }
    }
}
