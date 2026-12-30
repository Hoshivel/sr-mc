package com.hoshivel.srmc.forge120;

import com.hoshivel.srmc.core.AstralWorldState;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

/**
 * Isolated client packet handler invoked via DistExecutor so dedicated servers never load Screen classes.
 */
public final class ClientPacketHandlers {
    private ClientPacketHandlers() {
    }

    public static void handleOpenSandbox(boolean hasTable, BlockPos pos, int mode, String encoded) {
        Minecraft mc = Minecraft.getInstance();
        AstralWorldState state = AstralWorldState.isValidEncoded(encoded)
                ? AstralWorldState.decode(encoded)
                : new AstralWorldState();
        state.setMode(mode);
        mc.setScreen(new AstralSandboxScreen(hasTable, pos, state));
    }
}
