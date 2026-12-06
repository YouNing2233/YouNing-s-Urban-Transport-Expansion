package younin.use.screen;

import mtr.data.IGui;
import mtr.mappings.ScreenMapper;
import mtr.mappings.Text;
import mtr.screen.WidgetBetterCheckbox;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import younin.use.block.BlockPidsBj;

import java.util.*;


public class CategorySelectorScreen extends ScreenMapper implements IGui {

    private final BlockPidsBj.TileEntityBlockPidsBj entity;
    private final ScreenMapper previousScreen;
    private final List<WidgetBetterCheckbox> categoryCheckboxes = new ArrayList<>();
    private final List<BlockPidsBj.Category> allCategories = new ArrayList<>();

    public CategorySelectorScreen(BlockPidsBj.TileEntityBlockPidsBj entity, ScreenMapper previousScreen) {
        super(Text.literal(""));
        this.entity = entity;
        this.previousScreen = previousScreen;
        this.allCategories.addAll(BlockPidsBj.CATEGORIES.values());
    }

    @Override
    protected void init() {
        super.init();

        final Set<Long> selectedCategories = new HashSet<>();
        for (int i = 0; i < entity.getCategories().size(); i++) {
            selectedCategories.add(entity.getCategories().getLong(i));
        }

        int y = SQUARE_SIZE;
        for (final BlockPidsBj.Category category : allCategories) {
            final WidgetBetterCheckbox checkbox = new WidgetBetterCheckbox(0, 0, width - SQUARE_SIZE * 2, SQUARE_SIZE, category.name, button -> {});
            checkbox.setChecked(selectedCategories.contains(category.id));
            checkbox.setPosition(SQUARE_SIZE, y);
            categoryCheckboxes.add(checkbox);
            addDrawableChild(checkbox);
            y += SQUARE_SIZE + 4;
        }

        final Button buttonDone = Button.builder(Component.translatable("gui.done"), button -> onDone()).size(PANEL_WIDTH, SQUARE_SIZE).build();
        buttonDone.setPosition((width - PANEL_WIDTH) / 2, height - SQUARE_SIZE * 2);
        addDrawableChild(buttonDone);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float delta) {
        renderBackground(guiGraphics);
        guiGraphics.drawCenteredString(font, Component.translatable("gui.tjmetro.select_advertisements").getString(), width / 2, SQUARE_SIZE / 2, ARGB_WHITE);
        super.render(guiGraphics, mouseX, mouseY, delta);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void onDone() {
        final BlockPidsBj.LongAdderList newCategories = new BlockPidsBj.LongAdderList();
        for (int i = 0; i < categoryCheckboxes.size(); i++) {
            if (categoryCheckboxes.get(i).selected()) {
                newCategories.add(allCategories.get(i).id);
            }
        }
        // 直接写回本机方块实体：立刻生效，并由配置界面的「完成」随 MTR 的
        // PIDS 配置包送到服务端（写 NBT + 同步回来）。原来这里发的自定义包
        // 没有任何服务端接收器，等于把选择丢进了黑洞。
        int newCategoryIndex = 0;
        int newAdvertisementIndex = 0;
        if (entity.getCategories().size() > entity.getCategoryIndex()) {
            final long previousId = entity.getCategories().getLong(entity.getCategoryIndex());
            for (int i = 0; i < newCategories.size(); i++) {
                if (newCategories.getLong(i) == previousId) {
                    newCategoryIndex = i;
                    newAdvertisementIndex = entity.getAdvertisementIndex();
                    break;
                }
            }
        }
        entity.applyAdSelection(newCategories, newCategoryIndex, newAdvertisementIndex);
        minecraft.setScreen(previousScreen);
    }

}