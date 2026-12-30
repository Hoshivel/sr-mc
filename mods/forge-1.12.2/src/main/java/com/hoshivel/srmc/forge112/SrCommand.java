package com.hoshivel.srmc.forge112;

import com.hoshivel.srmc.core.AstralWorldState;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Server command /sr [sandbox|codex] opening the Astral Sandbox Screen for the caller.
 */
public class SrCommand extends CommandBase {
    @Override
    public String getName() {
        return "sr";
    }

    @Override
    public String getUsage(ICommandSender sender) {
        return "/sr [sandbox|codex]";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 0;
    }

    @Override
    public boolean checkPermission(MinecraftServer server, ICommandSender sender) {
        return true;
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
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
        SrMcMod.NETWORK.sendTo(new OpenSandboxMessage(false, BlockPos.ORIGIN, mode, state.encode()), player);
    }

    @Override
    public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args, BlockPos targetPos) {
        if (args.length == 1) {
            return getListOfStringsMatchingLastWord(args, Arrays.asList("sandbox", "codex"));
        }
        return Collections.emptyList();
    }
}
