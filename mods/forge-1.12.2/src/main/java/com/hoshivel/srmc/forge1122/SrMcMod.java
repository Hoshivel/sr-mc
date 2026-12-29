package com.hoshivel.srmc.forge1122;

import com.hoshivel.srmc.core.SrConstants;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.common.event.FMLServerStoppingEvent;

/**
 * Native Forge 1.12.2 (and Cleanroom Loader compatible) entrypoint for Shattered Realms.
 */
@Mod(
    modid = SrConstants.MOD_ID,
    name = SrConstants.MOD_NAME,
    version = SrConstants.VERSION,
    acceptedMinecraftVersions = "[1.12,1.12.2]",
    acceptableRemoteVersions = "*"
)
public class SrMcMod {
    public static final TacticalEngine1122 ENGINE = new TacticalEngine1122();

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        MinecraftForge.EVENT_BUS.register(new WorldEventHandler(ENGINE));
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        ENGINE.reset();
        event.registerServerCommand(new CommandSr(ENGINE));
    }

    @Mod.EventHandler
    public void serverStopping(FMLServerStoppingEvent event) {
        ENGINE.shutdown(net.minecraftforge.fml.common.FMLCommonHandler.instance().getMinecraftServerInstance());
    }
}
