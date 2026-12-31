package younin.use.screen;

import mtr.data.IGui;
import mtr.mappings.ScreenMapper;
import mtr.mappings.Text;
import mtr.mappings.UtilitiesClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.core.BlockPos;
import org.lwjgl.glfw.GLFW;
import younin.use.block.BlockEntranceSignBj;
import younin.use.packet.UsePackets;

/**
 * 出入口站牌（北京）出口编号编辑界面：刷子右键打开。
 *
 * <p>只允许输入大写字母 A-Z 与数字 0-9，最多 3 位；其它字符（中文、符号等）在输入时
 * 直接被过滤，输不进去。小写字母会自动转大写。确定后保存到方块实体并同步。</p>
 */
public class EntranceExitScreen extends ScreenMapper implements IGui {

    private final BlockPos pos;
    private final String initialExit;
    private EditBox input;
    private int inputY;

    public EntranceExitScreen(BlockPos pos, String initialExit) {
        super(Text.translatable("gui.use.entrance_sign.exit_title"));
        this.pos = pos;
        this.initialExit = BlockEntranceSignBj.Tile.sanitize(initialExit);
    }

    @Override
    protected void init() {
        super.init();
        final int panelX = (width - PANEL_WIDTH) / 2;
        final int buttonY = height / 2 + SQUARE_SIZE;
        inputY = height / 2 - SQUARE_SIZE;

        input = new EditBox(font, panelX, inputY, PANEL_WIDTH, SQUARE_SIZE, Text.translatable("gui.use.entrance_sign.exit_title"));
        input.setMaxLength(3);
        input.setValue(initialExit);
        input.setResponder(this::onInputChanged);
        addRenderableWidget(input);
        input.setFocused(true);

        final int half = (PANEL_WIDTH - SQUARE_SIZE / 2) / 2;
        addRenderableWidget(Button.builder(Text.translatable("gui.use.entrance_sign.done"), button -> submit())
                .bounds(panelX, buttonY, half, SQUARE_SIZE).build());
        addRenderableWidget(Button.builder(Text.translatable("gui.use.entrance_sign.cancel"),
                        button -> UtilitiesClient.setScreen(Minecraft.getInstance(), null))
                .bounds(panelX + PANEL_WIDTH - half, buttonY, half, SQUARE_SIZE).build());
    }

    /** 输入过滤：大写字母/数字保留，其余丢弃，小写自动转大写。 */
    private void onInputChanged(String text) {
        final String cleaned = clean(text);
        if (!cleaned.equals(text)) {
            input.setValue(cleaned);
            input.setCursorPosition(cleaned.length());
            input.setHighlightPos(cleaned.length());
        }
    }

    private static String clean(String raw) {
        if (raw == null) {
            return "";
        }
        final StringBuilder sb = new StringBuilder();
        for (int i = 0; i < raw.length(); i++) {
            final char c = Character.toUpperCase(raw.charAt(i));
            if ((c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9')) {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    private void submit() {
        final String value = BlockEntranceSignBj.Tile.sanitize(input.getValue());
        UsePackets.sendEntranceExit(pos, value);
        UtilitiesClient.setScreen(Minecraft.getInstance(), null);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
            submit();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float delta) {
        renderBackground(guiGraphics);
        super.render(guiGraphics, mouseX, mouseY, delta);
        guiGraphics.drawCenteredString(font, Text.translatable("gui.use.entrance_sign.exit_title"),
                width / 2, inputY - SQUARE_SIZE * 2, ARGB_WHITE);
        guiGraphics.drawCenteredString(font, Text.translatable("gui.use.entrance_sign.exit_hint"),
                width / 2, inputY + SQUARE_SIZE + SQUARE_SIZE / 2, 0xFFAAAAAA);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
