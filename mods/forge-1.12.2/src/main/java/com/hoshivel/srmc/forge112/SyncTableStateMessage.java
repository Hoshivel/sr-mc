package com.hoshivel.srmc.forge112;

import com.hoshivel.srmc.core.AstralWorldBridge;
import com.hoshivel.srmc.core.AstralWorldState;
import com.hoshivel.srmc.core.SrConstants;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * C2S message syncing edits from the Astral Sandbox Screen back to a placed table
 * with anti-exploit server validation and progression rewards.
 */
public class SyncTableStateMessage implements IMessage {
    public BlockPos pos;
    public String encodedState;

    public SyncTableStateMessage() {
        this.pos = BlockPos.ORIGIN;
        this.encodedState = "";
    }

    public SyncTableStateMessage(BlockPos pos, String encodedState) {
        this.pos = pos != null ? pos : BlockPos.ORIGIN;
        this.encodedState = encodedState != null ? encodedState : "";
    }

    static String readBoundedUtf8(ByteBuf buf, int maxChars) {
        if (buf.readableBytes() < 1) {
            return "";
        }
        int byteLen = ByteBufUtils.readVarInt(buf, 5);
        if (byteLen < 0 || byteLen > maxChars * 4 || byteLen > buf.readableBytes()) {
            buf.skipBytes(buf.readableBytes());
            return "";
        }
        byte[] data = new byte[byteLen];
        buf.readBytes(data);
        String decoded = new String(data, StandardCharsets.UTF_8);
        return decoded.length() <= maxChars ? decoded : "";
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        int x = buf.readInt();
        int y = buf.readInt();
        int z = buf.readInt();
        this.pos = new BlockPos(x, y, z);
        this.encodedState = readBoundedUtf8(buf, SrConstants.MAX_STATE_LENGTH);
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(this.pos.getX());
        buf.writeInt(this.pos.getY());
        buf.writeInt(this.pos.getZ());
        ByteBufUtils.writeUTF8String(buf, this.encodedState);
    }

    public static class Handler implements IMessageHandler<SyncTableStateMessage, IMessage> {
        @Override
        public IMessage onMessage(final SyncTableStateMessage msg, MessageContext ctx) {
            final EntityPlayerMP player = ctx.getServerHandler().player;
            if (player == null || !AstralWorldState.isValidEncoded(msg.encodedState)) {
                return null;
            }
            final MinecraftServer server = player.getServer();
            if (server == null) {
                return null;
            }
            server.addScheduledTask(new Runnable() {
                @Override
                public void run() {
                    WorldServer world = player.getServerWorld();
                    if (world == null || !world.isBlockLoaded(msg.pos)) {
                        return;
                    }
                    double distSq = player.getDistanceSq(
                            msg.pos.getX() + 0.5,
                            msg.pos.getY() + 0.5,
                            msg.pos.getZ() + 0.5
                    );
                    if (distSq > 64.0) {
                        return;
                    }
                    TileEntity te = world.getTileEntity(msg.pos);
                    if (te instanceof AstralTableTileEntity) {
                        AstralTableTileEntity tableTe = (AstralTableTileEntity) te;
                        AstralWorldState prev = tableTe.getWorldState().copy();
                        AstralWorldState next = AstralWorldState.decode(msg.encodedState);
                        long nowMs = System.currentTimeMillis();
                        UUID playerUuid = player.getUniqueID();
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
                }
            });
            return null;
        }
    }
}
