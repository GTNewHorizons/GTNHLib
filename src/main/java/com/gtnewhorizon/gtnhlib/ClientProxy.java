package com.gtnewhorizon.gtnhlib;

import static com.gtnewhorizon.gtnhlib.GTNHLib.MODID;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.SimpleReloadableResourceManager;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraftforge.client.ClientCommandHandler;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.common.MinecraftForge;

import com.gtnewhorizon.gtnhlib.client.ResourcePackUpdater.ResourcePackUpdateEventHandler;
import com.gtnewhorizon.gtnhlib.client.model.ModelISBRH;
import com.gtnewhorizon.gtnhlib.client.model.loading.ModelRegistry;
import com.gtnewhorizon.gtnhlib.client.renderer.postprocessing.shaders.UniversiumShader;
import com.gtnewhorizon.gtnhlib.client.tooltip.LoreHandler;
import com.gtnewhorizon.gtnhlib.color.ColorResource;
import com.gtnewhorizon.gtnhlib.color.TextThemingGuidelineContainer;
import com.gtnewhorizon.gtnhlib.color.TextThemingGuidelines;
import com.gtnewhorizon.gtnhlib.commands.CommandResourcePack;
import com.gtnewhorizon.gtnhlib.commands.ItemInHandCommand;
import com.gtnewhorizon.gtnhlib.compat.DashboardHud;
import com.gtnewhorizon.gtnhlib.compat.FalseTweaks;
import com.gtnewhorizon.gtnhlib.compat.Mods;
import com.gtnewhorizon.gtnhlib.compat.NotEnoughItemsVersionChecker;
import com.gtnewhorizon.gtnhlib.config.ConfigurationManager;
import com.gtnewhorizon.gtnhlib.eventbus.EventBusSubscriber;
import com.gtnewhorizon.gtnhlib.eventhandlers.ClientConfigEventHandler;
import com.gtnewhorizon.gtnhlib.itemrendering.TexturedItemRenderer;
import com.gtnewhorizon.gtnhlib.templatedtext.TemplatedTextLoader;
import com.gtnewhorizon.gtnhlib.test.block.BlockTestOutlineShape;
import com.gtnewhorizon.gtnhlib.test.item.TestItem;
import com.gtnewhorizon.gtnhlib.util.AboveHotbarHUD;
import com.gtnewhorizon.gtnhlib.util.ResourceUtil;
import com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil;

import cpw.mods.fml.client.registry.RenderingRegistry;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.event.FMLConstructionEvent;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import lombok.Getter;

@SuppressWarnings("unused")
@EventBusSubscriber(side = Side.CLIENT)
public class ClientProxy extends CommonProxy {

    private static boolean modelsBaked = false;
    public static boolean doThreadSafetyChecks = true;
    @Getter
    public static int currentServerViewDistance = 12;
    public static final Minecraft mc = Minecraft.getMinecraft();

    @Override
    public void construct(FMLConstructionEvent event) {
        super.construct(event);

        // ConfigChangedEvent is client-only; register handler only on client.
        FMLCommonHandler.instance().bus().register(new ClientConfigEventHandler());

        // initialize instances of resource-based providers
        TextThemingGuidelines.TOOLTIPS.onClientConstruct();
    }

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        super.preInit(event);

        RenderingRegistry.registerBlockHandler(ModelISBRH.INSTANCE.get());

        // External model loader handlers. For the low low price of calling this method (and having your jar scanned),
        // you too can automatically load textures for your models!
        ModelRegistry.registerModid(MODID);

        if (GTNHLibConfig.enableTestItems) {
            TexturedItemRenderer.register(TestItem.INSTANCE);
        }

        if (GTNHLibConfig.enableTestBlocks) {
            BlockTestOutlineShape.registerRenderer();
        }
    }

    @Override
    public void init(FMLInitializationEvent event) {
        super.init(event);
        ClientCommandHandler.instance.registerCommand(new ItemInHandCommand());
        ClientCommandHandler.instance.registerCommand(new CommandResourcePack());
        FMLCommonHandler.instance().bus().register(new ResourcePackUpdateEventHandler());
        UniversiumShader.init();
        ConfigurationManager.applyConfigEntries();
        if (Mods.DASHBOARD) {
            DashboardHud.register();
        }
    }

    @Override
    public void postInit(FMLPostInitializationEvent event) {
        super.postInit(event);

        if (Mods.FALSETWEAKS) {
            doThreadSafetyChecks = FalseTweaks.doTessSafetyChecks();
            if (!doThreadSafetyChecks) {
                GTNHLib.info("FalseTweaks threaded rendering is enabled - disabling GTNHLib's thread safety checks");
            }
        }
        if (Mods.NEI) {
            FMLCommonHandler.instance().bus().register(new NotEnoughItemsVersionChecker());
        }

        LoreHandler.postInit();

        // Internal model loader handlers
        final var resourceManager = ((SimpleReloadableResourceManager) Minecraft.getMinecraft().getResourceManager());
        resourceManager.registerReloadListener(new ModelRegistry.ReloadListener());
        resourceManager.registerReloadListener(new ColorResource.CacheReloadListener());
        resourceManager.registerReloadListener(TextThemingGuidelineContainer.getReloadListener());
        resourceManager.registerReloadListener(NumberFormatUtil.getReloadListener());
        resourceManager.registerReloadListener(TemplatedTextLoader.getReloadListener());
        MinecraftForge.EVENT_BUS.register(new ModelRegistry.EventHandler());
    }

    @SubscribeEvent
    public static void onFinishTextureStitch(TextureStitchEvent.Post event) {
        ResourceUtil.clearCache();
    }

    @Override
    public void addDebugToChat(String message) {
        addDebugToChat(new ChatComponentText(message));
    }

    @Override
    public void addDebugToChat(IChatComponent componentText) {
        addMessageToChat(new ChatComponentText(EnumChatFormatting.YELLOW + "[Debug]: ").appendSibling(componentText));
    }

    @Override
    public void addInfoToChat(String message) {
        addInfoToChat(new ChatComponentText(message));
    }

    @Override
    public void addInfoToChat(IChatComponent componentText) {
        addMessageToChat(new ChatComponentText(EnumChatFormatting.GREEN + "[Info]: ").appendSibling(componentText));
    }

    @Override
    public void addWarnToChat(String message) {
        addWarnToChat(new ChatComponentText(message));
    }

    @Override
    public void addWarnToChat(IChatComponent componentText) {
        addMessageToChat(
                new ChatComponentText(EnumChatFormatting.LIGHT_PURPLE + "[Warn]: ").appendSibling(componentText));
    }

    @Override
    public void addErrorToChat(String message) {
        addErrorToChat(new ChatComponentText(message));
    }

    @Override
    public void addErrorToChat(IChatComponent componentText) {
        addMessageToChat(new ChatComponentText(EnumChatFormatting.RED + "[Error]: ").appendSibling(componentText));
    }

    @Override
    public void addMessageToChat(IChatComponent componentText) {
        if (mc.theWorld != null && mc.thePlayer != null) {
            mc.thePlayer.addChatMessage(componentText);
        }
    }

    /**
     * Prints a message above the hotbar
     *
     * @param message         Color it with EnumChatFormatting
     * @param displayDuration in ticks
     * @param drawShadow      Should the message be drawn with a drawShadow
     * @param shouldFade      Should the message fade away with time
     */
    @Override
    public void printMessageAboveHotbar(String message, int displayDuration, boolean drawShadow, boolean shouldFade) {
        AboveHotbarHUD.renderTextAboveHotbar(message, displayDuration, drawShadow, shouldFade);
    }
}
