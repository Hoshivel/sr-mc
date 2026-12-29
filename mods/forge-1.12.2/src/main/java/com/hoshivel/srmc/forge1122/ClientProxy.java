package com.hoshivel.srmc.forge1122;

import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;

/**
 * Client-only proxy for Forge 1.12.2 registering the K keybind and safe pending GUI flag.
 */
public class ClientProxy extends CommonProxy {
    private KeyBinding boardKey;
    private volatile boolean pendingOpen;

    @Override
    public void registerClientHooks() {
        boardKey = new KeyBinding("key.sr_mc.board", Keyboard.KEY_K, "key.categories.sr_mc");
        ClientRegistry.registerKeyBinding(boardKey);
        MinecraftForge.EVENT_BUS.register(this);
    }

    @Override
    public boolean queueOpenBoardGui(EntityPlayerMP player) {
        if (!FMLCommonHandler.instance().getSide().isClient()) {
            return false;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc == null || mc.player == null || player == null) {
            return false;
        }
        if (!mc.player.getUniqueID().equals(player.getUniqueID())) {
            return false;
        }
        pendingOpen = true;
        return true;
    }

    @SubscribeEvent
    public void onKeyInput(InputEvent.KeyInputEvent event) {
        if (boardKey != null && boardKey.isPressed()) {
            Minecraft mc = Minecraft.getMinecraft();
            if (mc != null && mc.currentScreen == null) {
                mc.displayGuiScreen(new GuiShatteredBoard(null));
            }
        }
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !pendingOpen) {
            return;
        }
        pendingOpen = false;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc != null) {
            mc.displayGuiScreen(new GuiShatteredBoard(null));
        }
    }
}
