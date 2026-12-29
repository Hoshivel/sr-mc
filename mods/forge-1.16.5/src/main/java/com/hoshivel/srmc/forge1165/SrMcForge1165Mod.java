package com.hoshivel.srmc.forge1165;

import net.minecraftforge.fml.ExtensionPoint;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.network.FMLNetworkConstants;
import org.apache.commons.lang3.tuple.Pair;

/**
 * Minimal Forge 1.16.5 wrapper loading the bundled sr_mc 1.16.5 Data Pack.
 * Forge 1.16.x does not provide lowcodefml, so a compiled @Mod entrypoint is required.
 */
@Mod("sr_mc")
public class SrMcForge1165Mod {
    public SrMcForge1165Mod() {
        ModLoadingContext.get().registerExtensionPoint(
            ExtensionPoint.DISPLAYTEST,
            () -> Pair.of(() -> FMLNetworkConstants.IGNORESERVERONLY, (remote, isServer) -> true)
        );
    }
}
