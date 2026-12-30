package com.hoshivel.srmc.forge112;

import com.hoshivel.srmc.core.SrConstants;
import io.netty.buffer.ByteBuf;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/**
 * S2C message instructing the client to open the Astral Sandbox Screen.
 */
public class OpenSandboxMessage implements IMessage {
    public boolean hasTable;
    public BlockPos pos;
    public int mode;
    public String encodedState;

    public OpenSandboxMessage() {
        this.pos = BlockPos.ORIGIN;
        this.encodedState = "";
    }

    public OpenSandboxMessage(boolean hasTable, BlockPos pos, int mode, String encodedState) {
        this.hasTable = hasTable;
        this.pos = pos != null ? pos : BlockPos.ORIGIN;
        this.mode = mode;
        this.encodedState = encodedState != null ? encodedState : "";
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.hasTable = buf.readBoolean();
        int x = buf.readInt();
        int y = buf.readInt();
        int z = buf.readInt();
        this.pos = new BlockPos(x, y, z);
        this.mode = buf.readInt();
        this.encodedState = SyncTableStateMessage.readBoundedUtf8(buf, SrConstants.MAX_STATE_LENGTH);
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeBoolean(this.hasTable);
        buf.writeInt(this.pos.getX());
        buf.writeInt(this.pos.getY());
        buf.writeInt(this.pos.getZ());
        buf.writeInt(this.mode);
        ByteBufUtils.writeUTF8String(buf, this.encodedState);
    }

    public static class Handler implements IMessageHandler<OpenSandboxMessage, IMessage> {
        @Override
        public IMessage onMessage(OpenSandboxMessage msg, MessageContext ctx) {
            SrMcMod.proxy.openSandbox(msg.hasTable, msg.pos, msg.mode, msg.encodedState);
            return null;
        }
    }
}
