package com.hoshivel.srmc.fabric121;

import com.hoshivel.srmc.core.AstralWorldState;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Miracle stylus that cycles table holograms on block-use or launches God Sandbox / Codex in hand.
 */
public class ElementalWandItem extends Item {
    public ElementalWandItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            int mode = player.isShiftKeyDown() ? 3 : 2;
            AstralWorldState state = new AstralWorldState();
            state.setMode(mode);
            ServerPlayNetworking.send(serverPlayer, new OpenSandboxPayload(false, BlockPos.ZERO, mode, state.encode()));
        }
        return InteractionResultHolder.success(stack);
    }
}
