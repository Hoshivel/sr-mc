package com.hoshivel.srmc.forge116;

import com.hoshivel.srmc.core.AstralWorldState;
import net.minecraft.block.BlockState;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SUpdateTileEntityPacket;
import net.minecraft.tileentity.TileEntity;

/**
 * Stores and synchronizes the miniature AstralWorldState displayed floating above the table.
 */
public class AstralTableTileEntity extends TileEntity {
    private static final String TAG_STATE = "AstralState";
    private static final String TAG_LAST_REWARD = "LastRewardMs";

    private AstralWorldState worldState = new AstralWorldState();
    private long lastRewardMs = 0L;

    public AstralTableTileEntity() {
        super(SrMcMod.ASTRAL_TABLE_TE.get());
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
            BlockState state = getBlockState();
            this.level.sendBlockUpdated(this.worldPosition, state, state, 3);
        }
    }

    @Override
    public CompoundNBT save(CompoundNBT tag) {
        super.save(tag);
        tag.putString(TAG_STATE, worldState.encode());
        tag.putLong(TAG_LAST_REWARD, lastRewardMs);
        return tag;
    }

    @Override
    public void load(BlockState state, CompoundNBT tag) {
        super.load(state, tag);
        if (tag.contains(TAG_STATE)) {
            String raw = tag.getString(TAG_STATE);
            if (AstralWorldState.isValidEncoded(raw)) {
                this.worldState = AstralWorldState.decode(raw);
            }
        }
        if (tag.contains(TAG_LAST_REWARD)) {
            this.lastRewardMs = Math.max(0L, tag.getLong(TAG_LAST_REWARD));
        }
    }

    @Override
    public CompoundNBT getUpdateTag() {
        CompoundNBT tag = super.getUpdateTag();
        tag.putString(TAG_STATE, worldState.encode());
        tag.putLong(TAG_LAST_REWARD, lastRewardMs);
        return tag;
    }

    @Override
    public void handleUpdateTag(BlockState state, CompoundNBT tag) {
        load(state, tag);
    }

    @Override
    public SUpdateTileEntityPacket getUpdatePacket() {
        return new SUpdateTileEntityPacket(this.worldPosition, 1, getUpdateTag());
    }

    @Override
    public void onDataPacket(NetworkManager net, SUpdateTileEntityPacket pkt) {
        if (this.level != null && pkt.getTag() != null) {
            handleUpdateTag(getBlockState(), pkt.getTag());
        }
    }
}
