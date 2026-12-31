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
 * Pocket celestial astrolabe that opens the full 2.5D Astral Sandbox anywhere
 * or re-projects the surrounding Minecraft biome onto a placed Astral Table when sneaking.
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
                if (!level.isClientSide && player instanceof ServerPlayer serverPlayer && level instanceof ServerLevel serverLevel) {
                    int biomeId = WorldLinkHelper.scanBiomeId(serverLevel, pos);
                    tableBe.projectBiome(biomeId);
                    WorldLinkHelper.emitBiomeProjectEffects(serverLevel, pos);
                    WorldLinkHelper.notifyBiomeProjected(serverPlayer, biomeId);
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
            SrNetwork.sendOpenSandbox(serverPlayer, false, BlockPos.ZERO, 0, state.encode());
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.sr_mc.astrolabe"));
    }
}
