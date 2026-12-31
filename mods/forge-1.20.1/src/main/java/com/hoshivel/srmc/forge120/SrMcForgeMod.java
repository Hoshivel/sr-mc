package com.hoshivel.srmc.forge120;

import com.hoshivel.srmc.core.AstralWorldState;
import com.hoshivel.srmc.core.SrConstants;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Common entrypoint for Shattered Realms: Astral Sandbox on Forge 1.20.1.
 */
@Mod(SrConstants.MOD_ID)
public class SrMcForgeMod {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, SrConstants.MOD_ID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, SrConstants.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, SrConstants.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, SrConstants.MOD_ID);

    public static final RegistryObject<Block> ASTRAL_TABLE_BLOCK = BLOCKS.register(
            "astral_sandbox_table",
            () -> new AstralTableBlock(BlockBehaviour.Properties.of()
                    .strength(2.5f, 6.0f)
                    .noOcclusion()
                    .lightLevel(s -> 10))
    );

    public static final RegistryObject<Item> ASTRAL_TABLE_ITEM = ITEMS.register(
            "astral_sandbox_table",
            () -> new BlockItem(ASTRAL_TABLE_BLOCK.get(), new Item.Properties())
    );

    public static final RegistryObject<Item> ASTRAL_ASTROLABE_ITEM = ITEMS.register(
            "astral_astrolabe",
            () -> new AstralAstrolabeItem(new Item.Properties().stacksTo(1))
    );

    public static final RegistryObject<Item> ELEMENTAL_WAND_ITEM = ITEMS.register(
            "elemental_wand",
            () -> new ElementalWandItem(new Item.Properties().stacksTo(1))
    );

    public static final RegistryObject<BlockEntityType<AstralTableBlockEntity>> ASTRAL_TABLE_BE = BLOCK_ENTITIES.register(
            "astral_sandbox_table",
            () -> BlockEntityType.Builder.of(AstralTableBlockEntity::new, ASTRAL_TABLE_BLOCK.get()).build(null)
    );

    public static final RegistryObject<CreativeModeTab> ASTRAL_TAB = CREATIVE_TABS.register(
            "astral",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.sr_mc.astral"))
                    .icon(() -> new ItemStack(ASTRAL_ASTROLABE_ITEM.get()))
                    .displayItems((params, out) -> {
                        out.accept(ASTRAL_TABLE_ITEM.get());
                        out.accept(ASTRAL_ASTROLABE_ITEM.get());
                        out.accept(ELEMENTAL_WAND_ITEM.get());
                    })
                    .build()
    );

    public SrMcForgeMod() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        CREATIVE_TABS.register(modBus);
        modBus.addListener(this::onCommonSetup);

        MinecraftForge.EVENT_BUS.addListener(this::onRegisterCommands);
    }

    private void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(SrNetwork::register);
    }

    private void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("sr")
                .executes(c -> openFromCommand(c.getSource().getPlayer(), 0, 0))
                .then(Commands.literal("sandbox").executes(c -> openFromCommand(c.getSource().getPlayer(), 2, 0)))
                .then(Commands.literal("codex").executes(c -> openFromCommand(c.getSource().getPlayer(), 3, 0)))
                .then(Commands.literal("trials").executes(c -> openFromCommand(c.getSource().getPlayer(), 3, 1)))
                .then(Commands.literal("scan").executes(c -> scanFromCommand(c.getSource().getPlayer())))
        );
    }

    private static int openFromCommand(ServerPlayer player, int mode, int stage) {
        if (player == null) {
            return 0;
        }
        AstralWorldState state = new AstralWorldState();
        state.setMode(mode);
        state.setStage(stage);
        SrNetwork.sendOpenSandbox(player, false, BlockPos.ZERO, mode, state.encode());
        return 1;
    }

    private static int scanFromCommand(ServerPlayer player) {
        if (player == null) {
            return 0;
        }
        int biomeId = WorldLinkHelper.scanBiomeId(player.serverLevel(), player.blockPosition());
        AstralWorldState state = new AstralWorldState();
        state.applyMcBiome(biomeId);
        state.setMode(2);
        SrNetwork.sendOpenSandbox(player, false, BlockPos.ZERO, 2, state.encode());
        WorldLinkHelper.notifyScanOpened(player, biomeId);
        return 1;
    }
}
