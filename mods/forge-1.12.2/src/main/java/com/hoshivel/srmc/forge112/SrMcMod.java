package com.hoshivel.srmc.forge112;

import com.hoshivel.srmc.core.SrConstants;
import net.minecraft.block.Block;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.fml.relauncher.Side;

/**
 * Common entrypoint for Shattered Realms: Astral Sandbox on Forge 1.12.2.
 */
@Mod(
        modid = SrConstants.MOD_ID,
        name = SrConstants.MOD_NAME,
        version = SrConstants.VERSION,
        acceptedMinecraftVersions = "[1.12.2]"
)
@Mod.EventBusSubscriber(modid = SrConstants.MOD_ID)
public class SrMcMod {
    @Mod.Instance(SrConstants.MOD_ID)
    public static SrMcMod instance;

    @SidedProxy(
            clientSide = "com.hoshivel.srmc.forge112.ClientProxy",
            serverSide = "com.hoshivel.srmc.forge112.CommonProxy"
    )
    public static CommonProxy proxy;

    public static SimpleNetworkWrapper NETWORK;

    public static final CreativeTabs ASTRAL_TAB = new CreativeTabs("sr_mc_astral") {
        @Override
        public ItemStack createIcon() {
            return new ItemStack(ASTRAL_ASTROLABE_ITEM);
        }
    };

    public static final Block ASTRAL_TABLE_BLOCK = new AstralTableBlock()
            .setRegistryName(SrConstants.MOD_ID, "astral_sandbox_table")
            .setTranslationKey(SrConstants.MOD_ID + ".astral_sandbox_table")
            .setCreativeTab(ASTRAL_TAB);

    public static final Item ASTRAL_TABLE_ITEM = new ItemBlock(ASTRAL_TABLE_BLOCK)
            .setRegistryName(SrConstants.MOD_ID, "astral_sandbox_table")
            .setTranslationKey(SrConstants.MOD_ID + ".astral_sandbox_table");

    public static final Item ASTRAL_ASTROLABE_ITEM = new AstralAstrolabeItem()
            .setRegistryName(SrConstants.MOD_ID, "astral_astrolabe")
            .setTranslationKey(SrConstants.MOD_ID + ".astral_astrolabe")
            .setCreativeTab(ASTRAL_TAB);

    public static final Item ELEMENTAL_WAND_ITEM = new ElementalWandItem()
            .setRegistryName(SrConstants.MOD_ID, "elemental_wand")
            .setTranslationKey(SrConstants.MOD_ID + ".elemental_wand")
            .setCreativeTab(ASTRAL_TAB);

    @SubscribeEvent
    public static void onRegisterBlocks(RegistryEvent.Register<Block> event) {
        event.getRegistry().register(ASTRAL_TABLE_BLOCK);
    }

    @SubscribeEvent
    public static void onRegisterItems(RegistryEvent.Register<Item> event) {
        event.getRegistry().registerAll(ASTRAL_TABLE_ITEM, ASTRAL_ASTROLABE_ITEM, ELEMENTAL_WAND_ITEM);
    }

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        GameRegistry.registerTileEntity(
                AstralTableTileEntity.class,
                new ResourceLocation(SrConstants.MOD_ID, "astral_sandbox_table")
        );

        NETWORK = NetworkRegistry.INSTANCE.newSimpleChannel(SrConstants.MOD_ID);
        NETWORK.registerMessage(OpenSandboxMessage.Handler.class, OpenSandboxMessage.class, 0, Side.CLIENT);
        NETWORK.registerMessage(SyncTableStateMessage.Handler.class, SyncTableStateMessage.class, 1, Side.SERVER);

        proxy.preInit();
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        proxy.init();
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        event.registerServerCommand(new SrCommand());
    }
}
