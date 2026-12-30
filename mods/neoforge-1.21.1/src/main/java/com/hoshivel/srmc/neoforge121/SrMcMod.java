package com.hoshivel.srmc.neoforge121;

import com.hoshivel.srmc.core.AstralWorldState;
import com.hoshivel.srmc.core.SrConstants;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Consumer;

/**
 * Common entrypoint for Shattered Realms: Astral Sandbox on NeoForge 1.21.1.
 */
@Mod(SrConstants.MOD_ID)
public class SrMcMod {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(SrConstants.MOD_ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SrConstants.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, SrConstants.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, SrConstants.MOD_ID);

    public static final DeferredBlock<AstralTableBlock> ASTRAL_TABLE_BLOCK = BLOCKS.register(
            "astral_sandbox_table",
            () -> new AstralTableBlock(BlockBehaviour.Properties.of()
                    .strength(2.5f, 6.0f)
                    .noOcclusion()
                    .lightLevel(s -> 10))
    );

    public static final DeferredItem<BlockItem> ASTRAL_TABLE_ITEM = ITEMS.register(
            "astral_sandbox_table",
            () -> new BlockItem(ASTRAL_TABLE_BLOCK.get(), new Item.Properties())
    );

    public static final DeferredItem<AstralAstrolabeItem> ASTRAL_ASTROLABE_ITEM = ITEMS.register(
            "astral_astrolabe",
            () -> new AstralAstrolabeItem(new Item.Properties().stacksTo(1))
    );

    public static final DeferredItem<ElementalWandItem> ELEMENTAL_WAND_ITEM = ITEMS.register(
            "elemental_wand",
            () -> new ElementalWandItem(new Item.Properties().stacksTo(1))
    );

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AstralTableBlockEntity>> ASTRAL_TABLE_BE = BLOCK_ENTITIES.register(
            "astral_sandbox_table",
            () -> BlockEntityType.Builder.of(AstralTableBlockEntity::new, ASTRAL_TABLE_BLOCK.get()).build(null)
    );

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> ASTRAL_TAB = CREATIVE_TABS.register(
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

    // Populated strictly by Dist.CLIENT setup so common classes never reference client types
    public static volatile Consumer<OpenSandboxPayload> openSandboxClientHandler;

    public SrMcMod(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITIES.register(modEventBus);
        CREATIVE_TABS.register(modEventBus);

        modEventBus.addListener(this::registerPayloads);
        NeoForge.EVENT_BUS.addListener(this::registerCommands);
    }

    private void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(
                OpenSandboxPayload.TYPE,
                OpenSandboxPayload.CODEC,
                (payload, ctx) -> {
                    Consumer<OpenSandboxPayload> handler = openSandboxClientHandler;
                    if (handler != null) {
                        ctx.enqueueWork(() -> handler.accept(payload));
                    }
                }
        );
        registrar.playToServer(
                SyncTableStatePayload.TYPE,
                SyncTableStatePayload.CODEC,
                (payload, ctx) -> {
                    String encoded = payload.encodedState();
                    BlockPos pos = payload.pos();
                    if (!AstralWorldState.isValidEncoded(encoded)) {
                        return;
                    }
                    ctx.enqueueWork(() -> {
                        if (!(ctx.player() instanceof ServerPlayer player)) {
                            return;
                        }
                        ServerLevel level = player.serverLevel();
                        if (!level.isLoaded(pos)) {
                            return;
                        }
                        if (player.distanceToSqr(Vec3.atCenterOf(pos)) > 64.0) {
                            return;
                        }
                        BlockEntity be = level.getBlockEntity(pos);
                        if (be instanceof AstralTableBlockEntity tableBe) {
                            tableBe.setEncodedState(encoded);
                        }
                    });
                }
        );
    }

    private void registerCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("sr")
                .executes(c -> openFromCommand(c.getSource().getPlayer(), 0))
                .then(Commands.literal("sandbox").executes(c -> openFromCommand(c.getSource().getPlayer(), 2)))
                .then(Commands.literal("codex").executes(c -> openFromCommand(c.getSource().getPlayer(), 3)))
        );
    }

    private static int openFromCommand(ServerPlayer player, int mode) {
        if (player == null) {
            return 0;
        }
        AstralWorldState state = new AstralWorldState();
        state.setMode(mode);
        PacketDistributor.sendToPlayer(player, new OpenSandboxPayload(false, BlockPos.ZERO, mode, state.encode()));
        return 1;
    }
}
