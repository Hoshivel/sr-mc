package com.hoshivel.srmc.forge1710;

import cpw.mods.fml.client.registry.ClientRegistry;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.InputEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.player.EntityPlayerMP;
import org.lwjgl.input.Keyboard;

/**
 * Client-only proxy for Forge 1.7.10 registering the K keybind and safe pending GUI flag.
 */
public class ClientProxy extends CommonProxy {
    private KeyBinding boardKey;
    private volatile boolean pendingOpen;

    @Override
    public void registerClientHooks() {
        boardKey = new KeyBinding("key.sr_mc.board", Keyboard.KEY_K, "key.categories.sr_mc");
        ClientRegistry.registerKeyBinding(boardKey);
        FMLCommonHandler.instance().bus().register(this);
    }

    @Override
    public boolean queueOpenBoardGui(EntityPlayerMP player) {
        if (!FMLCommonHandler.instance().getSide().isClient()) {
            return false;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc == null || mc.thePlayer == null || player == null) {
            return false;
        }
        if (!mc.thePlayer.getUniqueID().equals(player.getUniqueID())) {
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
