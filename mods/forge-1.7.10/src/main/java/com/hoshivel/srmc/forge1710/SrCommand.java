package com.hoshivel.srmc.forge1710;

import com.hoshivel.srmc.core.AstralWorldState;
import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.MathHelper;

import java.util.List;

/**
 * Server command /sr [sandbox|codex|trials|scan] opening the Astral Sandbox Screen for the caller.
 */
public class SrCommand extends CommandBase {
    @Override
    public String getCommandName() {
        return "sr";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/sr [sandbox|codex|trials|scan]";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 0;
    }

    @Override
    public boolean canCommandSenderUseCommand(ICommandSender sender) {
        return true;
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        if (!(sender instanceof EntityPlayerMP)) {
            return;
        }
        EntityPlayerMP player = (EntityPlayerMP) sender;
        if (args.length > 0 && "scan".equalsIgnoreCase(args[0])) {
            int px = MathHelper.floor_double(player.posX);
            int py = MathHelper.floor_double(player.posY);
            int pz = MathHelper.floor_double(player.posZ);
            int biomeId = WorldLinkHelper.scanBiomeId(player.worldObj, px, py, pz);
            AstralWorldState state = new AstralWorldState();
            state.applyMcBiome(biomeId);
            state.setMode(2);
            SrMcMod.NETWORK.sendTo(new OpenSandboxMessage(false, 0, 0, 0, 2, state.encode()), player);
            WorldLinkHelper.notifyScanOpened(player, biomeId);
            return;
        }
        int mode = 0;
        int stage = 0;
        if (args.length > 0) {
            if ("sandbox".equalsIgnoreCase(args[0])) {
                mode = 2;
            } else if ("codex".equalsIgnoreCase(args[0])) {
                mode = 3;
            } else if ("trials".equalsIgnoreCase(args[0])) {
                mode = 3;
                stage = 1;
            }
        }
        AstralWorldState state = new AstralWorldState();
        state.setMode(mode);
        state.setStage(stage);
        SrMcMod.NETWORK.sendTo(new OpenSandboxMessage(false, 0, 0, 0, mode, state.encode()), player);
    }

    @Override
    @SuppressWarnings("rawtypes")
    public List addTabCompletionOptions(ICommandSender sender, String[] args) {
        if (args.length == 1) {
            return getListOfStringsMatchingLastWord(args, new String[]{"sandbox", "codex", "trials", "scan"});
        }
        return null;
    }
}
