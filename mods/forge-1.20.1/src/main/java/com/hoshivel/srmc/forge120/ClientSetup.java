package com.hoshivel.srmc.forge120;

import com.hoshivel.srmc.core.AstralWorldState;
import com.hoshivel.srmc.core.SrConstants;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/**
 * Client-only event subscribers for Forge 1.20.1 (keybind, renderer registration, client tick).
 */
@Mod.EventBusSubscriber(modid = SrConstants.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
    public static KeyMapping openSandboxKey;

    private ClientSetup() {
    }

    @SubscribeEvent
    public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
        openSandboxKey = new KeyMapping(
                "key.sr_mc.open_sandbox",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_K,
                "key.category.sr_mc.astral"
        );
        event.register(openSandboxKey);
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(SrMcForgeMod.ASTRAL_TABLE_BE.get(), AstralTableBlockEntityRenderer::new);
    }

    @Mod.EventBusSubscriber(modid = SrConstants.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static final class ClientForgeEvents {
        private ClientForgeEvents() {
        }

        @SubscribeEvent
        public static void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END || openSandboxKey == null) {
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
}
