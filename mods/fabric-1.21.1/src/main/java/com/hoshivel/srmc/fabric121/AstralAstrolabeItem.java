package com.hoshivel.srmc.fabric121;

import com.hoshivel.srmc.core.AstralWorldState;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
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

/**
 * Pocket celestial astrolabe that opens the full 2.5D Astral Sandbox anywhere,
 * or re-projects the local biome onto an Astral Sandbox Table when sneak-used.
 */
public class AstralAstrolabeItem extends Item {
    public AstralAstrolabeItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        Player player = ctx.getPlayer();
        BlockPos pos = ctx.getClickedPos();
        if (player != null && player.isShiftKeyDown()) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof AstralTableBlockEntity tableBe) {
                if (!level.isClientSide && level instanceof ServerLevel serverLevel && player instanceof ServerPlayer sp) {
                    int biomeId = WorldLinkHelper.scanBiomeId(serverLevel, pos);
                    tableBe.projectBiome(biomeId);
                    WorldLinkHelper.notifyBiomeProjected(serverLevel, sp, pos, biomeId, false);
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            AstralWorldState state = new AstralWorldState();
            ServerPlayNetworking.send(serverPlayer, new OpenSandboxPayload(false, BlockPos.ZERO, 0, state.encode()));
        }
        return InteractionResultHolder.success(stack);
    }
}
