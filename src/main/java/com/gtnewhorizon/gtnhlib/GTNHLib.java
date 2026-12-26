package com.gtnewhorizon.gtnhlib;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.gtnewhorizon.gtnhlib.api.blockstate.BlockStates;
import com.gtnewhorizon.gtnhlib.integration.mui2.CustomGuiTextures;
import com.gtnewhorizon.gtnhlib.integration.mui2.CustomWidgetTheme;
import com.gtnewhorizon.gtnhlib.integration.mui2.TeamGuiFactory;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.*;

@Mod(
        modid = GTNHLib.MODID,
        version = Tags.VERSION,
        name = GTNHLib.MODNAME,
        acceptedMinecraftVersions = "[1.7.10]",
        // Before, since Dashboard itself requires GTNHLib
        dependencies = "before:dashboard@[1.0.2,)",
        acceptableRemoteVersions = "[0.0.13,)")
public class GTNHLib {

    public static final String MODID = "gtnhlib";
    public static final String MODNAME = "GTNH Lib";
    public static final String GROUPNAME = "com.gtnewhorizon.gtnhlib";
    public static final String RESOURCE_DOMAIN = "gtnhlib";
    public static final Logger LOG = LogManager.getLogger(GTNHLib.MODID);

    @SidedProxy(clientSide = GTNHLib.GROUPNAME + ".ClientProxy", serverSide = GTNHLib.GROUPNAME + ".CommonProxy")
    public static CommonProxy proxy;

    public static boolean isMFRLoaded;
    public static boolean isCoFHCoreLoaded;
    public static boolean isMui2Loaded;

    @Mod.EventHandler
    public void construct(FMLConstructionEvent event) {
        proxy.construct(event);
    }

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        isMFRLoaded = Loader.isModLoaded("MineFactoryReloaded");
        isCoFHCoreLoaded = Loader.isModLoaded("CoFHCore");
        isMui2Loaded = Loader.isModLoaded("modularui2");

        LOG.info("GTNHLib MUI2 integration enabled (for teams UI): {}", isMui2Loaded);
        if (isMui2Loaded) {
            CustomGuiTextures.init();
            CustomWidgetTheme.init();
            TeamGuiFactory.init();
        }

        proxy.preInit(event);
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        proxy.init(event);
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        proxy.postInit(event);
    }

    @Mod.EventHandler
    public void loadComplete(FMLLoadCompleteEvent event) {
        BlockStates.checkDefinitions();
    }

    @Mod.EventHandler
    public void serverAboutToStart(FMLServerAboutToStartEvent event) {
        proxy.serverAboutToStart(event);
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        proxy.serverStarting(event);
    }

    @Mod.EventHandler
    public void serverStarted(FMLServerStartedEvent event) {
        proxy.serverStarted(event);
    }

    @Mod.EventHandler
    public void serverStopping(FMLServerStoppingEvent event) {
        proxy.serverStopping(event);
    }

    @Mod.EventHandler
    public void serverStopped(FMLServerStoppedEvent event) {
        proxy.serverStopped(event);
    }

    public static void debug(String message) {
        LOG.debug(message);
    }

    public static void info(String message) {
        LOG.info(message);
    }

    public static void warn(String message) {
        LOG.warn(message);
    }

    public static void error(String message) {
        LOG.error(message);
    }
}
