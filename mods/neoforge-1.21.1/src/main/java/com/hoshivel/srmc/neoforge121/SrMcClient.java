package com.hoshivel.srmc.neoforge121;

import com.hoshivel.srmc.core.AstralWorldState;
import com.hoshivel.srmc.core.SrConstants;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Client-only lifecycle hooks for Shattered Realms: Astral Sandbox on NeoForge 1.21.1.
 */
@EventBusSubscriber(modid = SrConstants.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class SrMcClient {
    private static KeyMapping openSandboxKey;

    private SrMcClient() {
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            SrMcMod.openSandboxClientHandler = payload -> {
                Minecraft mc = Minecraft.getInstance();
                AstralWorldState state = AstralWorldState.decode(payload.encodedState());
                state.setMode(payload.initialMode());
                mc.setScreen(new AstralSandboxScreen(payload.hasTable(), payload.pos(), state));
            };
        });
        NeoForge.EVENT_BUS.addListener(SrMcClient::onClientTick);
    }

    @SubscribeEvent
    public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        openSandboxKey = new KeyMapping(
                "key.sr_mc.open_sandbox",
                InputConstants.KEY_K,
                "key.category.sr_mc.astral"
        );
        event.register(openSandboxKey);
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(SrMcMod.ASTRAL_TABLE_BE.get(), AstralTableBlockEntityRenderer::new);
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        if (openSandboxKey == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        while (openSandboxKey.consumeClick()) {
            if (mc.player != null && !(mc.screen instanceof AstralSandboxScreen)) {
                mc.setScreen(new AstralSandboxScreen(false, BlockPos.ZERO, new AstralWorldState()));
            }
        }
    }
}
