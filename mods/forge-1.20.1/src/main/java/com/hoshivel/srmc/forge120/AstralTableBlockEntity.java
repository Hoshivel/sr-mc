package com.hoshivel.srmc.forge120;

import com.hoshivel.srmc.core.AstralWorldState;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Stores and synchronizes the miniature AstralWorldState displayed floating above the table.
 */
public class AstralTableBlockEntity extends BlockEntity {
    private static final String TAG_STATE = "AstralState";
    private static final String TAG_LAST_REWARD = "LastRewardMs";

    private AstralWorldState worldState = new AstralWorldState();
    private long lastRewardMs = 0L;

    public AstralTableBlockEntity(BlockPos pos, BlockState state) {
        super(SrMcForgeMod.ASTRAL_TABLE_BE.get(), pos, state);
    }

    public AstralWorldState getWorldState() {
        return worldState;
    }

    public long getLastRewardMs() {
        return lastRewardMs;
    }

    public void setLastRewardMs(long lastRewardMs) {
        this.lastRewardMs = Math.max(0L, lastRewardMs);
        setChanged();
    }

    public void setWorldState(AstralWorldState state) {
        if (state == null) {
            return;
        }
        this.worldState = state.copy();
        syncToClients();
    }

    public void setEncodedState(String encoded) {
        if (!AstralWorldState.isValidEncoded(encoded)) {
            return;
        }
        this.worldState = AstralWorldState.decode(encoded);
        syncToClients();
    }

    public void projectBiome(int biomeId) {
        this.worldState.applyMcBiome(biomeId);
        syncToClients();
    }

    public void cyclePreset() {
        int next = (worldState.getPresetIndex() + 1) % AstralWorldState.PRESET_NAMES.length;
        worldState.applyPreset(next);
        syncToClients();
    }

    private void syncToClients() {
        setChanged();
        if (this.level != null && !this.level.isClientSide) {
            this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putString(TAG_STATE, worldState.encode());
        tag.putLong(TAG_LAST_REWARD, lastRewardMs);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        String raw = tag.getString(TAG_STATE);
        if (AstralWorldState.isValidEncoded(raw)) {
            this.worldState = AstralWorldState.decode(raw);
        }
        if (tag.contains(TAG_LAST_REWARD)) {
            this.lastRewardMs = Math.max(0L, tag.getLong(TAG_LAST_REWARD));
        }
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
