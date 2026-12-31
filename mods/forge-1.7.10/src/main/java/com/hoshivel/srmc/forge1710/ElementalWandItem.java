package com.hoshivel.srmc.forge1710;

import com.hoshivel.srmc.core.AstralWorldState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

/**
 * Miracle stylus that cycles table holograms on block-use, opens Alchemy Trials on sneak-table,
 * emits non-griefing overworld pulses on sneak-block, or launches God Sandbox / Codex in hand.
 */
public class ElementalWandItem extends Item {
    public ElementalWandItem() {
        setMaxStackSize(1);
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world,
                             int x, int y, int z, int side, float hitX, float hitY, float hitZ) {
        if (player == null) {
            return false;
        }
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof AstralTableTileEntity) {
            if (!player.isSneaking()) {
                return false;
            }
            if (!world.isRemote && player instanceof EntityPlayerMP) {
                AstralWorldState openState = ((AstralTableTileEntity) te).getWorldState().copy();
                openState.setMode(3);
                openState.setStage(1);
                SrMcMod.NETWORK.sendTo(
                        new OpenSandboxMessage(true, x, y, z, 3, openState.encode()),
                        (EntityPlayerMP) player
                );
            }
            return true;
        }
        if (player.isSneaking()) {
            if (!world.isRemote && player instanceof EntityPlayerMP) {
                WorldLinkHelper.triggerWandPulse(world, (EntityPlayerMP) player, x, y, z);
            }
            return true;
        }
        return false;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (!world.isRemote && player instanceof EntityPlayerMP) {
            int mode = player.isSneaking() ? 3 : 2;
            AstralWorldState state = new AstralWorldState();
            state.setMode(mode);
            SrMcMod.NETWORK.sendTo(
                    new OpenSandboxMessage(false, 0, 0, 0, mode, state.encode()),
                    (EntityPlayerMP) player
            );
        }
        return stack;
    }
}
