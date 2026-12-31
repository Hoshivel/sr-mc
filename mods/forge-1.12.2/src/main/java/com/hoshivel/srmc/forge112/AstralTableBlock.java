package com.hoshivel.srmc.forge112;

import com.hoshivel.srmc.core.AstralWorldState;
import net.minecraft.block.Block;
import net.minecraft.block.ITileEntityProvider;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumBlockRenderType;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

/**
 * Placeable Astral Sandbox Table that projects a live 3D holographic island above its obsidian surface.
 */
public class AstralTableBlock extends Block implements ITileEntityProvider {
    public AstralTableBlock() {
        super(Material.ROCK);
        setHardness(2.5f);
        setResistance(6.0f);
        setLightLevel(0.625f);
    }

    @Override
    public TileEntity createNewTileEntity(World worldIn, int meta) {
        return new AstralTableTileEntity();
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public EnumBlockRenderType getRenderType(IBlockState state) {
        return EnumBlockRenderType.MODEL;
    }

    @Override
    public void onBlockPlacedBy(World worldIn, BlockPos pos, IBlockState state, EntityLivingBase placer, ItemStack stack) {
        super.onBlockPlacedBy(worldIn, pos, state, placer, stack);
        if (!worldIn.isRemote) {
            TileEntity te = worldIn.getTileEntity(pos);
            if (te instanceof AstralTableTileEntity) {
                AstralTableTileEntity tableTe = (AstralTableTileEntity) te;
                int biomeId = WorldLinkHelper.scanBiomeId(worldIn, pos);
                tableTe.projectBiome(biomeId);
                if (worldIn instanceof WorldServer) {
                    WorldLinkHelper.emitBiomeProjectEffects((WorldServer) worldIn, pos);
                }
                if (placer instanceof EntityPlayerMP) {
                    WorldLinkHelper.notifyBiomeProjected((EntityPlayerMP) placer, biomeId);
                }
            }
        }
    }

    @Override
    public boolean onBlockActivated(World worldIn, BlockPos pos, IBlockState state, EntityPlayer playerIn,
                                    EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (!worldIn.isRemote && playerIn instanceof EntityPlayerMP) {
            EntityPlayerMP mp = (EntityPlayerMP) playerIn;
            TileEntity te = worldIn.getTileEntity(pos);
            if (te instanceof AstralTableTileEntity) {
                AstralTableTileEntity tableTe = (AstralTableTileEntity) te;
                ItemStack held = playerIn.getHeldItem(hand);
                if (!held.isEmpty() && held.getItem() instanceof ElementalWandItem) {
                    if (playerIn.isSneaking()) {
                        AstralWorldState openState = tableTe.getWorldState().copy();
                        openState.setMode(3);
                        openState.setStage(1);
                        SrMcMod.NETWORK.sendTo(
                                new OpenSandboxMessage(true, pos, 3, openState.encode()),
                                mp
                        );
                    } else {
                        tableTe.cyclePreset();
                    }
                } else {
                    SrMcMod.NETWORK.sendTo(
                            new OpenSandboxMessage(true, pos, tableTe.getWorldState().getMode(), tableTe.getWorldState().encode()),
                            mp
                    );
                }
            }
        }
        return true;
    }
}
