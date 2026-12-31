package com.hoshivel.srmc.forge120;

import com.hoshivel.srmc.core.AstralWorldBridge;
import com.hoshivel.srmc.core.AstralWorldState;
import com.hoshivel.srmc.core.SrConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * SimpleChannel network protocol for Forge 1.20.1 with strict server-side validation
 * and anti-exploit progression rewards.
 */
public final class SrNetwork {
    private static final String PROTOCOL_VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(SrConstants.MOD_ID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    private static boolean registered = false;

    private SrNetwork() {
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;
        int id = 0;
        CHANNEL.registerMessage(
                id++,
                OpenSandboxPacket.class,
                OpenSandboxPacket::encode,
                OpenSandboxPacket::decode,
                OpenSandboxPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT)
        );
        CHANNEL.registerMessage(
                id,
                SyncTableStatePacket.class,
                SyncTableStatePacket::encode,
                SyncTableStatePacket::decode,
                SyncTableStatePacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER)
        );
    }

    public static void sendOpenSandbox(ServerPlayer player, boolean hasTable, BlockPos pos, int mode, String encoded) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new OpenSandboxPacket(hasTable, pos, mode, encoded));
    }

    public static void sendSyncTableState(BlockPos pos, String encoded) {
        CHANNEL.sendToServer(new SyncTableStatePacket(pos, encoded));
    }

    public static final class OpenSandboxPacket {
        public final boolean hasTable;
        public final BlockPos pos;
        public final int mode;
        public final String encodedState;

        public OpenSandboxPacket(boolean hasTable, BlockPos pos, int mode, String encodedState) {
            this.hasTable = hasTable;
            this.pos = pos;
            this.mode = mode;
            this.encodedState = encodedState;
        }

        public static void encode(OpenSandboxPacket pkt, FriendlyByteBuf buf) {
            buf.writeBoolean(pkt.hasTable);
            buf.writeBlockPos(pkt.pos);
            buf.writeVarInt(pkt.mode);
            buf.writeUtf(pkt.encodedState, SrConstants.MAX_STATE_LENGTH);
        }

        public static OpenSandboxPacket decode(FriendlyByteBuf buf) {
            boolean hasTable = buf.readBoolean();
            BlockPos pos = buf.readBlockPos();
            int mode = buf.readVarInt();
            String encoded = buf.readUtf(SrConstants.MAX_STATE_LENGTH);
            return new OpenSandboxPacket(hasTable, pos, mode, encoded);
        }

        public static void handle(OpenSandboxPacket pkt, Supplier<NetworkEvent.Context> ctxSupplier) {
            NetworkEvent.Context ctx = ctxSupplier.get();
            ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                    ClientPacketHandlers.handleOpenSandbox(pkt.hasTable, pkt.pos, pkt.mode, pkt.encodedState)
            ));
            ctx.setPacketHandled(true);
        }
    }

    public static final class SyncTableStatePacket {
        public final BlockPos pos;
        public final String encodedState;

        public SyncTableStatePacket(BlockPos pos, String encodedState) {
            this.pos = pos;
            this.encodedState = encodedState;
        }

        public static void encode(SyncTableStatePacket pkt, FriendlyByteBuf buf) {
            buf.writeBlockPos(pkt.pos);
            buf.writeUtf(pkt.encodedState, SrConstants.MAX_STATE_LENGTH);
        }

        public static SyncTableStatePacket decode(FriendlyByteBuf buf) {
            BlockPos pos = buf.readBlockPos();
            String encoded = buf.readUtf(SrConstants.MAX_STATE_LENGTH);
            return new SyncTableStatePacket(pos, encoded);
        }

        public static void handle(SyncTableStatePacket pkt, Supplier<NetworkEvent.Context> ctxSupplier) {
            NetworkEvent.Context ctx = ctxSupplier.get();
            if (!AstralWorldState.isValidEncoded(pkt.encodedState)) {
                ctx.setPacketHandled(true);
                return;
            }
            ctx.enqueueWork(() -> {
                ServerPlayer player = ctx.getSender();
                if (player == null) {
                    return;
                }
                ServerLevel level = player.serverLevel();
                if (!level.isLoaded(pkt.pos)) {
                    return;
                }
                if (player.distanceToSqr(Vec3.atCenterOf(pkt.pos)) > 64.0) {
                    return;
                }
                BlockEntity be = level.getBlockEntity(pkt.pos);
                if (be instanceof AstralTableBlockEntity tableBe) {
                    AstralWorldState prev = tableBe.getWorldState().copy();
                    AstralWorldState next = AstralWorldState.decode(pkt.encodedState);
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
                        WorldLinkHelper.grantSyncReward(level, pkt.pos, player, reward);
                    } else {
                        next.setClearedNodes(prev.getClearedNodes());
                        next.setTrialStars(prev.getTrialStars());
                        tableBe.setWorldState(next);
                    }
                }
            });
            ctx.setPacketHandled(true);
        }
    }
}
