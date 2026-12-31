package com.hoshivel.srmc.neoforge26;

import com.hoshivel.srmc.core.AstralWorldState;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Placeable Astral Sandbox Table that projects a live 3D holographic island above its obsidian surface.
 */
public class AstralTableBlock extends Block implements EntityBlock {
    public AstralTableBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AstralTableBlockEntity(pos, state);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide() && level instanceof ServerLevel serverLevel) {
            BlockEntity be = serverLevel.getBlockEntity(pos);
            if (be instanceof AstralTableBlockEntity tableBe) {
                int biomeId = WorldLinkHelper.scanBiomeId(serverLevel, pos);
                tableBe.projectBiome(biomeId);
                ServerPlayer sp = placer instanceof ServerPlayer ? (ServerPlayer) placer : null;
                WorldLinkHelper.notifyBiomeProjected(serverLevel, sp, pos, biomeId, false);
            }
        }
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                          Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.getItem() instanceof ElementalWandItem) {
            if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
                BlockEntity be = level.getBlockEntity(pos);
                if (be instanceof AstralTableBlockEntity tableBe) {
                    if (player.isShiftKeyDown()) {
                        AstralWorldState copy = tableBe.getWorldState().copy();
                        copy.setMode(3);
                        copy.setStage(1);
                        PacketDistributor.sendToPlayer(
                                serverPlayer,
                                new OpenSandboxPayload(true, pos, 3, copy.encode())
                        );
                    } else {
                        tableBe.cyclePreset();
                    }
                }
            }
            return InteractionResult.SUCCESS;
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hit) {
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof AstralTableBlockEntity tableBe) {
                PacketDistributor.sendToPlayer(
                        serverPlayer,
                        new OpenSandboxPayload(true, pos, tableBe.getWorldState().getMode(), tableBe.getWorldState().encode())
                );
            }
        }
        return InteractionResult.SUCCESS;
    }
}
