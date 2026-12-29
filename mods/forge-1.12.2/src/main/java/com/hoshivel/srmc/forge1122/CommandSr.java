package com.hoshivel.srmc.forge1122;

import com.hoshivel.srmc.core.SrConstants;
import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.event.ClickEvent;
import net.minecraft.util.text.event.HoverEvent;
import net.minecraft.init.Items;

import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Zero-OP /sr command for Forge 1.12.2 (play, kit, leave, safe, help).
 */
public class CommandSr extends CommandBase {
    private static final List<String> SUBCOMMANDS = Arrays.asList("play", "kit", "leave", "safe", "help");
    private final TacticalEngine1122 engine;

    public CommandSr(TacticalEngine1122 engine) {
        this.engine = engine;
    }

    @Override
    public String getName() {
        return "sr";
    }

    @Override
    public String getUsage(ICommandSender sender) {
        return "/sr <play|kit|leave|safe|help>";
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
    public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args, @Nullable BlockPos targetPos) {
        if (args.length == 1) {
            return getListOfStringsMatchingLastWord(args, SUBCOMMANDS);
        }
        return Collections.emptyList();
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) {
        if (!(sender instanceof EntityPlayerMP)) {
            sender.sendMessage(new TextComponentString("Shattered Realms /sr must be run by a player."));
            return;
        }
        EntityPlayerMP player = (EntityPlayerMP) sender;
        String sub = args.length > 0 ? args[0].toLowerCase() : "help";
        if ("play".equals(sub)) {
            engine.tryStartArena(player);
        } else if ("kit".equals(sub)) {
            engine.giveKit(player, true);
        } else if ("leave".equals(sub)) {
            engine.leaveArena(player);
        } else if ("safe".equals(sub)) {
            engine.toggleSafeMode(player);
        } else {
            sendHelp(player);
        }
    }

    static void sendWelcome(EntityPlayerMP player) {
        TextComponentString line1 = new TextComponentString("✦ Shattered Realms (碎界) 已載入 — 元素地形戰術體驗 ");
        line1.getStyle().setColor(TextFormatting.GOLD).setBold(true);
        line1.appendSibling(makeCmdButton("[地形保護:/sr safe]", "/sr safe", TextFormatting.GRAY, false, "切換開放世界地形自動復原模式（預設開啟）"));

        TextComponentString line2 = new TextComponentString("立即開始：");
        line2.getStyle().setColor(TextFormatting.GRAY);
        line2.appendSibling(makeCmdButton("[▶ 立即試玩浮島戰場]", "/sr play", TextFormatting.GREEN, true, "傳送至霜焰斷橋浮島戰場並開始 3 波挑戰"));
        line2.appendSibling(new TextComponentString("  "));
        line2.appendSibling(makeCmdButton("[⚔ 領取4元素符印]", "/sr kit", TextFormatting.AQUA, true, "在當前位置領取烈焰、寒霜、築牆、荊棘符印"));

        player.sendMessage(line1);
        player.sendMessage(line2);
    }

    static void sendHelp(EntityPlayerMP player) {
        sendWelcome(player);
        TextComponentString links = new TextComponentString("更多資訊：");
        links.getStyle().setColor(TextFormatting.GRAY);
        links.appendSibling(makeUrlButton("[網頁免登入試玩 ↗]", SrConstants.DEMO_URL, TextFormatting.AQUA, "開啟瀏覽器離線戰術 Demo"));
        links.appendSibling(new TextComponentString("  "));
        links.appendSibling(makeUrlButton("[碎界官網 ↗]", SrConstants.HOMEPAGE_URL, TextFormatting.GOLD, "前往 Shattered Realms 官方網站"));
        player.sendMessage(links);
    }

    static void sendVictory(EntityPlayerMP player) {
        TextComponentString line1 = new TextComponentString("★ 霜焰斷橋 3 波挑戰制霸！ ");
        line1.getStyle().setColor(TextFormatting.GOLD).setBold(true);
        line1.appendSibling(makeCmdButton("[再玩一局]", "/sr play", TextFormatting.GREEN, true, "重建浮島戰場並再次挑戰"));
        line1.appendSibling(new TextComponentString(" "));
        line1.appendSibling(makeCmdButton("[立即返回]", "/sr leave", TextFormatting.YELLOW, true, "立即清除浮島並返回原位置"));
        TextComponentString tail = new TextComponentString("（5 秒後自動清除並返回原位）");
        tail.getStyle().setColor(TextFormatting.GRAY);
        line1.appendSibling(tail);

        TextComponentString line2 = new TextComponentString("想體驗完整六角格戰術引擎？ ");
        line2.getStyle().setColor(TextFormatting.GRAY);
        line2.appendSibling(makeUrlButton("[網頁免登入試玩 ↗]", SrConstants.DEMO_URL, TextFormatting.AQUA, "開啟瀏覽器離線戰術 Demo"));
        line2.appendSibling(new TextComponentString("  "));
        line2.appendSibling(makeUrlButton("[碎界官網 ↗]", SrConstants.HOMEPAGE_URL, TextFormatting.GOLD, "前往 Shattered Realms 官方網站"));

        player.sendMessage(line1);
        player.sendMessage(line2);
    }

    static TextComponentString makeCmdButton(String label, String cmd, TextFormatting color, boolean bold, String hover) {
        TextComponentString btn = new TextComponentString(label);
        btn.getStyle()
            .setColor(color)
            .setBold(bold)
            .setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, cmd))
            .setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new TextComponentString(hover)));
        return btn;
    }

    static TextComponentString makeUrlButton(String label, String url, TextFormatting color, String hover) {
        TextComponentString btn = new TextComponentString(label);
        btn.getStyle()
            .setColor(color)
            .setBold(true)
            .setUnderlined(true)
            .setClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, url))
            .setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new TextComponentString(hover)));
        return btn;
    }

    static ItemStack createRuneStack(String runeId, TextFormatting color) {
        ItemStack stack = new ItemStack(Items.CARROT_ON_A_STICK, 1);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString(SrConstants.RUNE_NBT_KEY, runeId);
        tag.setInteger("HideFlags", 1);

        NBTTagCompound ench = new NBTTagCompound();
        ench.setShort("id", (short) 34); // Unbreaking glint
        ench.setShort("lvl", (short) 1);
        NBTTagList enchList = new NBTTagList();
        enchList.appendTag(ench);
        tag.setTag("ench", enchList);

        NBTTagCompound display = new NBTTagCompound();
        display.setString("Name", color + TextFormatting.BOLD.toString() + SrConstants.runeDisplayName(runeId));
        NBTTagList lore = new NBTTagList();
        lore.appendTag(new NBTTagString(TextFormatting.GRAY + SrConstants.runeLore(runeId)));
        display.setTag("Lore", lore);
        tag.setTag("display", display);

        stack.setTagCompound(tag);
        return stack;
    }

    static String getRuneId(ItemStack stack) {
        if (stack.isEmpty() || stack.getItem() != Items.CARROT_ON_A_STICK || !stack.hasTagCompound()) {
            return null;
        }
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null || !tag.hasKey(SrConstants.RUNE_NBT_KEY)) {
            return null;
        }
        String id = tag.getString(SrConstants.RUNE_NBT_KEY);
        return id.isEmpty() ? null : id;
    }
}
