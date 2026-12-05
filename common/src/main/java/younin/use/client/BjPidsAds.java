package younin.use.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import mtr.mappings.Text;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import younin.use.Use;
import younin.use.block.BlockPidsBj;

import java.awt.Color;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * Loads advertisement categories from {@code assets/use/pids_bj_ads.json}.
 * Ported from the Tianjin Metro mod (MIT).
 */
public final class BjPidsAds {

    private static final ResourceLocation ADS_RESOURCE = new ResourceLocation(Use.MOD_ID, "pids_bj_ads.json");

    private BjPidsAds() {
    }

    public static void load(ResourceManager manager) {
        BlockPidsBj.CATEGORIES.clear();
        for (final Resource resource : manager.getResourceStack(ADS_RESOURCE)) {
            try (InputStreamReader reader = new InputStreamReader(resource.open(), StandardCharsets.UTF_8)) {
                final JsonObject config = JsonParser.parseReader(reader).getAsJsonObject();
                for (final Map.Entry<String, JsonElement> entry : config.entrySet()) {
                    if (!entry.getValue().isJsonObject()) {
                        continue;
                    }
                    final long id = entry.getKey().hashCode();
                    final JsonObject definition = entry.getValue().getAsJsonObject();
                    final BlockPidsBj.Category category;
                    if (BlockPidsBj.CATEGORIES.containsKey(id)) {
                        category = BlockPidsBj.CATEGORIES.get(id);
                    } else {
                        category = new BlockPidsBj.Category(
                                id,
                                new Color(Integer.parseInt(definition.get("color").getAsString(), 16)),
                                Text.translatable(definition.get("name").getAsString()),
                                Text.translatable(definition.get("description").getAsString())
                        );
                        BlockPidsBj.CATEGORIES.put(id, category);
                    }
                    if (!definition.has("advertisements") || !definition.get("advertisements").isJsonArray()) {
                        continue;
                    }
                    final JsonArray advertisements = definition.get("advertisements").getAsJsonArray();
                    for (final JsonElement element : advertisements) {
                        if (!element.isJsonObject()) {
                            continue;
                        }
                        final JsonObject slide = element.getAsJsonObject();
                        final String url = slide.has("url") && !slide.get("url").isJsonNull()
                                ? slide.get("url").getAsString() : null;
                        category.add(new BlockPidsBj.Advertisement(
                                new ResourceLocation(slide.get("image").getAsString()),
                                Text.translatable(slide.get("text").getAsString()),
                                url
                        ));
                    }
                }
            } catch (Exception e) {
                Use.LOGGER.error("Failed to load advertisement config", e);
            }
        }
        if (BlockPidsBj.CATEGORIES.isEmpty()) {
            Use.LOGGER.warn("No advertisement category loaded");
        }
    }
}
