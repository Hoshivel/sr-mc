package com.hoshivel.srmc.forge1165;

import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.ExtensionPoint;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.lwjgl.glfw.GLFW;

/**
 * Client-only initializer for Forge 1.16.5.
 * Registers the Mods -> Config screen factory and schedules the K keybind registration
 * inside FMLClientSetupEvent.enqueueWork to avoid constructor-time registration races.
 */
public final class ClientSetup1165 {
    private static KeyBinding boardKey;

    private ClientSetup1165() {
    }

    public static void init() {
        ModLoadingContext.get().registerExtensionPoint(
            ExtensionPoint.CONFIGGUIFACTORY,
            () -> (mc, parentScreen) -> new ShatteredBoardScreen(parentScreen)
        );
        FMLJavaModLoadingContext.get().getModEventBus().addListener(ClientSetup1165::onClientSetup);
    }

    private static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            boardKey = new KeyBinding("key.sr_mc.board", GLFW.GLFW_KEY_K, "key.categories.sr_mc");
            ClientRegistry.registerKeyBinding(boardKey);
            MinecraftForge.EVENT_BUS.addListener(ClientSetup1165::onClientTick);
        });
    }

    private static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || boardKey == null) {
            return;
        }
        while (boardKey.consumeClick()) {
            Minecraft mc = Minecraft.getInstance();
            if (mc != null && mc.screen == null) {
                mc.setScreen(new ShatteredBoardScreen(null));
            }
        }
    }
}
