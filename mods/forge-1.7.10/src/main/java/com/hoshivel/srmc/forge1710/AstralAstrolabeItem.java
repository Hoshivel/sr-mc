package com.hoshivel.srmc.forge1710;

import com.hoshivel.srmc.core.AstralWorldState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

/**
 * Pocket celestial astrolabe that opens the full 2.5D Astral Sandbox anywhere
 * or re-projects the surrounding Minecraft biome onto a placed Astral Table when sneaking.
 */
public class AstralAstrolabeItem extends Item {
    public AstralAstrolabeItem() {
        setMaxStackSize(1);
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world,
                             int x, int y, int z, int side, float hitX, float hitY, float hitZ) {
        if (player != null && player.isSneaking()) {
            TileEntity te = world.getTileEntity(x, y, z);
            if (te instanceof AstralTableTileEntity) {
                if (!world.isRemote && player instanceof EntityPlayerMP) {
                    AstralTableTileEntity tableTe = (AstralTableTileEntity) te;
                    int biomeId = WorldLinkHelper.scanBiomeId(world, x, y, z);
                    tableTe.projectBiome(biomeId);
                    WorldLinkHelper.emitBiomeProjectEffects(world, x, y, z);
                    WorldLinkHelper.notifyBiomeProjected((EntityPlayerMP) player, biomeId);
                }
                return true;
            }
        }
        return false;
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
