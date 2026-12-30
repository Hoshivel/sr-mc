package com.hoshivel.srmc.forge1710;

import com.hoshivel.srmc.core.AstralWorldState;
import cpw.mods.fml.client.registry.ClientRegistry;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.InputEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.item.Item;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import org.lwjgl.input.Keyboard;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Client-only proxy isolating all rendering, screen, tooltip, and keybinding code from dedicated servers.
 */
@SideOnly(Side.CLIENT)
public class ClientProxy extends CommonProxy {
    private static final Queue<Runnable> PENDING_CLIENT_TASKS = new ConcurrentLinkedQueue<Runnable>();
    private static KeyBinding openSandboxKey;

    @Override
    public void preInit() {
        ClientRegistry.bindTileEntitySpecialRenderer(AstralTableTileEntity.class, new AstralTableTESR());
        FMLCommonHandler.instance().bus().register(this);
        MinecraftForge.EVENT_BUS.register(this);
    }

    @Override
    public void init() {
        openSandboxKey = new KeyBinding("key.sr_mc.open_sandbox", Keyboard.KEY_K, "key.category.sr_mc.astral");
        ClientRegistry.registerKeyBinding(openSandboxKey);
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Runnable task;
        while ((task = PENDING_CLIENT_TASKS.poll()) != null) {
            task.run();
        }
    }

    @SubscribeEvent
    public void onKeyInput(InputEvent.KeyInputEvent event) {
        if (openSandboxKey != null && openSandboxKey.isPressed()) {
            Minecraft mc = Minecraft.getMinecraft();
            if (mc.thePlayer != null && !(mc.currentScreen instanceof AstralSandboxScreen)) {
                mc.displayGuiScreen(new AstralSandboxScreen(false, 0, 0, 0, new AstralWorldState()));
            }
        }
    }

    @SubscribeEvent
    public void onItemTooltip(ItemTooltipEvent event) {
        Item item = event.itemStack.getItem();
        if (item == Item.getItemFromBlock(SrMcMod.ASTRAL_TABLE_BLOCK)) {
            event.toolTip.add(I18n.format("tooltip.sr_mc.table"));
        } else if (item == SrMcMod.ASTRAL_ASTROLABE_ITEM) {
            event.toolTip.add(I18n.format("tooltip.sr_mc.astrolabe"));
        } else if (item == SrMcMod.ELEMENTAL_WAND_ITEM) {
            event.toolTip.add(I18n.format("tooltip.sr_mc.wand"));
        }
    }

    @Override
    public void openSandbox(final boolean hasTable, final int x, final int y, final int z,
                            final int mode, final String encodedState) {
        PENDING_CLIENT_TASKS.add(new Runnable() {
            @Override
            public void run() {
                Minecraft mc = Minecraft.getMinecraft();
                AstralWorldState state = AstralWorldState.decode(encodedState);
                state.setMode(mode);
                mc.displayGuiScreen(new AstralSandboxScreen(hasTable, x, y, z, state));
            }
        });
    }
}
