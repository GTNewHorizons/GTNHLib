package com.gtnewhorizon.gtnhlib.mixins;

import com.gtnewhorizon.gtnhlib.GTNHLibConfig;
import com.gtnewhorizon.gtnhlib.chat.autocomplete.AutocompleteConfig;
import com.gtnewhorizon.gtnhmixins.builders.IMixins;
import com.gtnewhorizon.gtnhmixins.builders.MixinBuilder;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum Mixins implements IMixins {

    THREAD_SAFE_TESSELLATOR(Side.CLIENT, "MixinTessellator"),
    WAVEFRONT_VBO(Side.CLIENT, "MixinWavefrontObject"),
    AUTO_CONFIG_GUI(Side.CLIENT, "fml.MixinGuiModList"),
    EVENT_BUS_ACCESSOR(Side.COMMON, "fml.EventBusAccessor", "fml.EnumHolderAccessor"),
    TOOLTIP_RENDER(Side.CLIENT, "MixinGuiScreen"),
    EQUIPMENT_CHANGE_EVENT(Side.COMMON, "MixinEntityLivingBase"),
    BACKPORT_SERVER_TICKING(Side.COMMON, "MixinMinecraftServer"),
    GAME_RULES_API(Side.COMMON, "MixinGameRules"),
    BRIGADIER(Side.COMMON, "MixinCommandHandler", "MixinCommandHelp"),
    CLIMBABLE_BLOCK(Side.COMMON, "MixinForgeHooks_ClimbableBlock"),
    FONT_RENDERER(new MixinBuilder("Font rendering replacements").addClientMixins("MixinFontRenderer")
            .setPhase(Phase.EARLY).setApplyIf(() -> GTNHLibConfig.enableFontRendererMixin)),
    BLOCK_PROPERTIES_ACCESSORS(Side.COMMON, "MixinTileEntitySkull"),
    MODEL_TEXTURE_LOADING(new MixinBuilder("Automatically load models, textures, and metadata.").addClientMixins(
            "models.FRMAccessor",
            "models.MixinFileResourcePack",
            "models.MixinFolderResourcePack",
            "models.MixinRenderBlocks",
            "models.MixinTextureAtlasSprite",
            "models.MixinTextureMap",
            "models.SRRMAccessor").setPhase(Phase.EARLY).setApplyIf(() -> true)),
    MODEL_PARTICLE_FIXES(new MixinBuilder("Override particle icons for models.").addClientMixins(
            "models.particles.MixinEffectRenderer",
            "models.particles.MixinEntity",
            "models.particles.MixinRenderGlobal",
            "models.particles.RenderGlobalAccessor",
            "models.particles.WorldAccessor").setPhase(Phase.EARLY).setApplyIf(() -> true)),
    MODEL_ITEM_RENDERER(new MixinBuilder("Restore origin pivot before modifier").addClientMixins("models.MixinModelFHC")
            .setPhase(Phase.EARLY)),
    MODEL_BLOCK_CRACKS(new MixinBuilder("Fix crack texture appearance for modeled blocks")
            .addClientMixins("models.MixinRenderGlobal").setPhase(Phase.EARLY)),
    DYNAMIC_BLOCK_SOUNDS(new MixinBuilder("Dynamic block sounds")
            .addCommonMixins(
                    "block_sounds.MixinEntity",
                    "block_sounds.MixinEntityLivingBase",
                    "block_sounds.MixinEntityHorse",
                    "block_sounds.MixinItemBlock",
                    "block_sounds.MixinItemSlab")
            .addClientMixins("block_sounds.MixinPlayerControllerMP", "block_sounds.MixinRenderGlobal")
            .setPhase(Phase.EARLY).setApplyIf(() -> GTNHLibConfig.blockSoundMixins)),
    ENTITY_RENDERER_ACCESSOR(new MixinBuilder("Accesses the lightmap property of EntityRenderer").setPhase(Phase.EARLY)
            .addClientMixins("EntityRendererAccessor")),
    ITEM_TRANSLUCENCY(new MixinBuilder("ItemRenderer & RenderItem ITranslucentItem support")
            .addClientMixins("MixinItemRenderer_Translucency", "MixinRenderItem_Translucency").setPhase(Phase.EARLY)
            .setApplyIf(() -> GTNHLibConfig.enableTranslucentItemRenders)),
    CUSTOM_CHAT_COMPONENT_REGISTRATION(new MixinBuilder("Custom chat component registration")
            .addCommonMixins("MixinIChatComponentSerializer").setPhase(Phase.EARLY)),
    ITEM_CHAT_TOOLTIP(Side.CLIENT, "MixinGuiChat_ItemTooltip"),
    ITEM_CHAT_COMPONENT(new MixinBuilder("Localize item names in chat components on the client")
            .addCommonMixins("MixinItemStack_GetChatComponent").setPhase(Phase.EARLY)
            .setApplyIf(() -> GTNHLibConfig.enableLocalizedItemChatComponents)),
    MULTI_RELEASE_JAR_FILTER(new MixinBuilder("Skip multi-release JAR entries in mod discovery")
            .addCommonMixins("fml.MixinJarDiscoverer").setPhase(Phase.EARLY).addExcludedMod(TargetMods.LWJGL3IFY)),
    PICK_BLOCK_TRAP(Side.CLIENT, "MixinMinecraft_PickBlockTrap"),
    OUTLINE_SHAPE_RAY_TRACE(Side.COMMON, "MixinBlock_OutlineShapeRayTrace"),

    ENHANCED_INFUSION_RECIPE(new MixinBuilder(
            "Allow Thaumcraft Infusion Recipes to transform items instead of consuming them in an EnhancedInfusionRecipe")
                    .setPhase(Phase.LATE).addCommonMixins("MixinEnhancedInfusionRecipe")
                    .addRequiredMod(TargetMods.THAUMCRAFT)),
    CONFIG_ORDER(Side.CLIENT, "fml.MixinGuiConfig"),
    WORLD_DELETION_EVENT(Side.CLIENT, "MixinGuiSelectWorld"),
    WORLD_LOAD_WARNING(new MixinBuilder("Accessors for the world conversion warning screen system")
            .addCommonMixins("AccessorGuiNotification", "AccessorStartupQuery").setPhase(Phase.EARLY)),
    MODDED_FLOWERS_IN_FLOWER_POT(new MixinBuilder().addCommonMixins("MixinBlockFlowerPot", "MixinTileEntityFlowerPot")
            .addClientMixins("MixinRenderBlocks_FlowerPot").setApplyIf(() -> GTNHLibConfig.enableMoreFlowerPottage)
            .setPhase(Phase.EARLY)),
    BIOMES_O_PLENTY_FLOWER_POT(new MixinBuilder("Implement IFlowerPottable on BoP blocks")
            .setApplyIf(() -> GTNHLibConfig.enableMoreFlowerPottage).setPhase(Phase.LATE)
            .addCommonMixins(
                    "flowerpotcompat.MixinBOPColorizedSapling",
                    "flowerpotcompat.MixinBOPSapling",
                    "flowerpotcompat.MixinBOPFlower",
                    "flowerpotcompat.MixinBOPFlower2",
                    "flowerpotcompat.MixinBOPPlant",
                    "flowerpotcompat.MixinBOPMushroom")
            .addClientMixins(
                    "flowerpotcompat.MixinBOPFlower_Render",
                    "flowerpotcompat.MixinBOPFlower2_Render",
                    "flowerpotcompat.MixinBOPPlant_Render",
                    "flowerpotcompat.MixinBOPMushroom_Render")
            .addRequiredMod(TargetMods.BIOMES_O_PLENTY)),
    CHAT_AUTOCOMPLETE_SUGGESTIONS(new MixinBuilder("Draw chat autocomplete suggestions on top of an open chat window")
            .setPhase(Phase.EARLY).addClientMixins("MixinGuiChat_AutocompleteSuggestions")
            .setApplyIf(() -> AutocompleteConfig.enabled)),
    COMMANDEFFECT_POTIONNAMES(new MixinBuilder("Allow potion names to be used in the /effect command")
            .setPhase(Phase.EARLY).addCommonMixins("MixinCommandEffect_PotionNames").setApplyIf(
                    () -> AutocompleteConfig.enabled && GTNHLibConfig.injectModernIdExt
                            && AutocompleteConfig.effectNames)),
    COMMANDENCHANT_ENCHANTNAMES(new MixinBuilder("Allow enchantment names to be used in the /enchant command")
            .setPhase(Phase.EARLY).addCommonMixins("MixinCommandEnchant_EnchantNames").setApplyIf(
                    () -> AutocompleteConfig.enabled && GTNHLibConfig.injectModernIdExt
                            && AutocompleteConfig.enchantNames)),
    MODERN_ID_EXT(new MixinBuilder("Add ModernIdExt interfaces to various minecraft classes").setPhase(Phase.EARLY)
            .addCommonMixins("MixinPotion_ModernId", "MixinEnchantment_ModernId")
            .setApplyIf(() -> GTNHLibConfig.injectModernIdExt)),
    //
    ;

    private final MixinBuilder builder;

    Mixins(Side side, String... mixins) {
        builder = new MixinBuilder().addSidedMixins(side, mixins).setPhase(Phase.EARLY);
    }
}
