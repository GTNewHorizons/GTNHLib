package com.gtnewhorizon.gtnhlib.client.model.loading;

import static com.gtnewhorizon.gtnhlib.GTNHLibConfig.modelCacheSize;
import static com.gtnewhorizon.gtnhlib.client.model.unbaked.MissingModel.MISSING_MODEL;
import static com.gtnewhorizon.gtnhlib.core.GTNHLibCore.MODEL_LOGGER;

import net.minecraft.block.Block;
import net.minecraft.client.resources.FallbackResourceManager;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.IResourceManagerReloadListener;
import net.minecraft.client.resources.IResourcePack;
import net.minecraft.item.Item;
import net.minecraftforge.client.MinecraftForgeClient;
import net.minecraftforge.client.event.TextureStitchEvent;

import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.gtnewhorizon.gtnhlib.GTNHLibConfig;
import com.gtnewhorizon.gtnhlib.api.BlockModelInfo;
import com.gtnewhorizon.gtnhlib.api.IBlockModelProvider;
import com.gtnewhorizon.gtnhlib.api.blockstate.ContextualState;
import com.gtnewhorizon.gtnhlib.client.model.BakedModelQuadContext;
import com.gtnewhorizon.gtnhlib.client.model.JSONVariant;
import com.gtnewhorizon.gtnhlib.client.model.ModelISBRH;
import com.gtnewhorizon.gtnhlib.client.model.baked.BakedModel;
import com.gtnewhorizon.gtnhlib.client.model.state.MissingState;
import com.gtnewhorizon.gtnhlib.client.model.state.StateDeserializer;
import com.gtnewhorizon.gtnhlib.client.model.state.StateModelMap;
import com.gtnewhorizon.gtnhlib.client.model.unbaked.JSONModel;
import com.gtnewhorizon.gtnhlib.client.model.unbaked.UnbakedModel;
import com.gtnewhorizon.gtnhlib.concurrent.ThreadsafeCache;

import cpw.mods.fml.common.FMLContainerHolder;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.registry.GameData;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;

/// Handles model loading and caching. All caches are size-based - this means that if a model has enough parents, it may
/// exhaust the caches and unload itself before being fully baked. There *probably* won't be any consequences for this
/// beyond excessively complex models being loaded multiple times... add a counter if I'm wrong.
@ApiStatus.Internal
public class ModelRegistry {

    /// Obtain a model, diverting to a custom pipeline if it exists. See {@link IBlockModelProvider} if you wish to
    /// implement said custom pipeline.
    public static BakedModel getBakedModel(BakedModelQuadContext context) {
        final ContextualState state = context.getContextualState();
        if (state.getState().getBlock() instanceof IBlockModelProvider selector) return selector.getModel(context);
        return getBakedModel(state);
    }

    /// Getter for {@link BakedModel}s, obtained purely from the default path. We don't want to publicly expose the
    /// cache, modders can't be trusted with it :P
    public static BakedModel getBakedModel(ContextualState state) {
        return BLOCKSTATE_MODEL_CACHE.get(state);
    }

    /// Getter for {@link JSONModel}s - again, normal pipeline, but this grabs them pre-bake. See
    /// {@link ModelRegistry#getBakedModel(ContextualState)}
    public static JSONModel getJSONModel(ResourceLoc.ModelLoc loc) {
        return JSON_MODEL_CACHE.get(loc);
    }

    public static BakedModel getBakedModel(ResourceLoc.ModelLoc loc) {
        return LOOSE_MODEL_CACHE.get(loc);
    }

    public static void registerItemModel(Item item, ResourceLoc.ModelLoc loc) {
        ITEM_MODELS.put(item, loc);
        MinecraftForgeClient.registerItemRenderer(item, ModelISBRH.INSTANCE.get());
    }

    public static @Nullable BakedModel getItemModel(Item item) {
        final var loc = ITEM_MODELS.get(item);
        return loc == null ? null : getBakedModel(loc);
    }

    /// Registers the given mod ID for automatic texture loading. The resource pack attached to this mod will be scanned
    /// for model files, and textures from those files will be automatically loaded.
    ///
    /// @deprecated Use [BlockModels#registerModid].
    @Deprecated
    public static void registerModid(String modid) {
        ReloadListener.PERMITTED_MODIDS.add(modid);
    }

    private static final Gson GSON = new GsonBuilder().registerTypeAdapter(StateModelMap.class, new StateDeserializer())
            .registerTypeAdapter(JSONModel.class, new ModelDeserializer()).create();

    /// The first cache. Ideally, every request hits this and gets a baked model.
    private static final ThreadsafeCache<ContextualState, BakedModel> BLOCKSTATE_MODEL_CACHE = new ThreadsafeCache<>(
            modelCacheSize,
            s -> bakeModel((ContextualState) s),
            false);

    /// If the first cache misses, we hit this to get the state map, so we can figure out which model to bake.
    private static final ThreadsafeCache<ResourceLoc.StateLoc, StateModelMap> STATE_MODEL_MAP_CACHE = new ThreadsafeCache<>(
            modelCacheSize,
            s -> ((ResourceLoc.StateLoc) s).load(() -> MissingState.MISSING_STATE_MAP, GSON),
            false);

    /// {@link JSONModel}s may be shared across several {@link BakedModel}s, so we cache them too. The cache ensures all
    /// loaded models are resolved and ready to bake.
    ///
    /// Note: the retriever was broken out into a function, because you can't read a field from within its own
    /// definition.
    private static final ThreadsafeCache<ResourceLoc.ModelLoc, JSONModel> JSON_MODEL_CACHE = new ThreadsafeCache<>(
            modelCacheSize,
            s -> loadAndResolveJSONModel((ResourceLoc.ModelLoc) s),
            false);

    private static final Reference2ObjectOpenHashMap<Item, ResourceLoc.ModelLoc> ITEM_MODELS = new Reference2ObjectOpenHashMap<>();

    private static final ThreadsafeCache<ResourceLoc.ModelLoc, BakedModel> LOOSE_MODEL_CACHE = new ThreadsafeCache<>(
            modelCacheSize,
            s -> getJSONModel((ResourceLoc.ModelLoc) s).bake(new JSONVariant((ResourceLoc.ModelLoc) s, 0, 0, false)),
            false);

    private static BakedModel bakeModel(ContextualState state) {
        if (GTNHLibConfig.enableModelDebugLogs) {
            MODEL_LOGGER.info("Fetching new model for state: {}", state);
        }

        final Block block = state.getState().getBlock();
        final StateModelMap smm = getStateModelMap(block);

        // Caching this would be a little pointless, since an UnbakedModel here would map directly to the BakedModel
        // missing from the cache... that's why we're loading one from scratch. The JSONModel *used* by the UnbakedModel
        // will be cached, however.
        UnbakedModel unbakedModel = smm.selectModel(state);

        if (GTNHLibConfig.enableModelDebugLogs) {
            MODEL_LOGGER.info("Selected unbaked model for block {}: {}", block, unbakedModel);
        }

        return unbakedModel.bake();
    }

    private static StateModelMap getStateModelMap(Block block) {
        final var name = BlockName.fromBlock(block);
        final var stateLocation = new ResourceLoc.StateLoc(name.domain, name.name);
        if (GTNHLibConfig.enableModelDebugLogs) {
            MODEL_LOGGER.info("getStateModelMap: fetching state map for {}:{}", name.domain, name.name);
        }
        return STATE_MODEL_MAP_CACHE.get(stateLocation);
    }

    private static JSONModel loadAndResolveJSONModel(ResourceLoc.ModelLoc loc) {
        if (GTNHLibConfig.enableModelDebugLogs) {
            MODEL_LOGGER.info("loadAndResolveJSONModel: {}", loc);
        }

        JSONModel jsonModel = loc.load(() -> MISSING_MODEL, GSON).resolveParents(JSON_MODEL_CACHE::get);

        if (GTNHLibConfig.enableModelDebugLogs) {
            MODEL_LOGGER.info("loadAndResolveJSONModel.jsonModel: {}", jsonModel);
        }

        return jsonModel;
    }

    private static final class BlockName {

        private final String domain;
        private final String name;

        private BlockName(String domain, String name) {
            this.domain = domain;
            this.name = name;
        }

        private static BlockName fromBlock(Block block) {
            final String blockName = Block.blockRegistry.getNameForObject(block);

            final int sepIdx = blockName.indexOf(":");
            final var domain = blockName.substring(0, sepIdx);
            final var name = blockName.substring(sepIdx + 1);

            return new BlockName(domain, name);
        }
    }

    public static class ReloadListener implements IResourceManagerReloadListener {

        private static final ObjectOpenHashSet<String> PERMITTED_MODIDS = new ObjectOpenHashSet<>();

        @Override
        public void onResourceManagerReload(IResourceManager irm) {
            if (GTNHLibConfig.enableModelDebugLogs) {
                MODEL_LOGGER.info("Detected resource reload: reloading models");
            }

            // Flush all caches, we may have new models
            BLOCKSTATE_MODEL_CACHE.clear();
            STATE_MODEL_MAP_CACHE.clear();
            JSON_MODEL_CACHE.clear();
            LOOSE_MODEL_CACHE.clear();

            if (!(irm instanceof GlobalResourceManager manager)) {
                return;
            }

            loadModelInfo(manager);
        }

        private boolean infoASMFailed = false;

        private void loadModelInfo(GlobalResourceManager manager) {
            // Scan resource packs for model files
            final var domains = manager.nhlib$getDomainResourceManagers();
            final var resourcePacks = new ObjectOpenHashSet<IResourcePack>();
            for (var entry : domains.entrySet()) {
                var files = entry.getValue();
                if (files instanceof FallbackResourceManager) {
                    resourcePacks.addAll(((BackingResourceManager) files).nhlib$getResourcePacks());
                }
            }

            // Gather the list of modeled blocks and their textures
            final var modeledBlocks = new ObjectOpenHashSet<String>();
            final var texturesToLoad = new ObjectOpenHashSet<String>();
            for (var pack : resourcePacks) {
                if (!(pack instanceof ModelResourcePack mrp)) continue;

                // Skip unregistered mods
                if (mrp instanceof FMLContainerHolder fmlch
                        && !PERMITTED_MODIDS.contains(fmlch.getFMLContainer().getModId())) {
                    if (GTNHLibConfig.enableModelDebugLogs) {
                        MODEL_LOGGER.info(
                                "loadModelInfo: skipping unregistered pack '{}'",
                                fmlch.getFMLContainer().getModId());
                    }
                    continue;
                }

                final var info = mrp.nhlib$gatherModelInfo(reader -> GSON.fromJson(reader, JSONModel.class));
                if (GTNHLibConfig.enableModelDebugLogs) {
                    MODEL_LOGGER.info(
                            "loadModelInfo: pack '{}' contributed {} modeled blocks, {} textures",
                            pack.getClass().getSimpleName(),
                            info.modeledBlocks().size(),
                            info.textureNames().size());
                }
                modeledBlocks.addAll(info.modeledBlocks());
                texturesToLoad.addAll(info.textureNames());
            }

            // Sadly, this field is untyped and we can't do anything about it... not easily, anyway.
            // noinspection unchecked
            GameData.getBlockRegistry().registryObjects.forEach((s, b) -> {
                if (!(s instanceof String name)) return;
                if (!(b instanceof Block block)) return;
                if (!(b instanceof BlockModelInfo modelInfo)) {
                    if (!infoASMFailed) {
                        MODEL_LOGGER.error("Block registry contained a non-block or the info ASM failed!");
                        MODEL_LOGGER.error("Either you won't notice anything, or all JSON models will stop loading...");
                        infoASMFailed = true;
                    }
                    return;
                }

                modelInfo.nhlib$setModeled(modeledBlocks.contains(name));
                // We can't shortcut this, since some blocks may manually implement the interface.
                if (modelInfo.nhlib$isModeled()) {
                    final var item = Item.getItemFromBlock(block);
                    if (item == null) {
                        MODEL_LOGGER.error(
                                "Block {} has a null item! Unable to register item model.",
                                block.getLocalizedName());
                        return;
                    }
                    MinecraftForgeClient.registerItemRenderer(Item.getItemFromBlock(block), ModelISBRH.INSTANCE.get());
                }
            });

            EventHandler.texturesToLoad = texturesToLoad;
        }
    }

    public static class EventHandler {

        private static @NotNull ObjectOpenHashSet<String> texturesToLoad = ObjectOpenHashSet.of();

        @SubscribeEvent
        @SideOnly(Side.CLIENT)
        public void onTextureStitch(TextureStitchEvent.Pre event) {
            for (var texture : texturesToLoad) {
                TexHelper.registerTexture(event.map, texture);
            }
            texturesToLoad = ObjectOpenHashSet.of(); // don't need it anymore
        }
    }
}
