package com.hoshivel.srmc.forge1710;

import com.hoshivel.srmc.core.AstralWorldBridge;
import com.hoshivel.srmc.core.AstralWorldState;
import com.hoshivel.srmc.core.SrConstants;
import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * C2S message syncing edits from the Astral Sandbox Screen back to a placed table
 * with anti-exploit server validation and progression rewards.
 */
public class SyncTableStateMessage implements IMessage {
    public int x;
    public int y;
    public int z;
    public String encodedState;

    public SyncTableStateMessage() {
        this.encodedState = "";
    }

    public SyncTableStateMessage(int x, int y, int z, String encodedState) {
        this.x = x;
        this.y = y;
        this.z = z;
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
        this.x = buf.readInt();
        this.y = buf.readInt();
        this.z = buf.readInt();
        this.encodedState = readBoundedUtf8(buf, SrConstants.MAX_STATE_LENGTH);
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(this.x);
        buf.writeInt(this.y);
        buf.writeInt(this.z);
        ByteBufUtils.writeUTF8String(buf, this.encodedState);
    }

    public static class Handler implements IMessageHandler<SyncTableStateMessage, IMessage> {
        @Override
        public IMessage onMessage(final SyncTableStateMessage msg, MessageContext ctx) {
            final EntityPlayerMP player = ctx.getServerHandler().playerEntity;
            if (player == null || !AstralWorldState.isValidEncoded(msg.encodedState)) {
                return null;
            }
            if (SrMcMod.PENDING_SERVER_TASKS.size() >= 256) {
                return null;
            }
            SrMcMod.PENDING_SERVER_TASKS.add(new Runnable() {
                @Override
                public void run() {
                    World world = player.worldObj;
                    if (world == null || !world.blockExists(msg.x, msg.y, msg.z)) {
                        return;
                    }
                    double distSq = player.getDistanceSq(msg.x + 0.5, msg.y + 0.5, msg.z + 0.5);
                    if (distSq > 64.0) {
                        return;
                    }
                    TileEntity te = world.getTileEntity(msg.x, msg.y, msg.z);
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
                            WorldLinkHelper.grantSyncReward(world, msg.x, msg.y, msg.z, player, reward);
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
