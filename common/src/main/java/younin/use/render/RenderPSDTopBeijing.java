package younin.use.render;

import com.mojang.blaze3d.vertex.PoseStack;
import mtr.block.BlockPSDAPGDoorBase;
import mtr.block.BlockPSDAPGBase;
import mtr.block.BlockPSDAPGGlassEndBase;
import mtr.block.BlockPSDTop;
import mtr.block.IBlock;
import mtr.client.ClientData;
import mtr.client.IDrawing;
import mtr.data.IGui;
import mtr.mappings.BlockEntityRendererMapper;
import mtr.mappings.UtilitiesClient;
import mtr.render.RenderTrains;
import mtr.render.StoredMatrixTransformations;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import younin.use.block.BlockPSDTopBeijing;
import younin.use.client.BjPlateTextures;
import younin.use.client.PlateTextures;

import static mtr.block.IBlock.SIDE_EXTENDED;
import static mtr.render.RenderRouteBase.getShadingColor;
import static net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING;

/**
 * 北京款吊板渲染器。
 *
 * <p>端片几何、UV 切分、色带位置逐行照抄 TJM 的 {@code RenderPSDTopTianjin}。</p>
 *
 * <p>但 MTR 3.6.x 的 {@code RenderRouteBase.render()} 是 {@code final}，无法像 TJM 那样继承后覆盖，
 * 因此改挂 {@link BlockEntityRendererMapper}，在 {@link #render} 内部复刻同样的流程。</p>
 */
public class RenderPSDTopBeijing extends BlockEntityRendererMapper<BlockPSDTopBeijing.TileEntityPSDTopBeijing> implements IGui {

    private static final float Z = (2F - SMALL_OFFSET_16) / 16F;
    private static final float TOP_PADDING = 7.5F / 16F;
    private static final float BOTTOM_PADDING = 1.5F / 16F;
    private static final float SIDE_PADDING = 0.125F / 16F;
    private static final float COLOR_STRIP_START = 14.5F / 16F;
    private static final float COLOR_STRIP_END = 15F / 16F;

    private static final float END_FRONT_OFFSET = 1 / (Mth.SQRT_OF_TWO * 16);
    private static final float BOTTOM_DIAGONAL_OFFSET = ((float) Math.sqrt(3) - 1) / 32;
    private static final float ROOT_TWO_SCALED = Mth.SQRT_OF_TWO / 16;
    private static final float BOTTOM_END_DIAGONAL_OFFSET = END_FRONT_OFFSET - BOTTOM_DIAGONAL_OFFSET / Mth.SQRT_OF_TWO;

    private static final int MAX_GROUP_SIZE = 24;
    private static final ResourceLocation END_CAP_TEXTURE = new ResourceLocation("mtr", "textures/block/psd_top.png");

    public RenderPSDTopBeijing(BlockEntityRendererProvider.Context context) {
        super(context.getBlockEntityRenderDispatcher());
    }

    @Override
    public void render(BlockPSDTopBeijing.TileEntityPSDTopBeijing entity, float tickDelta, PoseStack matrices, MultiBufferSource vertexConsumers, int light, int overlay) {
        final Level world = entity.getLevel();
        if (world == null) {
            return;
        }

        final BlockPos pos = entity.getBlockPos();
        final BlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof BlockPSDTopBeijing)) {
            return;
        }
        final Direction facing = IBlock.getStatePropertySafe(state, FACING);

        final StoredMatrixTransformations storedMatrixTransformations = new StoredMatrixTransformations();
        storedMatrixTransformations.add(matricesNew -> {
            matricesNew.translate(0.5 + pos.getX(), pos.getY(), 0.5 + pos.getZ());
            UtilitiesClient.rotateYDegrees(matricesNew, -facing.toYRot());
        });

        renderEndCaps(storedMatrixTransformations.copy(), state, facing, light);

        if (RenderTrains.shouldNotRender(pos, RenderTrains.maxTrainRenderDistance, null)) {
            return;
        }

        final long platformId = entity.getPlatformId(ClientData.PLATFORMS, ClientData.DATA_CACHE);
        if (platformId == 0) {
            return;
        }

        storedMatrixTransformations.add(matricesNew -> {
            matricesNew.translate(0, 1, 0);
            UtilitiesClient.rotateZDegrees(matricesNew, 180);
            matricesNew.translate(-0.5, -getAdditionalOffset(state), Z);
        });

        final int leftBlocks = getTextureNumber(world, pos, facing, true);
        final int rightBlocks = getTextureNumber(world, pos, facing, false);
        final int totalBlocks = leftBlocks + rightBlocks + 1;
        final int color = getShadingColor(facing, ARGB_WHITE);
        final PlateType type = getPlateType(world, pos, state);

        // 方向牌 / 站名牌固定跨 2 块（一扇门就是 2 格）；线路图按整组块数
        final int textureBlocks = type == PlateType.ROUTE ? totalBlocks : 2;
        // 与 MTR 原生 RenderRouteBase 完全一致：flip = arrow_direction == 2（右箭头）时线路图镜像
        final int arrowDirection = IBlock.getStatePropertySafe(state, BlockPSDTop.ARROW_DIRECTION);
        final boolean flipRoute = arrowDirection == 2;

        if (type != PlateType.NONE
                && leftBlocks < textureBlocks
                && getEffectiveSide(world, pos) != IBlock.EnumSide.SINGLE) {
            final float width = textureBlocks - SIDE_PADDING * 2;
            final float height = 1 - TOP_PADDING - BOTTOM_PADDING;

            final ResourceLocation texture = switch (type) {
                case DIRECTION -> BjPlateTextures.directionArrow(platformId, (arrowDirection & 0b01) > 0, (arrowDirection & 0b10) > 0, width / height);
                case STATION_NAME -> BjPlateTextures.stationNamePlate(platformId, width / height);
                case ROUTE -> state.getBlock() instanceof younin.use.block.BlockPSDTopStationNameBeijing8
                        ? BjPlateTextures.routeMap12(platformId, totalBlocks, flipRoute)
                        : BjPlateTextures.routeMap(platformId, totalBlocks, flipRoute);
                default -> null;
            };

            if (texture != null) {
                final float u0 = leftBlocks / (float) textureBlocks;
                final float u1 = (leftBlocks + 1F) / textureBlocks;
                RenderTrains.scheduleRender(texture, false, RenderTrains.QueuedRenderLayer.EXTERIOR, (matricesNew, vertexConsumer) -> {
                    storedMatrixTransformations.transform(matricesNew);
                    IDrawing.drawTexture(matricesNew, vertexConsumer,
                            leftBlocks == 0 ? SIDE_PADDING : 0, TOP_PADDING, 0,
                            1 - (rightBlocks == 0 ? SIDE_PADDING : 0), 1 - BOTTOM_PADDING, 0,
                            u0, 0, u1, 1,
                            facing.getOpposite(), color, light);
                    matricesNew.popPose();
                });
            }
        }

        // 贴图底条与 MTR 的 colorStrip 都用 MTR 线路色，两条拼在一起正好是一条完整的色带
        renderColorStrip(storedMatrixTransformations, platformId, state, facing.getOpposite(), color, light);
    }

    /** 内容类型：方向牌 / 站名牌 / 线路图 / 无。 */
    private enum PlateType {
        DIRECTION, STATION_NAME, ROUTE, NONE
    }

    /**
     * 内容类型判定。
     *
     * <ul>
     *   <li>12 号线专用吊板：门上方固定站名牌（同原 8 号线款式）；12 号线玻璃上方固定 12 号线版线路图；
     *       {@code PERSISTENT} 只管整格/半格外观。</li>
     *   <li>{@code PERSISTENT != none}：{@code PERSISTENT} 已经记住了内容（剪刀剪过），
     *       <strong>不再依赖下方方块</strong>——因此拆掉下方玻璃后仍会显示原来的线路图 / 站名牌 / 方向牌。</li>
     *   <li>{@code PERSISTENT = none}：跟随下方方块（门→方向牌、玻璃端→不显示、玻璃→线路图、什么都没有→不显示）。</li>
     * </ul>
     */
    private static PlateType getPlateType(Level world, BlockPos pos, BlockState state) {
        // 12 号线专用吊板：下方是 12 号线玻璃 → 固定 12 号线版线路图；否则（门等）→ 固定站名牌（同原 8 号线款式）。
        // PERSISTENT 只负责外观（none=整格 / 其它=半格）
        if (state.getBlock() instanceof younin.use.block.BlockPSDTopStationNameBeijing8) {
            final BlockState stateBelow = world.getBlockState(pos.below());
            if (stateBelow.getBlock() instanceof younin.use.block.BlockPSDGlassBeijing12) {
                return PlateType.ROUTE;
            }
            if (stateBelow.isAir()) {
                // 玻璃只被拆了上半截、底座还在：继续按底座类型显示，内容不突变
                final Block blockBase = world.getBlockState(pos.below(2)).getBlock();
                if (blockBase instanceof younin.use.block.BlockPSDGlassBeijing12) {
                    return PlateType.ROUTE;
                }
            }
            return PlateType.STATION_NAME;
        }
        final BlockPSDTop.EnumPersistent persistent = IBlock.getStatePropertySafe(state, BlockPSDTop.PERSISTENT);
        if (persistent != BlockPSDTop.EnumPersistent.NONE) {
            // 内容已固化在 PERSISTENT 上，与下方方块是否存在无关（拆玻璃后内容不丢）
            return switch (persistent) {
                case ARROW -> PlateType.DIRECTION;
                case ROUTE -> PlateType.ROUTE;
                case BLANK -> PlateType.STATION_NAME;
                default -> PlateType.NONE;
            };
        }
        final Block blockBelow = world.getBlockState(pos.below()).getBlock();
        if (blockBelow instanceof BlockPSDAPGDoorBase) {
            return PlateType.DIRECTION;
        } else if (blockBelow instanceof BlockPSDAPGGlassEndBase) {
            return PlateType.NONE;
        } else if (blockBelow instanceof BlockPSDAPGBase) {
            // 普通玻璃：显示线路图
            return PlateType.ROUTE;
        }
        // 下方已无 PSD（被拆除）且没被剪刀固化内容：不显示内容
        return PlateType.NONE;
    }

    /**
     * 实时读取下方那一格（门 / 玻璃）的 side。
     *
     * <p>MTR 的 {@code connectGlass} 改的是玻璃的<strong>左右邻居</strong>，而吊板在玻璃上方，
     * 玻璃左右变化不会触发吊板的 {@code updateShape}，吊板自己的 SIDE_EXTENDED 会一直停在旧值。
     * 因此渲染时直接读下方方块的状态，不再依赖吊板状态是否已同步。</p>
     */
    /**
     * 判断这块吊板在一组里的位置（左/中/右）。
     *
     * <p>优先读<strong>下方方块</strong>的实时 side（玻璃左右变化不一定触发吊板 updateShape，读下方更可靠）。
     * 但下方方块被拆除后就没有 side 可读了，此时<strong>回退到吊板自身保存的 {@code SIDE_EXTENDED}</strong>，
     * 否则会返回 {@code SINGLE}，导致渲染被跳过、牌面内容整块消失。</p>
     */
    /**
     * 判断这块吊板在一组里的位置（左/中/右）。
     *
     * <p><strong>半格挂牌（{@code PERSISTENT != none}）是独立悬挂的</strong>，位置固定以吊板自身
     * {@code SIDE_EXTENDED} 为准——否则下方换成另一扇门/玻璃时，读到的 side 会串组，
     * 导致分组算错、牌面内容整块消失。</p>
     *
     * <p>完整吊板（{@code PERSISTENT = none}）优先读下方方块的实时 side
     * （玻璃左右变化不一定触发吊板 updateShape，读下方更可靠）；下方被拆走时回退到自身值。</p>
     */
    private static IBlock.EnumSide getEffectiveSide(Level world, BlockPos pos) {
        final BlockState selfState = world.getBlockState(pos);
        if (IBlock.getStatePropertySafe(selfState, BlockPSDTop.PERSISTENT) != BlockPSDTop.EnumPersistent.NONE) {
            return IBlock.getStatePropertySafe(selfState, SIDE_EXTENDED);
        }
        final BlockState below = world.getBlockState(pos.below());
        final Block block = below.getBlock();
        if (block instanceof BlockPSDAPGDoorBase) {
            return IBlock.getStatePropertySafe(below, IBlock.SIDE);
        }
        if (block instanceof BlockPSDAPGBase) {
            return IBlock.getStatePropertySafe(below, SIDE_EXTENDED);
        }
        // 下方已无 PSD（被拆除）：用吊板自身记录的位置，保证仍能正常绘制
        return IBlock.getStatePropertySafe(selfState, SIDE_EXTENDED);
    }

    /** 沿门墙数连续的同类吊板数量；边界判断用下方方块的实时 side。 */
    private static int getTextureNumber(Level world, BlockPos pos, Direction facing, boolean searchLeft) {
        int number = 0;
        final Block thisBlock = world.getBlockState(pos).getBlock();

        while (true) {
            final BlockPos checkPos = pos.relative(searchLeft ? facing.getCounterClockWise() : facing.getClockWise(), number);
            final BlockState checkState = world.getBlockState(checkPos);

            if (checkState.getBlock() != thisBlock) {
                break;
            }

            final IBlock.EnumSide side = getEffectiveSide(world, checkPos);
            final boolean isLeft = side == IBlock.EnumSide.LEFT;
            final boolean isRight = side == IBlock.EnumSide.RIGHT;

            if (number == 0 || (searchLeft ? !isRight : !isLeft)) {
                number++;
                if (searchLeft ? isLeft : isRight) {
                    break;
                }
            } else {
                break;
            }

            if (number > MAX_GROUP_SIZE) {
                break;
            }
        }

        return number - 1;
    }

    private static float getAdditionalOffset(BlockState state) {
        return IBlock.getStatePropertySafe(state, BlockPSDTop.PERSISTENT) == BlockPSDTop.EnumPersistent.NONE ? 0 : BlockPSDTop.PERSISTENT_OFFSET_SMALL;
    }

    // ── 端片（照抄 TJM renderAdditionalUnmodified）────────────────

    private void renderEndCaps(StoredMatrixTransformations storedMatrixTransformations, BlockState state, Direction facing, int light) {
        final boolean airLeft = IBlock.getStatePropertySafe(state, BlockPSDTop.AIR_LEFT);
        final boolean airRight = IBlock.getStatePropertySafe(state, BlockPSDTop.AIR_RIGHT);
        final boolean persistent = IBlock.getStatePropertySafe(state, BlockPSDTop.PERSISTENT) != BlockPSDTop.EnumPersistent.NONE;
        if (!airLeft && !airRight || persistent) {
            return;
        }

        RenderTrains.scheduleRender(END_CAP_TEXTURE, false, RenderTrains.QueuedRenderLayer.EXTERIOR, (matricesNew, vertexConsumer) -> {
            storedMatrixTransformations.transform(matricesNew);
            if (airLeft) {
                IDrawing.drawTexture(matricesNew, vertexConsumer, -0.125F, 0, 0.5F, 0.5F, 0, -0.125F, 0.5F, 1, -0.125F, -0.125F, 1, 0.5F, 0, 0, 1, 1, facing, -1, light);
                IDrawing.drawTexture(matricesNew, vertexConsumer, 0.5F - END_FRONT_OFFSET, 0.0625F, -0.5F - END_FRONT_OFFSET, -0.25F - END_FRONT_OFFSET, 0.0625F, 0.25F - END_FRONT_OFFSET, -0.25F - END_FRONT_OFFSET, 1, 0.25F - END_FRONT_OFFSET, 0.5F - END_FRONT_OFFSET, 1, -0.5F - END_FRONT_OFFSET, 0, 0, 1, 0.9375F, facing.getOpposite(), -1, light);
                IDrawing.drawTexture(matricesNew, vertexConsumer, 0.5F - BOTTOM_END_DIAGONAL_OFFSET, BOTTOM_DIAGONAL_OFFSET, -0.5F - BOTTOM_END_DIAGONAL_OFFSET, -0.25F - BOTTOM_END_DIAGONAL_OFFSET, BOTTOM_DIAGONAL_OFFSET, 0.25F - BOTTOM_END_DIAGONAL_OFFSET, -0.25F - END_FRONT_OFFSET, 0.0625F, 0.25F - END_FRONT_OFFSET, 0.5F - END_FRONT_OFFSET, 0.0625F, -0.5F - END_FRONT_OFFSET, 0, 0.9375F, 1, 0.96875F, facing.getOpposite(), -1, light);
                IDrawing.drawTexture(matricesNew, vertexConsumer, 0.5F, 0, -0.5F, -0.25F, 0, 0.25F, -0.25F - BOTTOM_END_DIAGONAL_OFFSET, BOTTOM_DIAGONAL_OFFSET, 0.25F - BOTTOM_END_DIAGONAL_OFFSET, 0.5F - BOTTOM_END_DIAGONAL_OFFSET, BOTTOM_DIAGONAL_OFFSET, -0.5F - BOTTOM_END_DIAGONAL_OFFSET, 0, 0.96875F, 1, 1, facing.getOpposite(), -1, light);
                IDrawing.drawTexture(matricesNew, vertexConsumer, 0.5F, SMALL_OFFSET, -0.125F, -0.125F, SMALL_OFFSET, 0.5F, -0.125F, SMALL_OFFSET, 0.125F, 0.5F, SMALL_OFFSET, -0.5F, 0.125F, 0.125F, 0.1875F, 0.1875F, facing, -1, light);
                IDrawing.drawTexture(matricesNew, vertexConsumer, 0.5F, 1 - SMALL_OFFSET, -0.5F, -0.125F, 1 - SMALL_OFFSET, 0.125F, -0.125F, 1 - SMALL_OFFSET, 0.5F, 0.5F, 1 - SMALL_OFFSET, -0.125F, 0.125F, 0.125F, 0.1875F, 0.1875F, Direction.UP, -1, light);
                IDrawing.drawTexture(matricesNew, vertexConsumer, 0.5F - END_FRONT_OFFSET, 1 - SMALL_OFFSET, -0.5F - END_FRONT_OFFSET, -0.125F - ROOT_TWO_SCALED, 1 - SMALL_OFFSET, 0.125F, -0.125F, 1 - SMALL_OFFSET, 0.125F, 0.5F, 1 - SMALL_OFFSET, -0.5F, 0.125F, 0.125F, 0.1875F, 0.1875F, Direction.UP, -1, light);
                IDrawing.drawTexture(matricesNew, vertexConsumer, 0.5F, 0.0625F, -0.5F, 0.5F - END_FRONT_OFFSET, 0.0625F, -0.5F - END_FRONT_OFFSET, 0.5F - END_FRONT_OFFSET, 1, -0.5F - END_FRONT_OFFSET, 0.5F, 1, -0.5F, 0.9375F, 0, 1, 0.9375F, facing, -1, light);
                IDrawing.drawTexture(matricesNew, vertexConsumer, 0.5F, 0, -0.5F, 0.5F - BOTTOM_END_DIAGONAL_OFFSET, BOTTOM_DIAGONAL_OFFSET, -0.5F - BOTTOM_END_DIAGONAL_OFFSET, 0.5F - END_FRONT_OFFSET, 0.0625F, -0.5F - END_FRONT_OFFSET, 0.5F, 0.0625F, -0.5F, 0.9375F, 0.9375F, 1, 1, facing, -1, light);
            }
            if (airRight) {
                IDrawing.drawTexture(matricesNew, vertexConsumer, -0.5F, 0, -0.125F, 0.125F, 0, 0.5F, 0.125F, 1, 0.5F, -0.5F, 1, -0.125F, 0, 0, 1, 1, facing, -1, light);
                IDrawing.drawTexture(matricesNew, vertexConsumer, 0.25F + END_FRONT_OFFSET, 0.0625F, 0.25F - END_FRONT_OFFSET, -0.5F + END_FRONT_OFFSET, 0.0625F, -0.5F - END_FRONT_OFFSET, -0.5F + END_FRONT_OFFSET, 1, -0.5F - END_FRONT_OFFSET, 0.25F + END_FRONT_OFFSET, 1, 0.25F - END_FRONT_OFFSET, 0, 0, 1, 0.9375F, facing.getOpposite(), -1, light);
                IDrawing.drawTexture(matricesNew, vertexConsumer, 0.25F + BOTTOM_END_DIAGONAL_OFFSET, BOTTOM_DIAGONAL_OFFSET, 0.25F - BOTTOM_END_DIAGONAL_OFFSET, -0.5F + BOTTOM_END_DIAGONAL_OFFSET, BOTTOM_DIAGONAL_OFFSET, -0.5F - BOTTOM_END_DIAGONAL_OFFSET, -0.5F + END_FRONT_OFFSET, 0.0625F, -0.5F - END_FRONT_OFFSET, 0.25F + END_FRONT_OFFSET, 0.0625F, 0.25F - END_FRONT_OFFSET, 0, 0.9375F, 1, 0.96875F, facing.getOpposite(), -1, light);
                IDrawing.drawTexture(matricesNew, vertexConsumer, 0.25F, 0, 0.25F, -0.5F, 0, -0.5F, -0.5F + BOTTOM_END_DIAGONAL_OFFSET, BOTTOM_DIAGONAL_OFFSET, -0.5F - BOTTOM_END_DIAGONAL_OFFSET, 0.25F + BOTTOM_END_DIAGONAL_OFFSET, BOTTOM_DIAGONAL_OFFSET, 0.25F - BOTTOM_END_DIAGONAL_OFFSET, 0, 0.96875F, 1, 1, facing.getOpposite(), -1, light);
                IDrawing.drawTexture(matricesNew, vertexConsumer, 0.125F, SMALL_OFFSET, 0.5F, -0.5F, SMALL_OFFSET, -0.125F, -0.5F, SMALL_OFFSET, -0.5F, 0.125F, SMALL_OFFSET, 0.125F, 0.125F, 0.125F, 0.1875F, 0.1875F, facing, -1, light);
                IDrawing.drawTexture(matricesNew, vertexConsumer, 0.125F, 1 - SMALL_OFFSET, 0.125F, -0.5F, 1 - SMALL_OFFSET, -0.5F, -0.5F, 1 - SMALL_OFFSET, -0.125F, 0.125F, 1 - SMALL_OFFSET, 0.5F, 0.125F, 0.125F, 0.1875F, 0.1875F, Direction.UP, -1, light);
                IDrawing.drawTexture(matricesNew, vertexConsumer, 0.125F + ROOT_TWO_SCALED, 1 - SMALL_OFFSET, 0.125F, -0.5F + END_FRONT_OFFSET, 1 - SMALL_OFFSET, -0.5F - END_FRONT_OFFSET, -0.5F, 1 - SMALL_OFFSET, -0.5F, 0.125F, 1 - SMALL_OFFSET, 0.125F, 0.125F, 0.125F, 0.1875F, 0.1875F, Direction.UP, -1, light);
                IDrawing.drawTexture(matricesNew, vertexConsumer, -0.5F + END_FRONT_OFFSET, 0.0625F, -0.5F - END_FRONT_OFFSET, -0.5F, 0.0625F, -0.5F, -0.5F, 1, -0.5F, -0.5F + END_FRONT_OFFSET, 1, -0.5F - END_FRONT_OFFSET, 0, 0, 0.0625F, 0.9375F, facing, -1, light);
                IDrawing.drawTexture(matricesNew, vertexConsumer, -0.5F + BOTTOM_END_DIAGONAL_OFFSET, BOTTOM_DIAGONAL_OFFSET, -0.5F - BOTTOM_END_DIAGONAL_OFFSET, -0.5F, 0, -0.5F, -0.5F, 0.0625F, -0.5F, -0.5F + END_FRONT_OFFSET, 0.0625F, -0.5F - END_FRONT_OFFSET, 0, 0.9375F, 0.0625F, 1, facing, -1, light);
            }
            matricesNew.popPose();
        });
    }

    /** 底部色带（照抄 TJM renderAdditional）。 */
    private void renderColorStrip(StoredMatrixTransformations storedMatrixTransformations, long platformId, BlockState state, Direction facing, int color, int light) {
        final boolean isNotPersistent = IBlock.getStatePropertySafe(state, BlockPSDTop.PERSISTENT) == BlockPSDTop.EnumPersistent.NONE;
        final boolean airLeft = isNotPersistent && IBlock.getStatePropertySafe(state, BlockPSDTop.AIR_LEFT);
        final boolean airRight = isNotPersistent && IBlock.getStatePropertySafe(state, BlockPSDTop.AIR_RIGHT);

        final ResourceLocation strip = PlateTextures.colorStrip(platformId);
        if (strip == null) {
            return;
        }

        RenderTrains.scheduleRender(strip, false, RenderTrains.QueuedRenderLayer.EXTERIOR, (matricesNew, vertexConsumer) -> {
            storedMatrixTransformations.transform(matricesNew);
            IDrawing.drawTexture(matricesNew, vertexConsumer, airLeft ? 0.625F : 0, COLOR_STRIP_START, 0, airRight ? 0.375F : 1, COLOR_STRIP_END, 0, facing, color, light);
            if (airLeft) {
                IDrawing.drawTexture(matricesNew, vertexConsumer, END_FRONT_OFFSET, COLOR_STRIP_START, -0.625F - END_FRONT_OFFSET, 0.75F + END_FRONT_OFFSET, COLOR_STRIP_END, 0.125F - END_FRONT_OFFSET, facing, -1, light);
            }
            if (airRight) {
                IDrawing.drawTexture(matricesNew, vertexConsumer, 0.25F - END_FRONT_OFFSET, COLOR_STRIP_START, 0.125F - END_FRONT_OFFSET, 1 - END_FRONT_OFFSET, COLOR_STRIP_END, -0.625F - END_FRONT_OFFSET, facing, -1, light);
            }
            matricesNew.popPose();
        });
    }
}
