package com.hoshivel.srmc.forge116;

import com.hoshivel.srmc.core.AstralWorldBridge;
import com.hoshivel.srmc.core.AstralWorldState;
import com.hoshivel.srmc.core.SrConstants;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.network.PacketBuffer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.fml.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

/**
 * C2S packet syncing edits from the Astral Sandbox Screen back to a placed table
 * with anti-exploit server validation and progression rewards.
 */
public class SyncTableStatePacket {
    public final BlockPos pos;
    public final String encodedState;

    public SyncTableStatePacket(BlockPos pos, String encodedState) {
        this.pos = pos != null ? pos : BlockPos.ZERO;
        this.encodedState = encodedState != null ? encodedState : "";
    }

    public static void encode(SyncTableStatePacket msg, PacketBuffer buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeUtf(msg.encodedState, SrConstants.MAX_STATE_LENGTH);
    }

    public static SyncTableStatePacket decode(PacketBuffer buf) {
        BlockPos pos = buf.readBlockPos();
        String encoded = buf.readUtf(SrConstants.MAX_STATE_LENGTH);
        return new SyncTableStatePacket(pos, encoded);
    }

    public static void handle(SyncTableStatePacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayerEntity player = ctx.getSender();
            if (player == null || !AstralWorldState.isValidEncoded(msg.encodedState)) {
                return;
            }
            ServerWorld world = player.getLevel();
            if (!world.isLoaded(msg.pos)) {
                return;
            }
            if (player.distanceToSqr(Vector3d.atCenterOf(msg.pos)) > 64.0) {
                return;
            }
            TileEntity te = world.getBlockEntity(msg.pos);
            if (te instanceof AstralTableTileEntity) {
                AstralTableTileEntity tableTe = (AstralTableTileEntity) te;
                AstralWorldState prev = tableTe.getWorldState().copy();
                AstralWorldState next = AstralWorldState.decode(msg.encodedState);
                long nowMs = System.currentTimeMillis();
                UUID playerUuid = player.getUUID();
                long effectiveLastMs = Math.max(
                        tableTe.getLastRewardMs(),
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
                    tableTe.setWorldState(next);
                    tableTe.setLastRewardMs(nowMs);
                    WorldLinkHelper.recordPlayerRewardMs(playerUuid, nowMs);
                    WorldLinkHelper.grantSyncReward(world, msg.pos, player, reward);
                } else {
                    next.setClearedNodes(prev.getClearedNodes());
                    next.setTrialStars(prev.getTrialStars());
                    tableTe.setWorldState(next);
                }
            }
        });
        ctx.setPacketHandled(true);
    }
}
