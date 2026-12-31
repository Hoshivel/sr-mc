package com.hoshivel.srmc.forge116;

import com.hoshivel.srmc.core.AstralWorldState;
import com.hoshivel.srmc.core.SrConstants;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.command.CommandSource;
import net.minecraft.command.Commands;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityType;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.network.NetworkDirection;
import net.minecraftforge.fml.network.NetworkRegistry;
import net.minecraftforge.fml.network.PacketDistributor;
import net.minecraftforge.fml.network.simple.SimpleChannel;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Optional;

/**
 * Common entrypoint for Shattered Realms: Astral Sandbox on Forge 1.16.5.
 */
@Mod(SrConstants.MOD_ID)
public class SrMcMod {
    private static final String PROTOCOL_VERSION = "1";

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, SrConstants.MOD_ID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, SrConstants.MOD_ID);
    public static final DeferredRegister<TileEntityType<?>> TILE_ENTITIES = DeferredRegister.create(ForgeRegistries.TILE_ENTITIES, SrConstants.MOD_ID);

    public static final ItemGroup ASTRAL_TAB = new ItemGroup(SrConstants.MOD_ID + ".astral") {
        @Override
        public ItemStack makeIcon() {
            return new ItemStack(ASTRAL_ASTROLABE_ITEM.get());
        }
    };

    public static final RegistryObject<Block> ASTRAL_TABLE_BLOCK = BLOCKS.register(
            "astral_sandbox_table",
            () -> new AstralTableBlock(AbstractBlock.Properties.of(Material.STONE)
                    .strength(2.5f, 6.0f)
                    .noOcclusion()
                    .lightLevel(state -> 10))
    );

    public static final RegistryObject<Item> ASTRAL_TABLE_ITEM = ITEMS.register(
            "astral_sandbox_table",
            () -> new BlockItem(ASTRAL_TABLE_BLOCK.get(), new Item.Properties().tab(ASTRAL_TAB))
    );

    public static final RegistryObject<Item> ASTRAL_ASTROLABE_ITEM = ITEMS.register(
            "astral_astrolabe",
            () -> new AstralAstrolabeItem(new Item.Properties().tab(ASTRAL_TAB).stacksTo(1))
    );

    public static final RegistryObject<Item> ELEMENTAL_WAND_ITEM = ITEMS.register(
            "elemental_wand",
            () -> new ElementalWandItem(new Item.Properties().tab(ASTRAL_TAB).stacksTo(1))
    );

    public static final RegistryObject<TileEntityType<AstralTableTileEntity>> ASTRAL_TABLE_TE = TILE_ENTITIES.register(
            "astral_sandbox_table",
            () -> TileEntityType.Builder.of(AstralTableTileEntity::new, ASTRAL_TABLE_BLOCK.get()).build(null)
    );

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(SrConstants.MOD_ID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    public SrMcMod() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        TILE_ENTITIES.register(modBus);

        CHANNEL.registerMessage(
                0,
                OpenSandboxPacket.class,
                OpenSandboxPacket::encode,
                OpenSandboxPacket::decode,
                OpenSandboxPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT)
        );
        CHANNEL.registerMessage(
                1,
                SyncTableStatePacket.class,
                SyncTableStatePacket::encode,
                SyncTableStatePacket::decode,
                SyncTableStatePacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER)
        );

        MinecraftForge.EVENT_BUS.addListener(this::registerCommands);
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> ClientSetup::init);
    }

    private void registerCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSource> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("sr")
                .executes(ctx -> openFromCommand(ctx.getSource(), 0, 0))
                .then(Commands.literal("sandbox").executes(ctx -> openFromCommand(ctx.getSource(), 2, 0)))
                .then(Commands.literal("codex").executes(ctx -> openFromCommand(ctx.getSource(), 3, 0)))
                .then(Commands.literal("trials").executes(ctx -> openFromCommand(ctx.getSource(), 3, 1)))
                .then(Commands.literal("scan").executes(ctx -> scanFromCommand(ctx.getSource())))
        );
    }

    private static int openFromCommand(CommandSource source, int mode, int stage) {
        if (source.getEntity() instanceof ServerPlayerEntity) {
            ServerPlayerEntity player = (ServerPlayerEntity) source.getEntity();
            AstralWorldState state = new AstralWorldState();
            state.setMode(mode);
            state.setStage(stage);
            CHANNEL.send(
                    PacketDistributor.PLAYER.with(() -> player),
                    new OpenSandboxPacket(false, BlockPos.ZERO, mode, state.encode())
            );
            return 1;
        }
        return 0;
    }

    private static int scanFromCommand(CommandSource source) {
        if (source.getEntity() instanceof ServerPlayerEntity) {
            ServerPlayerEntity player = (ServerPlayerEntity) source.getEntity();
            int biomeId = WorldLinkHelper.scanBiomeId(player.getLevel(), player.blockPosition());
            AstralWorldState state = new AstralWorldState();
            state.applyMcBiome(biomeId);
            state.setMode(2);
            CHANNEL.send(
                    PacketDistributor.PLAYER.with(() -> player),
                    new OpenSandboxPacket(false, BlockPos.ZERO, 2, state.encode())
            );
            WorldLinkHelper.notifyScanOpened(player, biomeId);
            return 1;
        }
        return 0;
    }
}
