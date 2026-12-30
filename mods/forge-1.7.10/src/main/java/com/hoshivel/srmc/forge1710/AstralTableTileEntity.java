package com.hoshivel.srmc.forge1710;

import com.hoshivel.srmc.core.AstralWorldState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;

/**
 * Stores and synchronizes the miniature AstralWorldState displayed floating above the table.
 */
public class AstralTableTileEntity extends TileEntity {
    private static final String TAG_STATE = "AstralState";
    private AstralWorldState worldState = new AstralWorldState();

    public AstralWorldState getWorldState() {
        return worldState;
    }

    public void setEncodedState(String encoded) {
        if (!AstralWorldState.isValidEncoded(encoded)) {
            return;
        }
        this.worldState = AstralWorldState.decode(encoded);
        markDirty();
        if (this.worldObj != null && !this.worldObj.isRemote) {
            this.worldObj.markBlockForUpdate(this.xCoord, this.yCoord, this.zCoord);
        }
    }

    public void cyclePreset() {
        int next = (worldState.getPresetIndex() + 1) % AstralWorldState.PRESET_NAMES.length;
        worldState.applyPreset(next);
        markDirty();
        if (this.worldObj != null && !this.worldObj.isRemote) {
            this.worldObj.markBlockForUpdate(this.xCoord, this.yCoord, this.zCoord);
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound compound) {
        super.writeToNBT(compound);
        compound.setString(TAG_STATE, worldState.encode());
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
    }

    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound tag = new NBTTagCompound();
        writeToNBT(tag);
        return new S35PacketUpdateTileEntity(this.xCoord, this.yCoord, this.zCoord, 1, tag);
    }

    @Override
    public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity pkt) {
        if (pkt != null && pkt.func_148857_g() != null) {
            readFromNBT(pkt.func_148857_g());
        }
    }
}
