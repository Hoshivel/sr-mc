package com.hoshivel.srmc.neoforge121;

import com.hoshivel.srmc.core.SrConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * S2C payload instructing the client to open the custom 2.5D Astral Sandbox UI.
 */
public record OpenSandboxPayload(boolean hasTable, BlockPos pos, int initialMode, String encodedState) implements CustomPacketPayload {
    public static final Type<OpenSandboxPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(SrConstants.MOD_ID, "open_sandbox")
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenSandboxPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, OpenSandboxPayload::hasTable,
            BlockPos.STREAM_CODEC, OpenSandboxPayload::pos,
            ByteBufCodecs.VAR_INT, OpenSandboxPayload::initialMode,
            ByteBufCodecs.stringUtf8(SrConstants.MAX_STATE_LENGTH), OpenSandboxPayload::encodedState,
            OpenSandboxPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
