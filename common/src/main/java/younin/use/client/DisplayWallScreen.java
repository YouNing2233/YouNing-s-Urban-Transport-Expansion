package younin.use.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import younin.use.block.BlockDisplayWall;

/** 显示屏配置界面：文字 + 文字颜色 + 背景颜色。 */
public class DisplayWallScreen extends Screen {

    private static final int[] TEXT_COLORS = {0xFFFFFFFF, 0xFFFFD400, 0xFFFF4040, 0xFF40C4FF, 0xFF7CFC00, 0xFF000000, 0xFFFFB0F0, 0xFFC8C8C8};
    private static final int[] BG_COLORS = {0xFF33363A, 0xFF000000, 0xFF0B4EA2, 0xFF7A1F1F, 0xFF1F4D2E, 0xFF2B2B60, 0xFF5A4A20, 0xFFF2F2F2};

    private final BlockPos pos;
    private EditBox textField;
    private int textColor = BlockDisplayWall.DEFAULT_TEXT_COLOR;
    private int bgColor = BlockDisplayWall.DEFAULT_BG_COLOR;

    public DisplayWallScreen(BlockPos pos) {
        super(Component.translatable("gui.use.display_wall"));
        this.pos = pos;
        if (net.minecraft.client.Minecraft.getInstance().level != null
                && net.minecraft.client.Minecraft.getInstance().level.getBlockEntity(pos) instanceof BlockDisplayWall.Tile tile) {
            textColor = tile.getTextColor();
            bgColor = tile.getBgColor();
        }
    }

    @Override
    protected void init() {
        final String initial = net.minecraft.client.Minecraft.getInstance().level != null
                && net.minecraft.client.Minecraft.getInstance().level.getBlockEntity(pos) instanceof BlockDisplayWall.Tile tile
                ? tile.getText() : BlockDisplayWall.DEFAULT_TEXT;
        textField = new EditBox(font, width / 2 - 120, 40, 240, 20, Component.literal("text"));
        textField.setValue(initial);
        textField.setMaxLength(64);
        addRenderableWidget(textField);

        for (int i = 0; i < TEXT_COLORS.length; i++) {
            final int color = TEXT_COLORS[i];
            addRenderableWidget(Button.builder(Component.literal(" "), b -> textColor = color)
                    .bounds(width / 2 - 120 + i * 31, 78, 28, 18).build());
        }
        for (int i = 0; i < BG_COLORS.length; i++) {
            final int color = BG_COLORS[i];
            addRenderableWidget(Button.builder(Component.literal(" "), b -> bgColor = color)
                    .bounds(width / 2 - 120 + i * 31, 122, 28, 18).build());
        }
        // MTR color picker for background color
        addRenderableWidget(Button.builder(Component.translatable("gui.use.pick_bg_color"), b ->
                minecraft.setScreen(new younin.use.screen.ColorPickerScreen(bgColor, picked -> {
                    if (picked != -1) {
                        bgColor = 0xFF000000 | (picked & 0xFFFFFF);
                    }
                    minecraft.setScreen(new DisplayWallScreen(pos));
                }))).bounds(20, height - 52, 120, 20).build());
        // MTR color picker for text color
        addRenderableWidget(Button.builder(Component.translatable("gui.use.pick_text_color"), b ->
                minecraft.setScreen(new younin.use.screen.ColorPickerScreen(textColor, picked -> {
                    if (picked != -1) {
                        textColor = 0xFF000000 | (picked & 0xFFFFFF);
                    }
                    minecraft.setScreen(new DisplayWallScreen(pos));
                }))).bounds(148, height - 52, 120, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.use.save"), b -> {
            apply();
            onClose();
        }).bounds(width / 2 - 130, height - 40, 120, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.cancel"), b -> onClose())
                .bounds(width / 2 + 10, height - 40, 120, 20).build());
    }

    private void apply() {
        if (minecraft == null || minecraft.level == null) {
            return;
        }
        final String text = textField.getValue();
        // 客户端即时预览
        if (minecraft.level.getBlockEntity(pos) instanceof BlockDisplayWall.Tile tile) {
            tile.setDataClient(text, textColor, bgColor);
        }
        // 发给服务端：单人/局域网/专用服务器统一走这条路（服务端 setData → setChanged + syncData）
        younin.use.packet.UsePackets.sendDisplayConfig(pos, text, textColor, bgColor);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        renderBackground(graphics);
        graphics.drawCenteredString(font, title, width / 2, 20, 0xFFFFFF);
        graphics.drawString(font, Component.translatable("gui.use.text_color"), width / 2 - 120, 66, 0xC8C8C8);
        graphics.drawString(font, Component.translatable("gui.use.bg_color"), width / 2 - 120, 110, 0xC8C8C8);
        for (int i = 0; i < TEXT_COLORS.length; i++) {
            graphics.fill(width / 2 - 118 + i * 31, 96, width / 2 - 94 + i * 31, 106, TEXT_COLORS[i]);
        }
        for (int i = 0; i < BG_COLORS.length; i++) {
            graphics.fill(width / 2 - 118 + i * 31, 140, width / 2 - 94 + i * 31, 150, BG_COLORS[i]);
        }
        super.render(graphics, mouseX, mouseY, delta);
    }
}
