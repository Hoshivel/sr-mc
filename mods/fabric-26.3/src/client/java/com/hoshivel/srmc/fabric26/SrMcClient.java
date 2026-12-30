package com.hoshivel.srmc.fabric26;

import com.hoshivel.srmc.core.AstralWorldState;
import com.hoshivel.srmc.core.SrConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

/**
 * Client entrypoint for Shattered Realms: Astral Sandbox on Fabric 26.3.
 */
public class SrMcClient implements ClientModInitializer {
    private static KeyMapping openSandboxKey;
    private static Object autoCapture;
    private static java.lang.reflect.Method autoCaptureTick;

    @Override
    public void onInitializeClient() {
        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(SrConstants.MOD_ID, "astral"));
        openSandboxKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.sr_mc.open_sandbox",
                InputConstants.KEY_K,
                category
        ));

        BlockEntityRendererRegistry.register(SrMcMod.ASTRAL_TABLE_BE, AstralTableBlockEntityRenderer::new);

        ClientPlayNetworking.registerGlobalReceiver(OpenSandboxPayload.TYPE, (payload, ctx) -> {
            ctx.client().execute(() -> {
                AstralWorldState state = AstralWorldState.decode(payload.encodedState());
                state.setMode(payload.initialMode());
                ctx.client().gui.setScreen(new AstralSandboxScreen(payload.hasTable(), payload.pos(), state));
            });
        });

        String captureDir = System.getProperty("srmc.autoCaptureDir");
        if (captureDir != null && !captureDir.isBlank()) {
            try {
                Class<?> cls = Class.forName("com.hoshivel.srmc.fabric26.AutoCaptureController");
                autoCapture = cls.getDeclaredMethod("createIfEnabled").invoke(null);
                if (autoCapture != null) {
                    autoCaptureTick = cls.getDeclaredMethod("tick", net.minecraft.client.Minecraft.class);
                }
            } catch (ReflectiveOperationException ignored) {
                // Excluded from release JARs.
            }
        }

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (openSandboxKey.consumeClick()) {
                if (mc.player != null && !(mc.gui.screen() instanceof AstralSandboxScreen)) {
                    mc.gui.setScreen(new AstralSandboxScreen(false, net.minecraft.core.BlockPos.ZERO, new AstralWorldState()));
                }
            }
            if (autoCapture != null && autoCaptureTick != null) {
                try {
                    autoCaptureTick.invoke(autoCapture, mc);
                } catch (ReflectiveOperationException ignored) {
                    autoCapture = null;
                }
            }
        });
    }
}
