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
 * Pocket celestial astrolabe that opens the full 2.5D Astral Sandbox anywhere.
 */
public class AstralAstrolabeItem extends Item {
    public AstralAstrolabeItem() {
        setMaxStackSize(1);
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World worldIn, EntityPlayer playerIn, EnumHand handIn) {
        ItemStack stack = playerIn.getHeldItem(handIn);
        if (!worldIn.isRemote && playerIn instanceof EntityPlayerMP) {
            AstralWorldState state = new AstralWorldState();
            SrMcMod.NETWORK.sendTo(
                    new OpenSandboxMessage(false, BlockPos.ORIGIN, 0, state.encode()),
                    (EntityPlayerMP) playerIn
            );
        }
        return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, stack);
    }
}
