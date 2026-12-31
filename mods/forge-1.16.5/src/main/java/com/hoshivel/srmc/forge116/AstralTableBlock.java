package com.hoshivel.srmc.forge116;

import com.hoshivel.srmc.core.AstralWorldState;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.fml.network.PacketDistributor;

import javax.annotation.Nullable;

/**
 * Placeable Astral Sandbox Table that projects a live 3D holographic island above its obsidian surface.
 */
public class AstralTableBlock extends Block {
    public AstralTableBlock(AbstractBlock.Properties properties) {
        super(properties);
    }

    @Override
    public boolean hasTileEntity(BlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(BlockState state, IBlockReader world) {
        return new AstralTableTileEntity();
    }

    @Override
    public void setPlacedBy(World world, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(world, pos, state, placer, stack);
        if (!world.isClientSide) {
            TileEntity te = world.getBlockEntity(pos);
            if (te instanceof AstralTableTileEntity) {
                AstralTableTileEntity tableTe = (AstralTableTileEntity) te;
                int biomeId = WorldLinkHelper.scanBiomeId(world, pos);
                tableTe.projectBiome(biomeId);
                if (world instanceof ServerWorld) {
                    WorldLinkHelper.emitBiomeProjectEffects((ServerWorld) world, pos);
                }
                if (placer instanceof ServerPlayerEntity) {
                    WorldLinkHelper.notifyBiomeProjected((ServerPlayerEntity) placer, biomeId);
                }
            }
        }
    }

    @Override
    public ActionResultType use(BlockState state, World world, BlockPos pos, PlayerEntity player,
                                Hand hand, BlockRayTraceResult hit) {
        ItemStack stack = player.getItemInHand(hand);
        if (!world.isClientSide && player instanceof ServerPlayerEntity) {
            ServerPlayerEntity serverPlayer = (ServerPlayerEntity) player;
            TileEntity te = world.getBlockEntity(pos);
            if (te instanceof AstralTableTileEntity) {
                AstralTableTileEntity tableTe = (AstralTableTileEntity) te;
                if (stack.getItem() instanceof ElementalWandItem) {
                    if (player.isShiftKeyDown()) {
                        AstralWorldState openState = tableTe.getWorldState().copy();
                        openState.setMode(3);
                        openState.setStage(1);
                        SrMcMod.CHANNEL.send(
                                PacketDistributor.PLAYER.with(() -> serverPlayer),
                                new OpenSandboxPacket(true, pos, 3, openState.encode())
                        );
                    } else {
                        tableTe.cyclePreset();
                    }
                } else {
                    SrMcMod.CHANNEL.send(
                            PacketDistributor.PLAYER.with(() -> serverPlayer),
                            new OpenSandboxPacket(true, pos, tableTe.getWorldState().getMode(), tableTe.getWorldState().encode())
                    );
                }
            }
        }
        return ActionResultType.sidedSuccess(world.isClientSide);
    }
}
