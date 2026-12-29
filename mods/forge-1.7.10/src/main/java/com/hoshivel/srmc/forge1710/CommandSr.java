package com.hoshivel.srmc.forge1710;

import com.hoshivel.srmc.core.SrConstants;
import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.event.ClickEvent;
import net.minecraft.event.HoverEvent;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;

import java.util.List;

/**
 * Zero-OP /sr command for Forge 1.7.10 (play, kit, leave, safe, pick, board, about, help).
 */
public class CommandSr extends CommandBase {
    private static final String[] SUBCOMMANDS = new String[]{"play", "kit", "leave", "safe", "pick", "board", "about", "help"};
    private final TacticalEngine1710 engine;

    public CommandSr(TacticalEngine1710 engine) {
        this.engine = engine;
    }

    @Override
    public String getCommandName() {
        return "sr";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/sr <play|kit|leave|safe|pick|board|about|help>";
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
    public List addTabCompletionOptions(ICommandSender sender, String[] args) {
        if (args.length == 1) {
            return getListOfStringsMatchingLastWord(args, SUBCOMMANDS);
        }
        if (args.length == 2 && "pick".equalsIgnoreCase(args[0])) {
            return getListOfStringsMatchingLastWord(args, new String[]{"1", "2", "3"});
        }
        return null;
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        if (!(sender instanceof EntityPlayerMP)) {
            sender.addChatMessage(new ChatComponentText("Shattered Realms /sr must be run by a player."));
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
        } else if ("pick".equals(sub)) {
            int choice = 0;
            if (args.length > 1) {
                try {
                    choice = Integer.parseInt(args[1]);
                } catch (NumberFormatException ignored) {
                    choice = 0;
                }
            }
            engine.pickBlessing(player, choice);
        } else if ("board".equals(sub)) {
            ChatComponentText hint = new ChatComponentText("✦ 碎界星盤獨立小遊戲：[按 K 鍵開啟碎界星盤 GUI] / [Mods → Config 亦可開啟]");
            hint.getChatStyle().setColor(EnumChatFormatting.AQUA);
            player.addChatMessage(hint);
            if (SrMcMod.proxy != null) {
                SrMcMod.proxy.queueOpenBoardGui(player);
            }
        } else if ("about".equals(sub)) {
            sendAbout(player);
        } else {
            sendHelp(player);
        }
    }

    static void sendWelcome(EntityPlayerMP player) {
        ChatComponentText line1 = new ChatComponentText("✦ Shattered Realms (碎界) v" + SrConstants.VERSION + " 已載入 — 元素地形戰術體驗 ");
        line1.getChatStyle().setColor(EnumChatFormatting.GOLD).setBold(true);
        line1.appendSibling(makeCmdButton("[地形保護:/sr safe]", "/sr safe", EnumChatFormatting.GRAY, false, "切換開放世界地形自動復原模式（預設開啟）"));

        ChatComponentText line2 = new ChatComponentText("立即開始：");
        line2.getChatStyle().setColor(EnumChatFormatting.GRAY);
        line2.appendSibling(makeCmdButton("[▶ 立即試玩浮島戰場]", "/sr play", EnumChatFormatting.GREEN, true, "傳送至霜焰斷橋浮島戰場並開始 3 波挑戰"));
        line2.appendSibling(new ChatComponentText("  "));
        line2.appendSibling(makeCmdButton("[⚔ 領取5元素符印]", "/sr kit", EnumChatFormatting.AQUA, true, "在當前位置領取烈焰、寒霜、築牆、荊棘、界躍符印"));
        line2.appendSibling(new ChatComponentText("  "));
        line2.appendSibling(makeCmdButton("[✦ 星盤 GUI]", "/sr board", EnumChatFormatting.LIGHT_PURPLE, true, "按 K 或 Mods → Config 開啟獨立小遊戲"));

        player.addChatMessage(line1);
        player.addChatMessage(line2);
    }

    static void sendAbout(EntityPlayerMP player) {
        ChatComponentText title = new ChatComponentText("✦ Shattered Realms (碎界) v" + SrConstants.VERSION + " — 5 元素符印、波次祝福與碎界星盤");
        title.getChatStyle().setColor(EnumChatFormatting.GOLD).setBold(true);
        player.addChatMessage(title);

        ChatComponentText links = new ChatComponentText("生態導航：");
        links.getChatStyle().setColor(EnumChatFormatting.GRAY);
        links.appendSibling(makeUrlButton("[網頁 Demo ↗]", SrConstants.CHAT_DEMO_URL, EnumChatFormatting.AQUA, "開啟瀏覽器離線戰術 Demo"));
        links.appendSibling(new ChatComponentText(" "));
        links.appendSibling(makeUrlButton("[碎界官網 ↗]", SrConstants.CHAT_HOMEPAGE_URL, EnumChatFormatting.GOLD, "前往 Shattered Realms 官方網站"));
        links.appendSibling(new ChatComponentText(" "));
        links.appendSibling(makeUrlButton("[sr-mini ↗]", SrConstants.SR_MINI_URL, EnumChatFormatting.GREEN, "前往 2D 微縮版倉庫"));
        links.appendSibling(new ChatComponentText(" "));
        links.appendSibling(makeUrlButton("[sr-wallpaper ↗]", SrConstants.SR_WALLPAPER_URL, EnumChatFormatting.LIGHT_PURPLE, "前往互動桌布倉庫"));
        links.appendSibling(new ChatComponentText(" "));
        links.appendSibling(makeUrlButton("[Issues ↗]", SrConstants.ISSUES_URL, EnumChatFormatting.GRAY, "回報問題與建議"));
        player.addChatMessage(links);
    }

    static void sendBlessingOffer(EntityPlayerMP player) {
        ChatComponentText line = new ChatComponentText("✦ 波次祝福（可選，不選也可繼續戰鬥）：");
        line.getChatStyle().setColor(EnumChatFormatting.GOLD).setBold(true);
        line.appendSibling(makeCmdButton("[1 野火增幅]", "/sr pick 1", EnumChatFormatting.RED, true, SrConstants.blessingDescription(SrConstants.BLESSING_WILDFIRE)));
        line.appendSibling(new ChatComponentText(" "));
        line.appendSibling(makeCmdButton("[2 永凍碎裂]", "/sr pick 2", EnumChatFormatting.AQUA, true, SrConstants.blessingDescription(SrConstants.BLESSING_PERMAFROST)));
        line.appendSibling(new ChatComponentText(" "));
        line.appendSibling(makeCmdButton("[3 疾風躍動]", "/sr pick 3", EnumChatFormatting.GREEN, true, SrConstants.blessingDescription(SrConstants.BLESSING_SWIFT)));
        player.addChatMessage(line);
    }

    static void sendHelp(EntityPlayerMP player) {
        sendWelcome(player);
        sendAbout(player);
    }

    static void sendVictory(EntityPlayerMP player) {
        ChatComponentText line1 = new ChatComponentText("★ 霜焰斷橋 3 波挑戰制霸！ ");
        line1.getChatStyle().setColor(EnumChatFormatting.GOLD).setBold(true);
        line1.appendSibling(makeCmdButton("[再玩一局]", "/sr play", EnumChatFormatting.GREEN, true, "重建浮島戰場並再次挑戰"));
        line1.appendSibling(new ChatComponentText(" "));
        line1.appendSibling(makeCmdButton("[立即返回]", "/sr leave", EnumChatFormatting.YELLOW, true, "立即清除浮島並返回原位置"));
        ChatComponentText tail = new ChatComponentText("（5 秒後自動清除並返回原位）");
        tail.getChatStyle().setColor(EnumChatFormatting.GRAY);
        line1.appendSibling(tail);

        ChatComponentText line2 = new ChatComponentText("想體驗完整六角格戰術引擎？ ");
        line2.getChatStyle().setColor(EnumChatFormatting.GRAY);
        line2.appendSibling(makeUrlButton("[網頁免登入試玩 ↗]", SrConstants.CHAT_DEMO_URL, EnumChatFormatting.AQUA, "開啟瀏覽器離線戰術 Demo"));
        line2.appendSibling(new ChatComponentText("  "));
        line2.appendSibling(makeUrlButton("[碎界官網 ↗]", SrConstants.CHAT_HOMEPAGE_URL, EnumChatFormatting.GOLD, "前往 Shattered Realms 官方網站"));

        player.addChatMessage(line1);
        player.addChatMessage(line2);
    }

    static ChatComponentText makeCmdButton(String label, String cmd, EnumChatFormatting color, boolean bold, String hover) {
        ChatComponentText btn = new ChatComponentText(label);
        btn.getChatStyle()
            .setColor(color)
            .setBold(bold)
            .setChatClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, cmd))
            .setChatHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new ChatComponentText(hover)));
        return btn;
    }

    static ChatComponentText makeUrlButton(String label, String url, EnumChatFormatting color, String hover) {
        ChatComponentText btn = new ChatComponentText(label);
        btn.getChatStyle()
            .setColor(color)
            .setBold(true)
            .setUnderlined(true)
            .setChatClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, url))
            .setChatHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new ChatComponentText(hover)));
        return btn;
    }

    static ItemStack createRuneStack(String runeId, EnumChatFormatting color) {
        ItemStack stack = new ItemStack(Items.carrot_on_a_stick, 1);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString(SrConstants.RUNE_NBT_KEY, runeId);

        NBTTagCompound ench = new NBTTagCompound();
        ench.setShort("id", (short) 34); // Unbreaking glint
        ench.setShort("lvl", (short) 1);
        NBTTagList enchList = new NBTTagList();
        enchList.appendTag(ench);
        tag.setTag("ench", enchList);

        NBTTagCompound display = new NBTTagCompound();
        display.setString("Name", color + EnumChatFormatting.BOLD.toString() + SrConstants.runeDisplayName(runeId));
        NBTTagList lore = new NBTTagList();
        lore.appendTag(new NBTTagString(EnumChatFormatting.GRAY + SrConstants.runeLore(runeId)));
        display.setTag("Lore", lore);
        tag.setTag("display", display);

        stack.setTagCompound(tag);
        return stack;
    }

    static String getRuneId(ItemStack stack) {
        if (stack == null || stack.getItem() != Items.carrot_on_a_stick || !stack.hasTagCompound()) {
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
