package com.hoshivel.srmc.forge112;

import com.hoshivel.srmc.core.AstralWorldState;
import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;

/**
 * Stores and synchronizes the miniature AstralWorldState displayed floating above the table.
 */
public class AstralTableTileEntity extends TileEntity {
    private static final String TAG_STATE = "AstralState";
    private static final String TAG_LAST_REWARD = "LastRewardMs";

    private AstralWorldState worldState = new AstralWorldState();
    private long lastRewardMs = 0L;

    public AstralWorldState getWorldState() {
        return worldState;
    }

    public long getLastRewardMs() {
        return lastRewardMs;
    }

    public void setLastRewardMs(long lastRewardMs) {
        this.lastRewardMs = Math.max(0L, lastRewardMs);
        markDirty();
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
        markDirty();
        if (this.world != null && !this.world.isRemote) {
            IBlockState state = this.world.getBlockState(this.pos);
            this.world.notifyBlockUpdate(this.pos, state, state, 3);
        }
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound compound) {
        super.writeToNBT(compound);
        compound.setString(TAG_STATE, worldState.encode());
        compound.setLong(TAG_LAST_REWARD, lastRewardMs);
        return compound;
    }

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        super.readFromNBT(compound);
        if (compound.hasKey(TAG_STATE)) {
            String raw = compound.getString(TAG_STATE);
            if (AstralWorldState.isValidEncoded(raw)) {
                this.worldState = AstralWorldState.decode(raw);
            }
        }
        if (compound.hasKey(TAG_LAST_REWARD)) {
            this.lastRewardMs = Math.max(0L, compound.getLong(TAG_LAST_REWARD));
        }
    }

    @Override
    public NBTTagCompound getUpdateTag() {
        return writeToNBT(new NBTTagCompound());
    }

    @Override
    public void handleUpdateTag(NBTTagCompound tag) {
        readFromNBT(tag);
    }

    @Override
    public SPacketUpdateTileEntity getUpdatePacket() {
        return new SPacketUpdateTileEntity(this.pos, 1, getUpdateTag());
    }

    @Override
    public void onDataPacket(NetworkManager net, SPacketUpdateTileEntity pkt) {
        if (pkt != null && pkt.getNbtCompound() != null) {
            handleUpdateTag(pkt.getNbtCompound());
        }
    }
}
