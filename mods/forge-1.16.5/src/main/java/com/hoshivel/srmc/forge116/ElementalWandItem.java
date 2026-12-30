package com.hoshivel.srmc.forge116;

import com.hoshivel.srmc.core.AstralWorldState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.network.PacketDistributor;

/**
 * Miracle stylus that cycles table holograms on block-use or launches God Sandbox / Codex in hand.
 */
public class ElementalWandItem extends Item {
    public ElementalWandItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public ActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!world.isClientSide && player instanceof ServerPlayerEntity) {
            ServerPlayerEntity serverPlayer = (ServerPlayerEntity) player;
            int mode = player.isShiftKeyDown() ? 3 : 2;
            AstralWorldState state = new AstralWorldState();
            state.setMode(mode);
            SrMcMod.CHANNEL.send(
                    PacketDistributor.PLAYER.with(() -> serverPlayer),
                    new OpenSandboxPacket(false, BlockPos.ZERO, mode, state.encode())
            );
        }
        return ActionResult.sidedSuccess(stack, world.isClientSide);
    }
}
