package com.hoshivel.srmc.forge1710;

import net.minecraft.entity.player.EntityPlayerMP;

/**
 * Server-safe common proxy for Forge 1.7.10. Must NEVER reference client or LWJGL classes.
 */
public class CommonProxy {
    public void registerClientHooks() {
        // No-op on dedicated server.
    }

    public boolean queueOpenBoardGui(EntityPlayerMP player) {
        return false;
    }
}
