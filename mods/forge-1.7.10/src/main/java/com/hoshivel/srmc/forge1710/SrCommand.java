package com.hoshivel.srmc.forge1710;

import com.hoshivel.srmc.core.AstralWorldState;
import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;

import java.util.List;

/**
 * Server command /sr [sandbox|codex] opening the Astral Sandbox Screen for the caller.
 */
public class SrCommand extends CommandBase {
    @Override
    public String getCommandName() {
        return "sr";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/sr [sandbox|codex]";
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
        int mode = 0;
        if (args.length > 0) {
            if ("sandbox".equalsIgnoreCase(args[0])) {
                mode = 2;
            } else if ("codex".equalsIgnoreCase(args[0])) {
                mode = 3;
            }
        }
        AstralWorldState state = new AstralWorldState();
        state.setMode(mode);
        SrMcMod.NETWORK.sendTo(new OpenSandboxMessage(false, 0, 0, 0, mode, state.encode()), player);
    }

    @Override
    @SuppressWarnings("rawtypes")
    public List addTabCompletionOptions(ICommandSender sender, String[] args) {
        if (args.length == 1) {
            return getListOfStringsMatchingLastWord(args, new String[]{"sandbox", "codex"});
        }
        return null;
    }
}
