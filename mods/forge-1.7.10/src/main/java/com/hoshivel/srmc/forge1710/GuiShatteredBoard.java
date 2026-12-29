package com.hoshivel.srmc.forge1710;

import com.hoshivel.srmc.core.MiniBoardGame;
import com.hoshivel.srmc.core.SrConstants;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiConfirmOpenLink;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiYesNoCallback;
import org.lwjgl.input.Keyboard;

import java.awt.Desktop;
import java.net.URI;
import java.util.List;

/**
 * Standalone Shattered Astrolabe (碎界星盤) GUI screen for Forge 1.7.10.
 * Responsive down to 427x240 (default 854x480 @ GUI scale 2).
 */
public class GuiShatteredBoard extends GuiScreen implements GuiYesNoCallback {
    private static final int TAB_BOARD = 0;
    private static final int TAB_CODEX = 1;
    private static final int TAB_ABOUT = 2;

    private static final int BTN_TAB_BASE = 10;
    private static final int BTN_CLOSE = 19;
    private static final int BTN_RUNE_BASE = 20;
    private static final int BTN_DIR = 30;
    private static final int BTN_MODE_PUZZLE = 31;
    private static final int BTN_MODE_ENDLESS = 32;
    private static final int BTN_NEXT_PUZZLE = 33;
    private static final int BTN_RESET = 34;
    private static final int BTN_RELIC_BASE = 40;
    private static final int BTN_LINK_BASE = 60;

    private static final String[] LINK_LABELS = new String[]{
        "網頁免登入試玩 (Demo)",
        "碎界官方網站 (Homepage)",
        "2D 微縮版 (sr-mini)",
        "互動桌布 (sr-wallpaper)",
        "回報問題 (GitHub Issues)",
    };
    private static final String[] LINK_URLS = new String[]{
        SrConstants.GUI_DEMO_URL,
        SrConstants.GUI_HOMEPAGE_URL,
        SrConstants.SR_MINI_URL,
        SrConstants.SR_WALLPAPER_URL,
        SrConstants.ISSUES_URL,
    };

    private static final MiniBoardGame SHARED_GAME = new MiniBoardGame(20261229L);

    private final GuiScreen parentScreen;
    private int currentTab = TAB_BOARD;
    private MiniBoardGame.Rune selectedRune = MiniBoardGame.Rune.FLAME;
    private MiniBoardGame.Direction riftDir = MiniBoardGame.Direction.EAST;
    private String pendingUrl;
    private String statusMessage;
    private boolean needsRefresh;

    private boolean compact;
    private int panelWidth;
    private int panelLeft;
    private int boardLeft;
    private int boardTop;
    private int cellSize = 24;

    public GuiShatteredBoard() {
        this(null);
    }

    public GuiShatteredBoard(GuiScreen parentScreen) {
        this.parentScreen = parentScreen;
    }

    @Override
    @SuppressWarnings("unchecked")
    public void initGui() {
        buttonList.clear();
        compact = height < 275;
        panelWidth = Math.min(360, Math.max(300, width - 16));
        panelLeft = (width - panelWidth) / 2;
        int tabY = compact ? 6 : 12;
        int btnH = compact ? 18 : 20;

        GuiButton t0 = new GuiButton(BTN_TAB_BASE + TAB_BOARD, panelLeft, tabY, 102, btnH, "▶ 碎界星盤");
        GuiButton t1 = new GuiButton(BTN_TAB_BASE + TAB_CODEX, panelLeft + 105, tabY, 102, btnH, "✦ 元素圖鑑");
        GuiButton t2 = new GuiButton(BTN_TAB_BASE + TAB_ABOUT, panelLeft + 210, tabY, 108, btnH, "關於 & 導航");
        GuiButton closeBtn = new GuiButton(BTN_CLOSE, panelLeft + panelWidth - 38, tabY, 38, btnH, "關閉");
        t0.enabled = currentTab != TAB_BOARD;
        t1.enabled = currentTab != TAB_CODEX;
        t2.enabled = currentTab != TAB_ABOUT;
        buttonList.add(t0);
        buttonList.add(t1);
        buttonList.add(t2);
        buttonList.add(closeBtn);

        if (currentTab == TAB_BOARD) {
            cellSize = compact ? 20 : 24;
            boardLeft = panelLeft + 10;
            boardTop = compact ? 38 : 58;
            int rowStep = compact ? 20 : 22;

            int sideX = boardLeft + MiniBoardGame.SIZE * cellSize + 14;
            MiniBoardGame.Rune[] runes = MiniBoardGame.Rune.values();
            for (int i = 0; i < runes.length; i++) {
                GuiButton rb = new GuiButton(BTN_RUNE_BASE + i, sideX, boardTop + i * rowStep, 92, btnH, runes[i].getDisplayName());
                rb.enabled = selectedRune != runes[i];
                buttonList.add(rb);
            }
            int rightX = sideX + 96;
            int rightW = Math.min(82, panelLeft + panelWidth - 6 - rightX);
            buttonList.add(new GuiButton(BTN_MODE_PUZZLE, rightX, boardTop, rightW, btnH, "謎題模式"));
            buttonList.add(new GuiButton(BTN_NEXT_PUZZLE, rightX, boardTop + rowStep, rightW, btnH, "下一謎題"));
            buttonList.add(new GuiButton(BTN_MODE_ENDLESS, rightX, boardTop + 2 * rowStep, rightW, btnH, "無盡挑戰"));
            buttonList.add(new GuiButton(BTN_RESET, rightX, boardTop + 3 * rowStep, rightW, btnH, "重開"));
            buttonList.add(new GuiButton(BTN_DIR, rightX, boardTop + 4 * rowStep, rightW, btnH, "方向:" + riftDir.label));

            if (SHARED_GAME.getStatus() == MiniBoardGame.Status.DRAFT) {
                List<MiniBoardGame.Relic> offers = SHARED_GAME.getPendingRelics();
                int relicY = boardTop + MiniBoardGame.SIZE * cellSize + (compact ? 17 : 22);
                int relicW = Math.max(88, (panelWidth - 28) / 3);
                for (int i = 0; i < offers.size(); i++) {
                    buttonList.add(new GuiButton(
                        BTN_RELIC_BASE + i,
                        panelLeft + 10 + i * (relicW + 4),
                        relicY,
                        relicW,
                        btnH,
                        fitText("選:" + offers.get(i).getDisplayName(), relicW - 6)
                    ));
                }
            }
        } else if (currentTab == TAB_ABOUT) {
            int startY = compact ? 58 : 76;
            int stepY = compact ? 22 : 26;
            int btnW = Math.min(260, panelWidth - 40);
            int btnX = panelLeft + (panelWidth - btnW) / 2;
            for (int i = 0; i < LINK_LABELS.length; i++) {
                buttonList.add(new GuiButton(BTN_LINK_BASE + i, btnX, startY + i * stepY, btnW, btnH, LINK_LABELS[i]));
            }
        }
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        if (needsRefresh) {
            needsRefresh = false;
            initGui();
        }
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        int id = button.id;
        if (id == BTN_CLOSE) {
            mc.displayGuiScreen(parentScreen);
            return;
        }
        if (id >= BTN_TAB_BASE && id <= BTN_TAB_BASE + 2) {
            currentTab = id - BTN_TAB_BASE;
            statusMessage = null;
            needsRefresh = true;
            return;
        }
        if (currentTab == TAB_BOARD) {
            if (id >= BTN_RUNE_BASE && id < BTN_RUNE_BASE + MiniBoardGame.Rune.values().length) {
                selectedRune = MiniBoardGame.Rune.values()[id - BTN_RUNE_BASE];
                needsRefresh = true;
            } else if (id == BTN_DIR) {
                riftDir = riftDir.next();
                needsRefresh = true;
            } else if (id == BTN_MODE_PUZZLE) {
                SHARED_GAME.loadPuzzle(SHARED_GAME.getCurrentPuzzleIndex());
                needsRefresh = true;
            } else if (id == BTN_NEXT_PUZZLE) {
                SHARED_GAME.nextPuzzle();
                needsRefresh = true;
            } else if (id == BTN_MODE_ENDLESS) {
                SHARED_GAME.startEndless(System.nanoTime());
                needsRefresh = true;
            } else if (id == BTN_RESET) {
                SHARED_GAME.reset();
                needsRefresh = true;
            } else if (id >= BTN_RELIC_BASE && id < BTN_RELIC_BASE + 3) {
                SHARED_GAME.chooseRelic(id - BTN_RELIC_BASE);
                needsRefresh = true;
            }
        } else if (currentTab == TAB_ABOUT && id >= BTN_LINK_BASE && id < BTN_LINK_BASE + LINK_URLS.length) {
            int idx = id - BTN_LINK_BASE;
            pendingUrl = LINK_URLS[idx];
            mc.displayGuiScreen(new GuiConfirmOpenLink(this, pendingUrl, idx, true));
        }
    }

    @Override
    public void confirmClicked(boolean result, int id) {
        if (result && pendingUrl != null) {
            openExternalUrl(pendingUrl);
        }
        pendingUrl = null;
        mc.displayGuiScreen(this);
    }

    private void openExternalUrl(String url) {
        try {
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().browse(new URI(url));
                statusMessage = "已嘗試開啟外部連結。";
            } else {
                statusMessage = "無法開啟瀏覽器，請手動前往：" + url;
            }
        } catch (Exception ex) {
            statusMessage = "無法開啟瀏覽器，請手動前往：" + url;
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) {
        super.mouseClicked(mouseX, mouseY, mouseButton);
        if (currentTab == TAB_BOARD && mouseButton == 0) {
            int boardSizePx = MiniBoardGame.SIZE * cellSize;
            if (mouseX >= boardLeft && mouseX < boardLeft + boardSizePx && mouseY >= boardTop && mouseY < boardTop + boardSizePx) {
                int gx = (mouseX - boardLeft) / cellSize;
                int gy = (mouseY - boardTop) / cellSize;
                SHARED_GAME.castRune(selectedRune, gx, gy, riftDir);
                needsRefresh = true;
            }
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        if (keyCode == Keyboard.KEY_ESCAPE) {
            mc.displayGuiScreen(parentScreen);
            return;
        }
        super.keyTyped(typedChar, keyCode);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        if (needsRefresh) {
            needsRefresh = false;
            initGui();
        }
        drawDefaultBackground();
        int topPad = compact ? 3 : 8;
        int botPad = compact ? 4 : 10;
        drawRect(panelLeft - 4, topPad, panelLeft + panelWidth + 4, height - botPad, 0xCC111622);

        if (currentTab == TAB_BOARD) {
            drawBoardTab();
        } else if (currentTab == TAB_CODEX) {
            drawCodexTab();
        } else {
            drawAboutTab();
        }
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    private void drawBoardTab() {
        String header;
        if (SHARED_GAME.getMode() == MiniBoardGame.Mode.PUZZLE) {
            MiniBoardGame.PuzzleSpec spec = MiniBoardGame.getPuzzleSpec(SHARED_GAME.getCurrentPuzzleIndex());
            header = spec.title + " | AP " + SHARED_GAME.getAp() + " | 步數 " + SHARED_GAME.getMovesUsed() + "/" + spec.parMoves;
        } else {
            header = "無盡第 " + SHARED_GAME.getWave() + " 波 | AP " + SHARED_GAME.getAp() + " | 分數 " + SHARED_GAME.getScore() + " | 連段 " + SHARED_GAME.getCombo();
        }
        int maxTextW = panelWidth - 16;
        drawString(fontRendererObj, fitText(header, maxTextW), panelLeft + 10, compact ? 27 : 42, 0xFFD966);

        for (int y = 0; y < MiniBoardGame.SIZE; y++) {
            for (int x = 0; x < MiniBoardGame.SIZE; x++) {
                int px = boardLeft + x * cellSize;
                int py = boardTop + y * cellSize;
                MiniBoardGame.Tile tile = SHARED_GAME.getTile(x, y);
                drawRect(px, py, px + cellSize - 1, py + cellSize - 1, tileColor(tile));
                drawCenteredString(fontRendererObj, tileGlyph(tile), px + cellSize / 2, py + (compact ? 1 : 3), 0xDDDDDD);

                MiniBoardGame.Enemy enemy = SHARED_GAME.getEnemyAt(x, y);
                if (enemy != null) {
                    int badgeColor = enemy.isFrozen() ? 0xFF3DA5D9 : (enemy.isBurning() ? 0xFFE65C00 : 0xFFC0392B);
                    drawRect(px + 2, py + cellSize / 2, px + cellSize - 3, py + cellSize - 2, badgeColor);
                    drawCenteredString(fontRendererObj, String.valueOf(enemy.getHp()), px + cellSize / 2, py + cellSize / 2 + 1, 0xFFFFFF);
                }
            }
        }

        int logY = boardTop + MiniBoardGame.SIZE * cellSize + (compact ? 5 : 6);
        String logLine = "狀態:" + SHARED_GAME.getStatus().name() + " | " + SHARED_GAME.getLastEvent();
        drawString(fontRendererObj, fitText(logLine, maxTextW), panelLeft + 10, logY, 0x8CE99A);

        int relicTextY = logY + (compact ? 34 : 42);
        if (!SHARED_GAME.getOwnedRelics().isEmpty()) {
            StringBuilder sb = new StringBuilder("遺物: ");
            for (MiniBoardGame.Relic r : SHARED_GAME.getOwnedRelics()) {
                sb.append(r.getDisplayName()).append(" ");
            }
            drawString(fontRendererObj, fitText(sb.toString(), maxTextW), panelLeft + 10, relicTextY, 0xA5D8FF);
        }
        int hintY = logY + (compact ? 46 : 56);
        if (hintY + 9 < height - 4) {
            drawString(fontRendererObj, fitText("點擊棋盤格施放符印；界躍依右側方向震退。", maxTextW), panelLeft + 10, hintY, 0xAAAAAA);
        }
    }

    private void drawCodexTab() {
        int x = panelLeft + 12;
        int y = compact ? 29 : 46;
        int step = compact ? 11 : 14;
        int maxTextW = panelWidth - 20;
        drawString(fontRendererObj, "六大元素連鎖反應", x, y, 0xFFD966);
        y += compact ? 12 : 16;
        String[] reactions = new String[]{
            "1. 野火蔓延: 烈焰 + 草叢 -> 連鎖灼燒",
            "2. 荊棘燃爆: 烈焰 + 荊棘 -> 範圍高傷引爆",
            "3. 寒霜碎裂: 寒霜 + 潮濕/已凍 -> 凍結碎裂爆擊",
            "4. 蒸氣雲幕: 火遇水 / 霜滅火 -> 蒸氣遮蔽緩速",
            "5. 界躍墜淵: 界躍推入深淵/墜落 -> 立即擊殺",
            "6. 界躍撞牆: 界躍震退撞牆 -> 額外傷害暈眩",
        };
        for (String line : reactions) {
            drawString(fontRendererObj, fitText(line, maxTextW), x, y, 0xE9ECEF);
            y += step;
        }
        y += compact ? 6 : 10;
        drawString(fontRendererObj, "免 OP 常用指令", x, y, 0x74C0FC);
        y += compact ? 12 : 16;
        String[] cmds = new String[]{
            "/sr play       開啟 3 波浮島戰場「霜焰斷橋」",
            "/sr kit        領取 5 枚元素符印（含界躍）",
            "/sr board      開啟碎界星盤小遊戲 (或按 K)",
            "/sr pick 1|2|3 選擇波次祝福（第 2/3 波可選）",
            "/sr safe       切換開放世界地形自動復原",
            "/sr about      查看版本資訊與生態連結",
        };
        for (String line : cmds) {
            drawString(fontRendererObj, fitText(line, maxTextW), x, y, 0xCED4DA);
            y += step;
        }
    }

    private void drawAboutTab() {
        drawCenteredString(fontRendererObj, "Shattered Realms (碎界) v" + SrConstants.VERSION, panelLeft + panelWidth / 2, compact ? 29 : 44, 0xFFD966);
        drawCenteredString(fontRendererObj, "免 OP · 5 元素符印 · 波次祝福 · 獨立星盤", panelLeft + panelWidth / 2, compact ? 41 : 58, 0xADB5BD);
        if (statusMessage != null) {
            int msgY = (compact ? 58 : 76) + LINK_LABELS.length * (compact ? 22 : 26) + 4;
            drawCenteredString(fontRendererObj, fitText(statusMessage, panelWidth - 16), panelLeft + panelWidth / 2, Math.min(msgY, height - 16), 0xFFD8A8);
        }
    }

    private String fitText(String text, int maxWidth) {
        if (fontRendererObj == null || text == null || fontRendererObj.getStringWidth(text) <= maxWidth) {
            return text == null ? "" : text;
        }
        String ellipsis = "...";
        int target = Math.max(8, maxWidth - fontRendererObj.getStringWidth(ellipsis));
        return fontRendererObj.trimStringToWidth(text, target) + ellipsis;
    }

    private int tileColor(MiniBoardGame.Tile tile) {
        switch (tile) {
            case GRASS: return 0xFF2E6F40;
            case WATER: return 0xFF1F5F8B;
            case ICE: return 0xFF74C0FC;
            case WALL: return 0xFF5C677D;
            case VINE: return 0xFF40916C;
            case BURNING_VINE: return 0xFFB04124;
            case FIRE: return 0xFFD9480F;
            case STEAM: return 0xFF868E96;
            case CHASM: return 0xFF111118;
            default: return 0xFF2B303A;
        }
    }

    private String tileGlyph(MiniBoardGame.Tile tile) {
        switch (tile) {
            case GRASS: return "草";
            case WATER: return "水";
            case ICE: return "冰";
            case WALL: return "牆";
            case VINE: return "棘";
            case BURNING_VINE: return "爆";
            case FIRE: return "火";
            case STEAM: return "霧";
            case CHASM: return "淵";
            default: return "·";
        }
    }
}
