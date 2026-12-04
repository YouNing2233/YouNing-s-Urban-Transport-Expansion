/*
 * 移植自天津地铁 MTR3 适配版（Tianjin Metro MTR3 Adapted Edition）
 * 原作者：ZiYueCommentary 及贡献者；本文件为 MIT 许可下的二次修改。
 * 原文件：client/IDrawingExtension.java
 */
package younin.use.client;

import mtr.data.IGui;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.resources.ResourceLocation;
import younin.use.Use;

public interface IDrawingExtension {

    static float stringWidthWithFont(String text, float scale, float fontSizeRatio, boolean forceMinecraftFont) {
        while (text.contains("||")) {
            text = text.replace("||", "|");
        }
        final String[] stringSplit = text.split("\\|");

        final Font textRenderer = Minecraft.getInstance().font;
        int totalWidth = 0;
        for (final String stringSplitPart : stringSplit) {
            final boolean isCJK = IGui.isCjk(stringSplitPart);

            net.minecraft.network.chat.Component component;
            if (!forceMinecraftFont) {
                component = net.minecraft.network.chat.Component.literal(stringSplitPart).setStyle(net.minecraft.network.chat.Style.EMPTY.withFont(new ResourceLocation(Use.MOD_ID, "use")));
            } else {
                component = net.minecraft.network.chat.Component.literal(stringSplitPart);
            }

            final int width = (int) Math.ceil(textRenderer.width(component) * (isCJK ? fontSizeRatio : 1));
            if (width > totalWidth) {
                totalWidth = width;
            }
        }

        return totalWidth / scale;
    }
}
