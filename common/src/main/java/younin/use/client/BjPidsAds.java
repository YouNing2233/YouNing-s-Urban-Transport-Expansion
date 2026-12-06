package younin.use.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import mtr.mappings.Text;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import younin.use.Use;
import younin.use.block.BlockPidsBj;

import java.awt.Color;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Loads advertisement categories from {@code assets/use/pids_bj_ads.json}.
 * Ported from the Tianjin Metro mod (MIT).
 *
 * <p>广告图是独立 PNG（{@code use:textures/xxx.png}），不在图集里，直接用
 * {@code MoreRenderLayers.getLight(id)} 会绑到 missing texture（黑紫）。这里按需把它读成
 * {@link DynamicTexture} 注册进 TextureManager，渲染只用注册后的 ID。</p>
 */
public final class BjPidsAds {

    private static final ResourceLocation ADS_RESOURCE = new ResourceLocation(Use.MOD_ID, "pids_bj_ads.json");

    /** 源贴图 → 已注册的动态贴图 ID。 */
    private static final Map<ResourceLocation, ResourceLocation> REGISTERED = new HashMap<>();
    /** 读不到的源贴图，避免每帧重试。 */
    private static final Set<ResourceLocation> MISSING = new HashSet<>();

    /** 上一次加载所用的 ResourceManager；Minecraft 每次重载资源都会换实例。 */
    private static ResourceManager loadedFrom;

    private BjPidsAds() {
    }

    /**
     * 资源包代际检测：换包 / F3+T 重载后重新读配置与广告图。
     * 每帧调用是廉价的引用比较。
     */
    public static void ensureLoaded(ResourceManager manager) {
        if (manager == null || manager == loadedFrom) {
            return;
        }
        loadedFrom = manager;
        REGISTERED.clear();
        MISSING.clear();
        BjPidsTextures.invalidate();
        load(manager);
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
                        if (!slide.has("image") || slide.get("image").isJsonNull()) {
                            continue;
                        }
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

    /**
     * 广告图对应的已注册贴图 ID；资源包里没有这张图时返回 {@code null}（渲染端直接跳过）。
     */
    public static ResourceLocation textureFor(BlockPidsBj.Advertisement advertisement) {
        if (advertisement == null || advertisement.image() == null) {
            return null;
        }
        final ResourceLocation source = advertisement.image();
        final ResourceLocation registered = REGISTERED.get(source);
        if (registered != null) {
            return registered;
        }
        if (MISSING.contains(source)) {
            return null;
        }
        final ResourceLocation loaded = registerTexture(source);
        if (loaded == null) {
            MISSING.add(source);
            Use.LOGGER.debug("PIDS advertisement texture missing, skipped: {}", source);
        } else {
            REGISTERED.put(source, loaded);
        }
        return loaded;
    }

    private static ResourceLocation registerTexture(ResourceLocation source) {
        final ResourceManager manager = loadedFrom != null ? loadedFrom
                : Minecraft.getInstance().getResourceManager();
        final ResourceLocation path = new ResourceLocation(source.getNamespace(), "textures/" + source.getPath());
        try {
            final Resource resource = manager.getResource(path).orElse(null);
            if (resource == null) {
                return null;
            }
            final NativeImage image;
            try (InputStream stream = resource.open()) {
                image = NativeImage.read(stream);
            }
            if (image == null || image.getWidth() <= 0 || image.getHeight() <= 0) {
                return null;
            }
            final ResourceLocation id = new ResourceLocation(Use.MOD_ID,
                    "dynamic/bj_ad_" + Integer.toHexString(source.toString().hashCode()));
            final TextureManager textureManager = Minecraft.getInstance().getTextureManager();
            textureManager.release(id);
            final DynamicTexture texture = new DynamicTexture(image);
            texture.setFilter(false, false);
            textureManager.register(id, texture);
            return id;
        } catch (Exception e) {
            Use.LOGGER.debug("PIDS advertisement texture unreadable: {}", path, e);
            return null;
        }
    }
}
