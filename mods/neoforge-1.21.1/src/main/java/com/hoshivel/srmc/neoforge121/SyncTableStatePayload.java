package com.hoshivel.srmc.neoforge121;

import com.hoshivel.srmc.core.SrConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * C2S payload syncing bounded SR1 state back to an Astral Sandbox Table block entity.
 */
public record SyncTableStatePayload(BlockPos pos, String encodedState) implements CustomPacketPayload {
    public static final Type<SyncTableStatePayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(SrConstants.MOD_ID, "sync_table_state")
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncTableStatePayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, SyncTableStatePayload::pos,
            ByteBufCodecs.stringUtf8(SrConstants.MAX_STATE_LENGTH), SyncTableStatePayload::encodedState,
            SyncTableStatePayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
