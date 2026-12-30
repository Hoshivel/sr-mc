package com.hoshivel.srmc.forge116;

import com.hoshivel.srmc.core.SrConstants;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * S2C packet instructing the client to open the Astral Sandbox Screen.
 */
public class OpenSandboxPacket {
    public final boolean hasTable;
    public final BlockPos pos;
    public final int mode;
    public final String encodedState;

    public OpenSandboxPacket(boolean hasTable, BlockPos pos, int mode, String encodedState) {
        this.hasTable = hasTable;
        this.pos = pos != null ? pos : BlockPos.ZERO;
        this.mode = mode;
        this.encodedState = encodedState != null ? encodedState : "";
    }

    public static void encode(OpenSandboxPacket msg, PacketBuffer buf) {
        buf.writeBoolean(msg.hasTable);
        buf.writeBlockPos(msg.pos);
        buf.writeVarInt(msg.mode);
        buf.writeUtf(msg.encodedState, SrConstants.MAX_STATE_LENGTH);
    }

    public static OpenSandboxPacket decode(PacketBuffer buf) {
        boolean hasTable = buf.readBoolean();
        BlockPos pos = buf.readBlockPos();
        int mode = buf.readVarInt();
        String encoded = buf.readUtf(SrConstants.MAX_STATE_LENGTH);
        return new OpenSandboxPacket(hasTable, pos, mode, encoded);
    }

    public static void handle(OpenSandboxPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientSetup.openSandbox(msg)));
        ctx.setPacketHandled(true);
    }
}
