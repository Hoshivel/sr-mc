package com.hoshivel.srmc.forge112;

import com.hoshivel.srmc.core.AstralWorldState;
import com.hoshivel.srmc.core.SrConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.item.Item;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Keyboard;

/**
 * Client-only proxy isolating all rendering, screen, model, and keybinding code from dedicated servers.
 */
@SideOnly(Side.CLIENT)
@Mod.EventBusSubscriber(value = Side.CLIENT, modid = SrConstants.MOD_ID)
public class ClientProxy extends CommonProxy {
    private static KeyBinding openSandboxKey;

    @SubscribeEvent
    public static void onRegisterModels(ModelRegistryEvent event) {
        registerItemModel(SrMcMod.ASTRAL_TABLE_ITEM);
        registerItemModel(SrMcMod.ASTRAL_ASTROLABE_ITEM);
        registerItemModel(SrMcMod.ELEMENTAL_WAND_ITEM);
    }

    private static void registerItemModel(Item item) {
        ModelLoader.setCustomModelResourceLocation(
                item,
                0,
                new ModelResourceLocation(item.getRegistryName(), "inventory")
        );
    }

    @Override
    public void preInit() {
        ClientRegistry.bindTileEntitySpecialRenderer(AstralTableTileEntity.class, new AstralTableTESR());
        MinecraftForge.EVENT_BUS.register(this);

        String captureDir = System.getProperty("srmc.autoCaptureDir");
        if (captureDir != null && !captureDir.trim().isEmpty()) {
            try {
                Class<?> cls = Class.forName("com.hoshivel.srmc.forge112.AutoCapture1122");
                Object autoCapture = cls.getMethod("createIfEnabled").invoke(null);
                if (autoCapture != null) {
                    MinecraftForge.EVENT_BUS.register(autoCapture);
                }
            } catch (ReflectiveOperationException ignored) {
                // Excluded from release JARs.
            }
        }
    }

    @Override
    public void init() {
        openSandboxKey = new KeyBinding("key.sr_mc.open_sandbox", Keyboard.KEY_K, "key.category.sr_mc.astral");
        ClientRegistry.registerKeyBinding(openSandboxKey);
    }

    @SubscribeEvent
    public void onKeyInput(InputEvent.KeyInputEvent event) {
        if (openSandboxKey != null && openSandboxKey.isPressed()) {
            Minecraft mc = Minecraft.getMinecraft();
            if (mc.player != null && !(mc.currentScreen instanceof AstralSandboxScreen)) {
                mc.displayGuiScreen(new AstralSandboxScreen(false, BlockPos.ORIGIN, new AstralWorldState()));
            }
        }
    }

    @SubscribeEvent
    public void onItemTooltip(ItemTooltipEvent event) {
        Item item = event.getItemStack().getItem();
        if (item == SrMcMod.ASTRAL_TABLE_ITEM) {
            event.getToolTip().add(I18n.format("tooltip.sr_mc.table"));
        } else if (item == SrMcMod.ASTRAL_ASTROLABE_ITEM) {
            event.getToolTip().add(I18n.format("tooltip.sr_mc.astrolabe"));
        } else if (item == SrMcMod.ELEMENTAL_WAND_ITEM) {
            event.getToolTip().add(I18n.format("tooltip.sr_mc.wand"));
        }
    }

    @Override
    public void openSandbox(final boolean hasTable, final BlockPos pos, final int mode, final String encodedState) {
        final Minecraft mc = Minecraft.getMinecraft();
        mc.addScheduledTask(new Runnable() {
            @Override
            public void run() {
                AstralWorldState state = AstralWorldState.decode(encodedState);
                state.setMode(mode);
                mc.displayGuiScreen(new AstralSandboxScreen(hasTable, pos, state));
            }
        });
    }
}
