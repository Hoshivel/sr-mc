package com.hoshivel.srmc.forge116;

import com.hoshivel.srmc.core.AstralWorldState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUseContext;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.fml.network.PacketDistributor;

/**
 * Miracle stylus that cycles table holograms on block-use, opens Alchemy Trials on sneak-table,
 * emits non-griefing overworld pulses on sneak-block, or launches God Sandbox / Codex in hand.
 */
public class ElementalWandItem extends Item {
    public ElementalWandItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public ActionResultType useOn(ItemUseContext ctx) {
        World world = ctx.getLevel();
        PlayerEntity player = ctx.getPlayer();
        BlockPos pos = ctx.getClickedPos();
        if (player == null) {
            return ActionResultType.PASS;
        }
        TileEntity te = world.getBlockEntity(pos);
        if (te instanceof AstralTableTileEntity) {
            if (!player.isShiftKeyDown()) {
                return ActionResultType.PASS;
            }
            if (!world.isClientSide && player instanceof ServerPlayerEntity) {
                ServerPlayerEntity serverPlayer = (ServerPlayerEntity) player;
                AstralWorldState openState = ((AstralTableTileEntity) te).getWorldState().copy();
                openState.setMode(3);
                openState.setStage(1);
                SrMcMod.CHANNEL.send(
                        PacketDistributor.PLAYER.with(() -> serverPlayer),
                        new OpenSandboxPacket(true, pos, 3, openState.encode())
                );
            }
            return ActionResultType.sidedSuccess(world.isClientSide);
        }
        if (player.isShiftKeyDown()) {
            if (!world.isClientSide && player instanceof ServerPlayerEntity && world instanceof ServerWorld) {
                WorldLinkHelper.triggerWandPulse((ServerWorld) world, (ServerPlayerEntity) player, ctx.getItemInHand(), pos);
            }
            return ActionResultType.sidedSuccess(world.isClientSide);
        }
        return ActionResultType.PASS;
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
