package com.hoshivel.srmc.neoforge26.client;

import com.hoshivel.srmc.core.AstralWorldState;
import com.hoshivel.srmc.core.SrConstants;
import com.hoshivel.srmc.neoforge26.OpenSandboxPayload;
import com.hoshivel.srmc.neoforge26.SrMcMod;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client-only event handlers for Shattered Realms: Astral Sandbox on NeoForge 26.3.
 */
@EventBusSubscriber(modid = SrConstants.MOD_ID, value = Dist.CLIENT)
public final class SrMcClient {
    private static KeyMapping openSandboxKey;

    private SrMcClient() {
    }

    @SubscribeEvent
    public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        KeyMapping.Category category = new KeyMapping.Category(
                Identifier.fromNamespaceAndPath(SrConstants.MOD_ID, "astral")
        );
        event.registerCategory(category);
        openSandboxKey = new KeyMapping(
                "key.sr_mc.open_sandbox",
                InputConstants.KEY_K,
                category
        );
        event.register(openSandboxKey);
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(SrMcMod.ASTRAL_TABLE_BE.get(), AstralTableBlockEntityRenderer::new);
    }

    @SubscribeEvent
    public static void onRegisterClientPayloads(RegisterClientPayloadHandlersEvent event) {
        event.register(OpenSandboxPayload.TYPE, SrMcClient::handleOpenSandbox);
    }

    private static void handleOpenSandbox(OpenSandboxPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            AstralWorldState state = AstralWorldState.decode(payload.encodedState());
            state.setMode(payload.initialMode());
            Minecraft.getInstance().gui.setScreen(
                    new AstralSandboxScreen(payload.hasTable(), payload.pos(), state)
            );
        });
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (openSandboxKey == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        while (openSandboxKey.consumeClick()) {
            if (mc.player != null && !(mc.gui.screen() instanceof AstralSandboxScreen)) {
                mc.gui.setScreen(new AstralSandboxScreen(false, BlockPos.ZERO, new AstralWorldState()));
            }
        }
    }
}
