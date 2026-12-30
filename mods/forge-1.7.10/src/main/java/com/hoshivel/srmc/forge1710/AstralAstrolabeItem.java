package com.hoshivel.srmc.forge1710;

import com.hoshivel.srmc.core.AstralWorldState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

/**
 * Pocket celestial astrolabe that opens the full 2.5D Astral Sandbox anywhere.
 */
public class AstralAstrolabeItem extends Item {
    public AstralAstrolabeItem() {
        setMaxStackSize(1);
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (!world.isRemote && player instanceof EntityPlayerMP) {
            AstralWorldState state = new AstralWorldState();
            SrMcMod.NETWORK.sendTo(
                    new OpenSandboxMessage(false, 0, 0, 0, 0, state.encode()),
                    (EntityPlayerMP) player
            );
        }
        return stack;
    }
}
