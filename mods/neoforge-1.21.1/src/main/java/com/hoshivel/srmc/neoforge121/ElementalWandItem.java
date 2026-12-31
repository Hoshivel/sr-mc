package com.hoshivel.srmc.neoforge121;

import com.hoshivel.srmc.core.AstralWorldState;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Miracle stylus that cycles table holograms on block-use, triggers Alchemy Trials or
 * non-griefing elemental pulses when sneaking, or launches God Sandbox / Codex in hand.
 */
public class ElementalWandItem extends Item {
    public ElementalWandItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        Player player = ctx.getPlayer();
        BlockPos pos = ctx.getClickedPos();
        if (player == null) {
            return InteractionResult.PASS;
        }
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof AstralTableBlockEntity tableBe) {
            if (player.isShiftKeyDown()) {
                if (!level.isClientSide && player instanceof ServerPlayer sp) {
                    AstralWorldState copy = tableBe.getWorldState().copy();
                    copy.setMode(3);
                    copy.setStage(1);
                    PacketDistributor.sendToPlayer(sp, new OpenSandboxPayload(true, pos, 3, copy.encode()));
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
            return InteractionResult.PASS;
        }
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide && level instanceof ServerLevel serverLevel && player instanceof ServerPlayer sp) {
                WorldLinkHelper.triggerWandPulse(serverLevel, sp, ctx.getItemInHand(), pos);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            int mode = player.isShiftKeyDown() ? 3 : 2;
            AstralWorldState state = new AstralWorldState();
            state.setMode(mode);
            PacketDistributor.sendToPlayer(serverPlayer, new OpenSandboxPayload(false, BlockPos.ZERO, mode, state.encode()));
        }
        return InteractionResultHolder.success(stack);
    }
}
