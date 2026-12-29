package com.hoshivel.srmc.forge1710;

import com.hoshivel.srmc.core.SrConstants;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import cpw.mods.fml.common.event.FMLServerStoppingEvent;
import net.minecraftforge.common.MinecraftForge;

/**
 * Native Forge 1.7.10 entrypoint for Shattered Realms.
 */
@Mod(
    modid = SrConstants.MOD_ID,
    name = SrConstants.MOD_NAME,
    version = SrConstants.VERSION,
    acceptedMinecraftVersions = "[1.7.10]",
    acceptableRemoteVersions = "*"
)
public class SrMcMod {
    public static final TacticalEngine1710 ENGINE = new TacticalEngine1710();

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        WorldEventHandler handler = new WorldEventHandler(ENGINE);
        MinecraftForge.EVENT_BUS.register(handler);
        FMLCommonHandler.instance().bus().register(handler);
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        ENGINE.reset();
        event.registerServerCommand(new CommandSr(ENGINE));
    }

    @Mod.EventHandler
    public void serverStopping(FMLServerStoppingEvent event) {
        ENGINE.shutdown(FMLCommonHandler.instance().getMinecraftServerInstance());
    }
}
