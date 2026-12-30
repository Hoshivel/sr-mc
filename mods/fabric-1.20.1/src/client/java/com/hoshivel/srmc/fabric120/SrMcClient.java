package com.hoshivel.srmc.fabric120;

import com.hoshivel.srmc.core.AstralWorldState;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.core.BlockPos;
import org.lwjgl.glfw.GLFW;

/**
 * Client entrypoint for Shattered Realms: Astral Sandbox on Fabric 1.20.1.
 */
public class SrMcClient implements ClientModInitializer {
    private static KeyMapping openSandboxKey;

    @Override
    public void onInitializeClient() {
        openSandboxKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.sr_mc.open_sandbox",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_K,
                "key.category.sr_mc.astral"
        ));

        BlockEntityRenderers.register(SrMcMod.ASTRAL_TABLE_BE, AstralTableBlockEntityRenderer::new);

        ClientPlayNetworking.registerGlobalReceiver(SrMcMod.OPEN_SANDBOX_PACKET, (client, handler, buf, responseSender) -> {
            boolean hasTable = buf.readBoolean();
            BlockPos pos = buf.readBlockPos();
            int mode = buf.readVarInt();
            String encoded = buf.readUtf(com.hoshivel.srmc.core.SrConstants.MAX_STATE_LENGTH);
            client.execute(() -> {
                AstralWorldState state = AstralWorldState.isValidEncoded(encoded)
                        ? AstralWorldState.decode(encoded)
                        : new AstralWorldState();
                state.setMode(mode);
                client.setScreen(new AstralSandboxScreen(hasTable, pos, state));
            });
        });

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (openSandboxKey.consumeClick()) {
                if (mc.player != null && !(mc.screen instanceof AstralSandboxScreen)) {
                    mc.setScreen(new AstralSandboxScreen(false, BlockPos.ZERO, new AstralWorldState()));
                }
            }
        });
    }
}
