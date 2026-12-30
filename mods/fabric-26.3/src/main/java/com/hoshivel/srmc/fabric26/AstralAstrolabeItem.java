package com.hoshivel.srmc.fabric26;

import com.hoshivel.srmc.core.AstralWorldState;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/**
 * Pocket celestial astrolabe that opens the full 2.5D Astral Sandbox anywhere.
 */
public class AstralAstrolabeItem extends Item {
    public AstralAstrolabeItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            AstralWorldState state = new AstralWorldState();
            ServerPlayNetworking.send(serverPlayer, new OpenSandboxPayload(false, BlockPos.ZERO, 0, state.encode()));
        }
        return InteractionResult.SUCCESS;
    }
}
