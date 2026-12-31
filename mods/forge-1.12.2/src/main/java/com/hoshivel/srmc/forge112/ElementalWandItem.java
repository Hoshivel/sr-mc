package com.hoshivel.srmc.forge112;

import com.hoshivel.srmc.core.AstralWorldState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

/**
 * Miracle stylus that cycles table holograms on block-use, opens Alchemy Trials on sneak-table,
 * emits non-griefing overworld pulses on sneak-block, or launches God Sandbox / Codex in hand.
 */
public class ElementalWandItem extends Item {
    public ElementalWandItem() {
        setMaxStackSize(1);
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World worldIn, BlockPos pos, EnumHand hand,
                                      EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (player == null) {
            return EnumActionResult.PASS;
        }
        TileEntity te = worldIn.getTileEntity(pos);
        if (te instanceof AstralTableTileEntity) {
            if (!player.isSneaking()) {
                return EnumActionResult.PASS;
            }
            if (!worldIn.isRemote && player instanceof EntityPlayerMP) {
                AstralWorldState openState = ((AstralTableTileEntity) te).getWorldState().copy();
                openState.setMode(3);
                openState.setStage(1);
                SrMcMod.NETWORK.sendTo(
                        new OpenSandboxMessage(true, pos, 3, openState.encode()),
                        (EntityPlayerMP) player
                );
            }
            return EnumActionResult.SUCCESS;
        }
        if (player.isSneaking()) {
            if (!worldIn.isRemote && player instanceof EntityPlayerMP && worldIn instanceof WorldServer) {
                WorldLinkHelper.triggerWandPulse((WorldServer) worldIn, (EntityPlayerMP) player, player.getHeldItem(hand), pos);
            }
            return EnumActionResult.SUCCESS;
        }
        return EnumActionResult.PASS;
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World worldIn, EntityPlayer playerIn, EnumHand handIn) {
        ItemStack stack = playerIn.getHeldItem(handIn);
        if (!worldIn.isRemote && playerIn instanceof EntityPlayerMP) {
            int mode = playerIn.isSneaking() ? 3 : 2;
            AstralWorldState state = new AstralWorldState();
            state.setMode(mode);
            SrMcMod.NETWORK.sendTo(
                    new OpenSandboxMessage(false, BlockPos.ORIGIN, mode, state.encode()),
                    (EntityPlayerMP) playerIn
            );
        }
        return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, stack);
    }
}
