package com.hoshivel.srmc.forge116;

import com.hoshivel.srmc.core.AstralWorldState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.item.Item;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.lwjgl.glfw.GLFW;

/**
 * Client-only setup isolating all rendering, screen, and keybinding references from dedicated servers.
 */
@OnlyIn(Dist.CLIENT)
public final class ClientSetup {
    private static KeyBinding openSandboxKey;

    private ClientSetup() {
    }

    public static void init() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        modBus.addListener(ClientSetup::onClientSetup);
        MinecraftForge.EVENT_BUS.addListener(ClientSetup::onClientTick);
        MinecraftForge.EVENT_BUS.addListener(ClientSetup::onItemTooltip);
    }

    private static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ClientRegistry.bindTileEntityRenderer(SrMcMod.ASTRAL_TABLE_TE.get(), AstralTableTileEntityRenderer::new);
            openSandboxKey = new KeyBinding("key.sr_mc.open_sandbox", GLFW.GLFW_KEY_K, "key.category.sr_mc.astral");
            ClientRegistry.registerKeyBinding(openSandboxKey);
        });
    }

    private static void onItemTooltip(ItemTooltipEvent event) {
        Item item = event.getItemStack().getItem();
        if (item == SrMcMod.ASTRAL_TABLE_ITEM.get()) {
            event.getToolTip().add(new TranslationTextComponent("tooltip.sr_mc.table"));
        } else if (item == SrMcMod.ASTRAL_ASTROLABE_ITEM.get()) {
            event.getToolTip().add(new TranslationTextComponent("tooltip.sr_mc.astrolabe"));
        } else if (item == SrMcMod.ELEMENTAL_WAND_ITEM.get()) {
            event.getToolTip().add(new TranslationTextComponent("tooltip.sr_mc.wand"));
        }
    }

    private static void onClientTick(TickEvent.ClientTickEvent event) {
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

    public static void openSandbox(OpenSandboxPacket msg) {
        Minecraft mc = Minecraft.getInstance();
        AstralWorldState state = AstralWorldState.decode(msg.encodedState);
        state.setMode(msg.mode);
        mc.setScreen(new AstralSandboxScreen(msg.hasTable, msg.pos, state));
    }
}
