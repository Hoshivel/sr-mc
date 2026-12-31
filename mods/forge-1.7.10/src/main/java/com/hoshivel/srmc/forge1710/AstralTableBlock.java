package com.hoshivel.srmc.forge1710;

import com.hoshivel.srmc.core.AstralWorldState;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

/**
 * Placeable Astral Sandbox Table that projects a live 3D holographic island above its obsidian surface.
 */
public class AstralTableBlock extends BlockContainer {
    @SideOnly(Side.CLIENT)
    private IIcon topIcon;
    @SideOnly(Side.CLIENT)
    private IIcon sideIcon;
    @SideOnly(Side.CLIENT)
    private IIcon bottomIcon;

    public AstralTableBlock() {
        super(Material.rock);
        setHardness(2.5f);
        setResistance(6.0f);
        setLightLevel(0.625f);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new AstralTableTileEntity();
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean renderAsNormalBlock() {
        return false;
    }

    @Override
    public int getRenderType() {
        return 0;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(net.minecraft.client.renderer.texture.IIconRegister reg) {
        this.topIcon = reg.registerIcon("sr_mc:astral_table_top");
        this.sideIcon = reg.registerIcon("sr_mc:astral_table_side");
        this.bottomIcon = reg.registerIcon("sr_mc:astral_table_bottom");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        if (side == 1) {
            return this.topIcon;
        }
        if (side == 0) {
            return this.bottomIcon;
        }
        return this.sideIcon;
    }

    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        super.onBlockPlacedBy(world, x, y, z, placer, stack);
        if (!world.isRemote) {
            TileEntity te = world.getTileEntity(x, y, z);
            if (te instanceof AstralTableTileEntity) {
                AstralTableTileEntity tableTe = (AstralTableTileEntity) te;
                int biomeId = WorldLinkHelper.scanBiomeId(world, x, y, z);
                tableTe.projectBiome(biomeId);
                WorldLinkHelper.emitBiomeProjectEffects(world, x, y, z);
                if (placer instanceof EntityPlayerMP) {
                    WorldLinkHelper.notifyBiomeProjected((EntityPlayerMP) placer, biomeId);
                }
            }
        }
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player,
                                    int side, float hitX, float hitY, float hitZ) {
        if (!world.isRemote && player instanceof EntityPlayerMP) {
            EntityPlayerMP mp = (EntityPlayerMP) player;
            TileEntity te = world.getTileEntity(x, y, z);
            if (te instanceof AstralTableTileEntity) {
                AstralTableTileEntity tableTe = (AstralTableTileEntity) te;
                ItemStack held = player.getHeldItem();
                if (held != null && held.getItem() instanceof ElementalWandItem) {
                    if (player.isSneaking()) {
                        AstralWorldState openState = tableTe.getWorldState().copy();
                        openState.setMode(3);
                        openState.setStage(1);
                        SrMcMod.NETWORK.sendTo(
                                new OpenSandboxMessage(true, x, y, z, 3, openState.encode()),
                                mp
                        );
                    } else {
                        tableTe.cyclePreset();
                    }
                } else {
                    SrMcMod.NETWORK.sendTo(
                            new OpenSandboxMessage(true, x, y, z, tableTe.getWorldState().getMode(), tableTe.getWorldState().encode()),
                            mp
                    );
                }
            }
        }
        return true;
    }
}
