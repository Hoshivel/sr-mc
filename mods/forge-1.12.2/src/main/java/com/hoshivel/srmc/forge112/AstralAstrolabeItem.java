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
 * Pocket celestial astrolabe that opens the full 2.5D Astral Sandbox anywhere
 * or re-projects the surrounding Minecraft biome onto a placed Astral Table when sneaking.
 */
public class AstralAstrolabeItem extends Item {
    public AstralAstrolabeItem() {
        setMaxStackSize(1);
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World worldIn, BlockPos pos, EnumHand hand,
                                      EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (player != null && player.isSneaking()) {
            TileEntity te = worldIn.getTileEntity(pos);
            if (te instanceof AstralTableTileEntity) {
                if (!worldIn.isRemote && player instanceof EntityPlayerMP && worldIn instanceof WorldServer) {
                    AstralTableTileEntity tableTe = (AstralTableTileEntity) te;
                    WorldServer serverWorld = (WorldServer) worldIn;
                    int biomeId = WorldLinkHelper.scanBiomeId(serverWorld, pos);
                    tableTe.projectBiome(biomeId);
                    WorldLinkHelper.emitBiomeProjectEffects(serverWorld, pos);
                    WorldLinkHelper.notifyBiomeProjected((EntityPlayerMP) player, biomeId);
                }
                return EnumActionResult.SUCCESS;
            }
        }
        return EnumActionResult.PASS;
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
