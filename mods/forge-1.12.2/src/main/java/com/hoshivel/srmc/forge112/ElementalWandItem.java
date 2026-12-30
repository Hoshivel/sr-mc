package com.hoshivel.srmc.forge112;

import com.hoshivel.srmc.core.AstralWorldState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Miracle stylus that cycles table holograms on block-use or launches God Sandbox / Codex in hand.
 */
public class ElementalWandItem extends Item {
    public ElementalWandItem() {
        setMaxStackSize(1);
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
