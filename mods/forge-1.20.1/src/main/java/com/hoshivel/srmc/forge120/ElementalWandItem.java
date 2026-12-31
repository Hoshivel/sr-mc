package com.hoshivel.srmc.forge120;

import com.hoshivel.srmc.core.AstralWorldState;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Miracle stylus that cycles table holograms on block-use, opens Alchemy Trials on sneak-table,
 * emits non-griefing overworld pulses on sneak-block, or launches God Sandbox / Codex in hand.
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
            if (!player.isShiftKeyDown()) {
                return InteractionResult.PASS;
            }
            if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
                AstralWorldState openState = tableBe.getWorldState().copy();
                openState.setMode(3);
                openState.setStage(1);
                SrNetwork.sendOpenSandbox(serverPlayer, true, pos, 3, openState.encode());
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide && player instanceof ServerPlayer serverPlayer && level instanceof ServerLevel serverLevel) {
                WorldLinkHelper.triggerWandPulse(serverLevel, serverPlayer, ctx.getItemInHand(), pos);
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
            SrNetwork.sendOpenSandbox(serverPlayer, false, BlockPos.ZERO, mode, state.encode());
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.sr_mc.wand"));
    }
}
