package com.hoshivel.srmc.forge1710;

import com.hoshivel.srmc.core.SrConstants;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import net.minecraft.block.Block;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Common entrypoint for Shattered Realms: Astral Sandbox on Forge 1.7.10.
 */
@Mod(
        modid = SrConstants.MOD_ID,
        name = SrConstants.MOD_NAME,
        version = SrConstants.VERSION,
        acceptedMinecraftVersions = "[1.7.10]"
)
public class SrMcMod {
    @Mod.Instance(SrConstants.MOD_ID)
    public static SrMcMod instance;

    @SidedProxy(
            clientSide = "com.hoshivel.srmc.forge1710.ClientProxy",
            serverSide = "com.hoshivel.srmc.forge1710.CommonProxy"
    )
    public static CommonProxy proxy;

    public static SimpleNetworkWrapper NETWORK;
    public static final Queue<Runnable> PENDING_SERVER_TASKS = new ConcurrentLinkedQueue<Runnable>();

    public static final CreativeTabs ASTRAL_TAB = new CreativeTabs("sr_mc_astral") {
        @Override
        public Item getTabIconItem() {
            return ASTRAL_ASTROLABE_ITEM;
        }
    };

    public static Block ASTRAL_TABLE_BLOCK;
    public static Item ASTRAL_ASTROLABE_ITEM;
    public static Item ELEMENTAL_WAND_ITEM;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        ASTRAL_TABLE_BLOCK = new AstralTableBlock()
                .setBlockName(SrConstants.MOD_ID + ".astral_sandbox_table")
                .setCreativeTab(ASTRAL_TAB);
        GameRegistry.registerBlock(ASTRAL_TABLE_BLOCK, "astral_sandbox_table");
        GameRegistry.registerTileEntity(AstralTableTileEntity.class, SrConstants.MOD_ID + ":astral_sandbox_table");

        ASTRAL_ASTROLABE_ITEM = new AstralAstrolabeItem()
                .setUnlocalizedName(SrConstants.MOD_ID + ".astral_astrolabe")
                .setTextureName(SrConstants.MOD_ID + ":astral_astrolabe")
                .setCreativeTab(ASTRAL_TAB);
        GameRegistry.registerItem(ASTRAL_ASTROLABE_ITEM, "astral_astrolabe");

        ELEMENTAL_WAND_ITEM = new ElementalWandItem()
                .setUnlocalizedName(SrConstants.MOD_ID + ".elemental_wand")
                .setTextureName(SrConstants.MOD_ID + ":elemental_wand")
                .setCreativeTab(ASTRAL_TAB);
        GameRegistry.registerItem(ELEMENTAL_WAND_ITEM, "elemental_wand");

        // Shaped recipes (1.7.10 has no JSON recipe system)
        GameRegistry.addRecipe(new ItemStack(ASTRAL_ASTROLABE_ITEM),
                " G ", "GCG", " L ",
                'G', Items.gold_ingot,
                'C', Items.compass,
                'L', new ItemStack(Items.dye, 1, 4)
        );
        GameRegistry.addRecipe(new ItemStack(ASTRAL_TABLE_BLOCK),
                "GCG", "ODO", "GBG",
                'G', Items.gold_ingot,
                'C', Items.compass,
                'O', Blocks.obsidian,
                'D', Items.diamond,
                'B', Blocks.bookshelf
        );
        GameRegistry.addRecipe(new ItemStack(ELEMENTAL_WAND_ITEM),
                "  E", " G ", "S  ",
                'E', Items.ender_pearl,
                'G', Items.gold_ingot,
                'S', Items.stick
        );

        NETWORK = NetworkRegistry.INSTANCE.newSimpleChannel(SrConstants.MOD_ID);
        NETWORK.registerMessage(OpenSandboxMessage.Handler.class, OpenSandboxMessage.class, 0, Side.CLIENT);
        NETWORK.registerMessage(SyncTableStateMessage.Handler.class, SyncTableStateMessage.class, 1, Side.SERVER);

        FMLCommonHandler.instance().bus().register(this);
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

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Runnable task;
        while ((task = PENDING_SERVER_TASKS.poll()) != null) {
            task.run();
        }
    }
}
