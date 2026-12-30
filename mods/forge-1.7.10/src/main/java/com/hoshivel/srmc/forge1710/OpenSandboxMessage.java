package com.hoshivel.srmc.forge1710;

import com.hoshivel.srmc.core.SrConstants;
import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/**
 * S2C message instructing the client to open the Astral Sandbox Screen.
 */
public class OpenSandboxMessage implements IMessage {
    public boolean hasTable;
    public int x;
    public int y;
    public int z;
    public int mode;
    public String encodedState;

    public OpenSandboxMessage() {
        this.encodedState = "";
    }

    public OpenSandboxMessage(boolean hasTable, int x, int y, int z, int mode, String encodedState) {
        this.hasTable = hasTable;
        this.x = x;
        this.y = y;
        this.z = z;
        this.mode = mode;
        this.encodedState = encodedState != null ? encodedState : "";
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.hasTable = buf.readBoolean();
        this.x = buf.readInt();
        this.y = buf.readInt();
        this.z = buf.readInt();
        this.mode = buf.readInt();
        this.encodedState = SyncTableStateMessage.readBoundedUtf8(buf, SrConstants.MAX_STATE_LENGTH);
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeBoolean(this.hasTable);
        buf.writeInt(this.x);
        buf.writeInt(this.y);
        buf.writeInt(this.z);
        buf.writeInt(this.mode);
        ByteBufUtils.writeUTF8String(buf, this.encodedState);
    }

    public static class Handler implements IMessageHandler<OpenSandboxMessage, IMessage> {
        @Override
        public IMessage onMessage(OpenSandboxMessage msg, MessageContext ctx) {
            SrMcMod.proxy.openSandbox(msg.hasTable, msg.x, msg.y, msg.z, msg.mode, msg.encodedState);
            return null;
        }
    }
}
