package com.hoshivel.srmc.fabric120;

import com.hoshivel.srmc.core.AstralWorldBridge;
import com.hoshivel.srmc.core.AstralWorldState;
import com.hoshivel.srmc.core.SrConstants;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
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

import java.util.UUID;

/**
 * Common entrypoint for Shattered Realms: Astral Sandbox on Fabric 1.20.1.
 */
public class SrMcMod implements ModInitializer {
    public static final ResourceLocation TABLE_ID = new ResourceLocation(SrConstants.MOD_ID, "astral_sandbox_table");
    public static final ResourceLocation ASTROLABE_ID = new ResourceLocation(SrConstants.MOD_ID, "astral_astrolabe");
    public static final ResourceLocation WAND_ID = new ResourceLocation(SrConstants.MOD_ID, "elemental_wand");
    public static final ResourceLocation TAB_ID = new ResourceLocation(SrConstants.MOD_ID, "astral");

    public static final ResourceLocation OPEN_SANDBOX_PACKET = new ResourceLocation(SrConstants.MOD_ID, "open_sandbox");
    public static final ResourceLocation SYNC_TABLE_PACKET = new ResourceLocation(SrConstants.MOD_ID, "sync_table_state");

    public static Block ASTRAL_TABLE_BLOCK;
    public static Item ASTRAL_TABLE_ITEM;
    public static Item ASTRAL_ASTROLABE_ITEM;
    public static Item ELEMENTAL_WAND_ITEM;
    public static BlockEntityType<AstralTableBlockEntity> ASTRAL_TABLE_BE;
    public static CreativeModeTab ASTRAL_TAB;

    @Override
    public void onInitialize() {
        ASTRAL_TABLE_BLOCK = Registry.register(
                BuiltInRegistries.BLOCK,
                TABLE_ID,
                new AstralTableBlock(BlockBehaviour.Properties.of()
                        .strength(2.5f, 6.0f)
                        .noOcclusion()
                        .lightLevel(s -> 10))
        );

        ASTRAL_TABLE_ITEM = Registry.register(
                BuiltInRegistries.ITEM,
                TABLE_ID,
                new BlockItem(ASTRAL_TABLE_BLOCK, new Item.Properties())
        );

        ASTRAL_ASTROLABE_ITEM = Registry.register(
                BuiltInRegistries.ITEM,
                ASTROLABE_ID,
                new AstralAstrolabeItem(new Item.Properties().stacksTo(1))
        );

        ELEMENTAL_WAND_ITEM = Registry.register(
                BuiltInRegistries.ITEM,
                WAND_ID,
                new ElementalWandItem(new Item.Properties().stacksTo(1))
        );

        ASTRAL_TABLE_BE = Registry.register(
                BuiltInRegistries.BLOCK_ENTITY_TYPE,
                TABLE_ID,
                FabricBlockEntityTypeBuilder.create(AstralTableBlockEntity::new, ASTRAL_TABLE_BLOCK).build()
        );

        ASTRAL_TAB = Registry.register(
                BuiltInRegistries.CREATIVE_MODE_TAB,
                TAB_ID,
                FabricItemGroup.builder()
                        .title(Component.translatable("itemGroup.sr_mc.astral"))
                        .icon(() -> new ItemStack(ASTRAL_ASTROLABE_ITEM))
                        .displayItems((params, out) -> {
                            out.accept(ASTRAL_TABLE_ITEM);
                            out.accept(ASTRAL_ASTROLABE_ITEM);
                            out.accept(ELEMENTAL_WAND_ITEM);
                        })
                        .build()
        );

        ServerPlayNetworking.registerGlobalReceiver(SYNC_TABLE_PACKET, (server, player, handler, buf, responseSender) -> {
            BlockPos pos = buf.readBlockPos();
            String encoded = buf.readUtf(SrConstants.MAX_STATE_LENGTH);
            if (!AstralWorldState.isValidEncoded(encoded)) {
                return;
            }
            server.execute(() -> {
                ServerLevel level = player.serverLevel();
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
                    UUID playerUuid = player.getUUID();
                    long effectiveLastMs = Math.max(
                            tableBe.getLastRewardMs(),
                            WorldLinkHelper.getPlayerLastRewardMs(playerUuid)
                    );
                    AstralWorldBridge.SyncDeltaReward reward = AstralWorldBridge.evaluateSyncReward(
                            prev, next, nowMs, effectiveLastMs
                    );
                    if (reward.valid) {
                        next.setClearedNodes(Math.max(
                                prev.getClearedNodes(),
                                Math.min(next.getClearedNodes(), prev.getClearedNodes() + AstralWorldBridge.MAX_NODE_DELTA_PER_SYNC)
                        ));
                        next.setTrialStars(Math.max(
                                prev.getTrialStars(),
                                Math.min(next.getTrialStars(), prev.getTrialStars() + AstralWorldBridge.MAX_STAR_DELTA_PER_SYNC)
                        ));
                        tableBe.setWorldState(next);
                        tableBe.setLastRewardMs(nowMs);
                        WorldLinkHelper.recordPlayerRewardMs(playerUuid, nowMs);
                        WorldLinkHelper.grantSyncReward(level, pos, player, reward);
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
                        .then(Commands.literal("scan").executes(c -> scanFromCommand(c.getSource().getPlayer())))
                )
        );
    }

    public static void sendOpenSandbox(ServerPlayer player, boolean hasTable, BlockPos pos, int mode, String encoded) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        buf.writeBoolean(hasTable);
        buf.writeBlockPos(pos);
        buf.writeVarInt(mode);
        buf.writeUtf(encoded, SrConstants.MAX_STATE_LENGTH);
        ServerPlayNetworking.send(player, OPEN_SANDBOX_PACKET, buf);
    }

    private static int openFromCommand(ServerPlayer player, int mode, int stage) {
        if (player == null) {
            return 0;
        }
        AstralWorldState state = new AstralWorldState();
        state.setMode(mode);
        state.setStage(stage);
        sendOpenSandbox(player, false, BlockPos.ZERO, mode, state.encode());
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
        sendOpenSandbox(player, false, BlockPos.ZERO, 2, state.encode());
        WorldLinkHelper.notifyScanOpened(player, biomeId);
        return 1;
    }
}
