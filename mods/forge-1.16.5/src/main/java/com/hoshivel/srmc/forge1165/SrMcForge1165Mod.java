package com.hoshivel.srmc.forge1165;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.ExtensionPoint;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.network.FMLNetworkConstants;
import org.apache.commons.lang3.tuple.Pair;

/**
 * Forge 1.16.5 wrapper loading the bundled sr_mc 1.16.5 Data Pack and registering
 * the optional client-only Shattered Astrolabe GUI via DistExecutor.
 */
@Mod("sr_mc")
public class SrMcForge1165Mod {
    public SrMcForge1165Mod() {
        ModLoadingContext.get().registerExtensionPoint(
            ExtensionPoint.DISPLAYTEST,
            () -> Pair.of(() -> FMLNetworkConstants.IGNORESERVERONLY, (remote, isServer) -> true)
        );
        DistExecutor.safeRunWhenOn(Dist.CLIENT, () -> ClientSetup1165::init);
    }
}
