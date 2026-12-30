package com.hoshivel.srmc.neoforge26;

import com.hoshivel.srmc.core.AstralWorldState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Stores and synchronizes the miniature AstralWorldState displayed floating above the table.
 */
public class AstralTableBlockEntity extends BlockEntity {
    private static final String TAG_STATE = "AstralState";
    private AstralWorldState worldState = new AstralWorldState();

    public AstralTableBlockEntity(BlockPos pos, BlockState state) {
        super(SrMcMod.ASTRAL_TABLE_BE.get(), pos, state);
    }

    public AstralWorldState getWorldState() {
        return worldState;
    }

    public void setEncodedState(String encoded) {
        if (!AstralWorldState.isValidEncoded(encoded)) {
            return;
        }
        this.worldState = AstralWorldState.decode(encoded);
        setChanged();
        if (this.level != null && !this.level.isClientSide()) {
            this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public void cyclePreset() {
        int next = (worldState.getPresetIndex() + 1) % AstralWorldState.PRESET_NAMES.length;
        worldState.applyPreset(next);
        setChanged();
        if (this.level != null && !this.level.isClientSide()) {
            this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putString(TAG_STATE, worldState.encode());
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        String raw = input.getStringOr(TAG_STATE, "");
        if (AstralWorldState.isValidEncoded(raw)) {
            this.worldState = AstralWorldState.decode(raw);
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
