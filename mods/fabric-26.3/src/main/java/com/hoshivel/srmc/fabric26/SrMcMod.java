package com.hoshivel.srmc.fabric26;

import com.hoshivel.srmc.core.AstralWorldBridge;
import com.hoshivel.srmc.core.AstralWorldState;
import com.hoshivel.srmc.core.SrConstants;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.phys.Vec3;

/**
 * Common entrypoint for Shattered Realms: Astral Sandbox on Fabric 26.3.
 */
public class SrMcMod implements ModInitializer {
    public static final Identifier TABLE_ID = Identifier.fromNamespaceAndPath(SrConstants.MOD_ID, "astral_sandbox_table");
    public static final Identifier ASTROLABE_ID = Identifier.fromNamespaceAndPath(SrConstants.MOD_ID, "astral_astrolabe");
    public static final Identifier WAND_ID = Identifier.fromNamespaceAndPath(SrConstants.MOD_ID, "elemental_wand");
    public static final Identifier TAB_ID = Identifier.fromNamespaceAndPath(SrConstants.MOD_ID, "astral");

    public static Block ASTRAL_TABLE_BLOCK;
    public static Item ASTRAL_TABLE_ITEM;
    public static Item ASTRAL_ASTROLABE_ITEM;
    public static Item ELEMENTAL_WAND_ITEM;
    public static BlockEntityType<AstralTableBlockEntity> ASTRAL_TABLE_BE;
    public static CreativeModeTab ASTRAL_TAB;

    @Override
    public void onInitialize() {
        ResourceKey<Block> tableBlockKey = ResourceKey.create(Registries.BLOCK, TABLE_ID);
        ASTRAL_TABLE_BLOCK = Registry.register(
                BuiltInRegistries.BLOCK,
                tableBlockKey,
                new AstralTableBlock(BlockBehaviour.Properties.of()
                        .setId(tableBlockKey)
                        .strength(2.5f, 6.0f)
                        .noOcclusion()
                        .lightLevel(s -> 10))
        );

        ResourceKey<Item> tableItemKey = ResourceKey.create(Registries.ITEM, TABLE_ID);
        ASTRAL_TABLE_ITEM = Registry.register(
                BuiltInRegistries.ITEM,
                tableItemKey,
                new BlockItem(ASTRAL_TABLE_BLOCK, new Item.Properties().setId(tableItemKey).useBlockDescriptionPrefix())
        );

        ResourceKey<Item> astrolabeKey = ResourceKey.create(Registries.ITEM, ASTROLABE_ID);
        ASTRAL_ASTROLABE_ITEM = Registry.register(
                BuiltInRegistries.ITEM,
                astrolabeKey,
                new AstralAstrolabeItem(new Item.Properties().setId(astrolabeKey).stacksTo(1))
        );

        ResourceKey<Item> wandKey = ResourceKey.create(Registries.ITEM, WAND_ID);
        ELEMENTAL_WAND_ITEM = Registry.register(
                BuiltInRegistries.ITEM,
                wandKey,
                new ElementalWandItem(new Item.Properties().setId(wandKey).stacksTo(1))
        );

        ASTRAL_TABLE_BE = Registry.register(
                BuiltInRegistries.BLOCK_ENTITY_TYPE,
                TABLE_ID,
                FabricBlockEntityTypeBuilder.create(AstralTableBlockEntity::new, ASTRAL_TABLE_BLOCK).build()
        );

        ASTRAL_TAB = Registry.register(
                BuiltInRegistries.CREATIVE_MODE_TAB,
                TAB_ID,
                FabricCreativeModeTab.builder()
                        .title(Component.translatable("itemGroup.sr_mc.astral"))
                        .icon(() -> new ItemStack(ASTRAL_ASTROLABE_ITEM))
                        .displayItems((params, out) -> {
                            out.accept(ASTRAL_TABLE_ITEM);
                            out.accept(ASTRAL_ASTROLABE_ITEM);
                            out.accept(ELEMENTAL_WAND_ITEM);
                        })
                        .build()
        );

        PayloadTypeRegistry.clientboundPlay().register(OpenSandboxPayload.TYPE, OpenSandboxPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(SyncTableStatePayload.TYPE, SyncTableStatePayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(SyncTableStatePayload.TYPE, (payload, ctx) -> {
            ServerPlayer player = ctx.player();
            BlockPos pos = payload.pos();
            String encoded = payload.encodedState();
            if (!AstralWorldState.isValidEncoded(encoded)) {
                return;
            }
            ctx.server().execute(() -> {
                ServerLevel level = player.level();
                if (!level.isLoaded(pos)) {
                    return;
                }
                if (player.distanceToSqr(Vec3.atCenterOf(pos)) > 64.0) {
                    return;
                }
                BlockEntity be = level.getBlockEntity(pos);
                if (be instanceof AstralTableBlockEntity tableBe) {
                    AstralWorldState prev = tableBe.getWorldState().copy();
                    AstralWorldState next = AstralWorldState.decode(encoded);
                    long nowMs = System.currentTimeMillis();
                    long effectiveLastMs = Math.max(
                            tableBe.getLastRewardMs(),
                            WorldLinkHelper.getPlayerLastRewardMs(player.getUUID())
                    );
                    AstralWorldBridge.SyncDeltaReward reward = AstralWorldBridge.evaluateSyncReward(prev, next, nowMs, effectiveLastMs);
                    if (reward.valid) {
                        next.setClearedNodes(Math.max(prev.getClearedNodes(), Math.min(next.getClearedNodes(),
                                prev.getClearedNodes() + AstralWorldBridge.MAX_NODE_DELTA_PER_SYNC)));
                        next.setTrialStars(Math.max(prev.getTrialStars(), Math.min(next.getTrialStars(),
                                prev.getTrialStars() + AstralWorldBridge.MAX_STAR_DELTA_PER_SYNC)));
                        tableBe.setWorldState(next);
                        tableBe.setLastRewardMs(nowMs);
                        WorldLinkHelper.recordPlayerRewardMs(player.getUUID(), nowMs);
                        WorldLinkHelper.grantSyncReward(level, player, pos, reward);
                    } else {
                        next.setClearedNodes(prev.getClearedNodes());
                        next.setTrialStars(prev.getTrialStars());
                        tableBe.setWorldState(next);
                    }
                }
            });
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(Commands.literal("sr")
                        .executes(c -> openFromCommand(c.getSource().getPlayer(), 0, 0))
                        .then(Commands.literal("sandbox").executes(c -> openFromCommand(c.getSource().getPlayer(), 2, 0)))
                        .then(Commands.literal("codex").executes(c -> openFromCommand(c.getSource().getPlayer(), 3, 0)))
                        .then(Commands.literal("trials").executes(c -> openFromCommand(c.getSource().getPlayer(), 3, 1)))
                        .then(Commands.literal("scan").executes(c -> openScanCommand(c.getSource().getPlayer())))
                )
        );
    }

    private static int openFromCommand(ServerPlayer player, int mode, int stage) {
        if (player == null) {
            return 0;
        }
        AstralWorldState state = new AstralWorldState();
        state.setMode(mode);
        state.setStage(stage);
        ServerPlayNetworking.send(player, new OpenSandboxPayload(false, BlockPos.ZERO, mode, state.encode()));
        return 1;
    }

    private static int openScanCommand(ServerPlayer player) {
        if (player == null) {
            return 0;
        }
        ServerLevel level = player.level();
        BlockPos pos = player.blockPosition();
        int biomeId = WorldLinkHelper.scanBiomeId(level, pos);
        AstralWorldState state = new AstralWorldState();
        state.applyMcBiome(biomeId);
        state.setMode(2);
        ServerPlayNetworking.send(player, new OpenSandboxPayload(false, BlockPos.ZERO, 2, state.encode()));
        WorldLinkHelper.notifyBiomeProjected(level, player, pos, biomeId, true);
        return 1;
    }
}
