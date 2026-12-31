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
 * Pocket celestial astrolabe that opens the full 2.5D Astral Sandbox anywhere
 * or re-projects the surrounding Minecraft biome onto a placed Astral Table when sneaking.
 */
public class AstralAstrolabeItem extends Item {
    public AstralAstrolabeItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public ActionResultType useOn(ItemUseContext ctx) {
        World world = ctx.getLevel();
        PlayerEntity player = ctx.getPlayer();
        BlockPos pos = ctx.getClickedPos();
        if (player != null && player.isShiftKeyDown()) {
            TileEntity te = world.getBlockEntity(pos);
            if (te instanceof AstralTableTileEntity) {
                if (!world.isClientSide && player instanceof ServerPlayerEntity && world instanceof ServerWorld) {
                    AstralTableTileEntity tableTe = (AstralTableTileEntity) te;
                    ServerWorld serverWorld = (ServerWorld) world;
                    int biomeId = WorldLinkHelper.scanBiomeId(serverWorld, pos);
                    tableTe.projectBiome(biomeId);
                    WorldLinkHelper.emitBiomeProjectEffects(serverWorld, pos);
                    WorldLinkHelper.notifyBiomeProjected((ServerPlayerEntity) player, biomeId);
                }
                return ActionResultType.sidedSuccess(world.isClientSide);
            }
        }
        return ActionResultType.PASS;
    }

    @Override
    public ActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!world.isClientSide && player instanceof ServerPlayerEntity) {
            ServerPlayerEntity serverPlayer = (ServerPlayerEntity) player;
            AstralWorldState state = new AstralWorldState();
            SrMcMod.CHANNEL.send(
                    PacketDistributor.PLAYER.with(() -> serverPlayer),
                    new OpenSandboxPacket(false, BlockPos.ZERO, 0, state.encode())
            );
        }
        return ActionResult.sidedSuccess(stack, world.isClientSide);
    }
}
