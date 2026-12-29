package com.hoshivel.srmc.forge1165;

import com.hoshivel.srmc.core.MiniBoardGame;
import com.hoshivel.srmc.core.SrConstants;
import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.gui.screen.ConfirmOpenLinkScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.util.Util;
import net.minecraft.util.text.StringTextComponent;

import java.util.List;

/**
 * Standalone Shattered Astrolabe (碎界星盤) Screen for Forge 1.16.5 (official Mojang mappings).
 * Responsive down to 427x240 (default 854x480 @ GUI scale 2).
 */
public class ShatteredBoardScreen extends Screen {
    private static final int TAB_BOARD = 0;
    private static final int TAB_CODEX = 1;
    private static final int TAB_ABOUT = 2;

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

    private final Screen parentScreen;
    private int currentTab = TAB_BOARD;
    private MiniBoardGame.Rune selectedRune = MiniBoardGame.Rune.FLAME;
    private MiniBoardGame.Direction riftDir = MiniBoardGame.Direction.EAST;

    private boolean compact;
    private int panelWidth;
    private int panelLeft;
    private int boardLeft;
    private int boardTop;
    private int cellSize = 24;

    public ShatteredBoardScreen() {
        this(null);
    }

    public ShatteredBoardScreen(Screen parentScreen) {
        super(new StringTextComponent("Shattered Realms · 碎界星盤"));
        this.parentScreen = parentScreen;
    }

    @Override
    protected void init() {
        buttons.clear();
        children.clear();
        compact = height < 275;
        panelWidth = Math.min(360, Math.max(300, width - 16));
        panelLeft = (width - panelWidth) / 2;
        int tabY = compact ? 6 : 12;
        int btnH = compact ? 18 : 20;

        Button t0 = addButton(new Button(panelLeft, tabY, 102, btnH, new StringTextComponent("▶ 碎界星盤"), b -> {
            currentTab = TAB_BOARD;
            init();
        }));
        Button t1 = addButton(new Button(panelLeft + 105, tabY, 102, btnH, new StringTextComponent("✦ 元素圖鑑"), b -> {
            currentTab = TAB_CODEX;
            init();
        }));
        Button t2 = addButton(new Button(panelLeft + 210, tabY, 108, btnH, new StringTextComponent("關於 & 導航"), b -> {
            currentTab = TAB_ABOUT;
            init();
        }));
        addButton(new Button(panelLeft + panelWidth - 38, tabY, 38, btnH, new StringTextComponent("關閉"), b -> onClose()));
        t0.active = currentTab != TAB_BOARD;
        t1.active = currentTab != TAB_CODEX;
        t2.active = currentTab != TAB_ABOUT;

        if (currentTab == TAB_BOARD) {
            cellSize = compact ? 20 : 24;
            boardLeft = panelLeft + 10;
            boardTop = compact ? 38 : 58;
            int rowStep = compact ? 20 : 22;

            int sideX = boardLeft + MiniBoardGame.SIZE * cellSize + 14;
            MiniBoardGame.Rune[] runes = MiniBoardGame.Rune.values();
            for (int i = 0; i < runes.length; i++) {
                final MiniBoardGame.Rune r = runes[i];
                Button rb = addButton(new Button(sideX, boardTop + i * rowStep, 92, btnH, new StringTextComponent(r.getDisplayName()), b -> {
                    selectedRune = r;
                    init();
                }));
                rb.active = selectedRune != r;
            }
            int rightX = sideX + 96;
            int rightW = Math.min(82, panelLeft + panelWidth - 6 - rightX);
            addButton(new Button(rightX, boardTop, rightW, btnH, new StringTextComponent("謎題模式"), b -> {
                SHARED_GAME.loadPuzzle(SHARED_GAME.getCurrentPuzzleIndex());
                init();
            }));
            addButton(new Button(rightX, boardTop + rowStep, rightW, btnH, new StringTextComponent("下一謎題"), b -> {
                SHARED_GAME.nextPuzzle();
                init();
            }));
            addButton(new Button(rightX, boardTop + 2 * rowStep, rightW, btnH, new StringTextComponent("無盡挑戰"), b -> {
                SHARED_GAME.startEndless(System.nanoTime());
                init();
            }));
            addButton(new Button(rightX, boardTop + 3 * rowStep, rightW, btnH, new StringTextComponent("重開"), b -> {
                SHARED_GAME.reset();
                init();
            }));
            addButton(new Button(rightX, boardTop + 4 * rowStep, rightW, btnH, new StringTextComponent("方向:" + riftDir.label), b -> {
                riftDir = riftDir.next();
                init();
            }));

            if (SHARED_GAME.getStatus() == MiniBoardGame.Status.DRAFT) {
                List<MiniBoardGame.Relic> offers = SHARED_GAME.getPendingRelics();
                int relicY = boardTop + MiniBoardGame.SIZE * cellSize + (compact ? 17 : 22);
                int relicW = Math.max(88, (panelWidth - 28) / 3);
                for (int i = 0; i < offers.size(); i++) {
                    final int idx = i;
                    addButton(new Button(
                        panelLeft + 10 + i * (relicW + 4),
                        relicY,
                        relicW,
                        btnH,
                        new StringTextComponent(fitText("選:" + offers.get(i).getDisplayName(), relicW - 6)),
                        b -> {
                            SHARED_GAME.chooseRelic(idx);
                            init();
                        }
                    ));
                }
            }
        } else if (currentTab == TAB_ABOUT) {
            int startY = compact ? 58 : 76;
            int stepY = compact ? 22 : 26;
            int btnW = Math.min(260, panelWidth - 40);
            int btnX = panelLeft + (panelWidth - btnW) / 2;
            for (int i = 0; i < LINK_LABELS.length; i++) {
                final String url = LINK_URLS[i];
                addButton(new Button(btnX, startY + i * stepY, btnW, btnH, new StringTextComponent(LINK_LABELS[i]), b -> {
                    if (minecraft != null) {
                        minecraft.setScreen(new ConfirmOpenLinkScreen(confirmed -> {
                            if (confirmed) {
                                Util.getPlatform().openUri(url);
                            }
                            minecraft.setScreen(this);
                        }, url, true));
                    }
                }));
            }
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        if (currentTab != TAB_BOARD || button != 0) {
            return false;
        }
        int boardSizePx = MiniBoardGame.SIZE * cellSize;
        if (mouseX >= boardLeft && mouseX < boardLeft + boardSizePx && mouseY >= boardTop && mouseY < boardTop + boardSizePx) {
            int gx = (int) ((mouseX - boardLeft) / cellSize);
            int gy = (int) ((mouseY - boardTop) / cellSize);
            SHARED_GAME.castRune(selectedRune, gx, gy, riftDir);
            init();
            return true;
        }
        return false;
    }

    @Override
    public void onClose() {
        if (minecraft != null) {
            minecraft.setScreen(parentScreen);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(MatrixStack matrixStack, int mouseX, int mouseY, float partialTicks) {
        renderBackground(matrixStack);
        int topPad = compact ? 3 : 8;
        int botPad = compact ? 4 : 10;
        fill(matrixStack, panelLeft - 4, topPad, panelLeft + panelWidth + 4, height - botPad, 0xCC111622);

        if (currentTab == TAB_BOARD) {
            renderBoardTab(matrixStack);
        } else if (currentTab == TAB_CODEX) {
            renderCodexTab(matrixStack);
        } else {
            renderAboutTab(matrixStack);
        }
        super.render(matrixStack, mouseX, mouseY, partialTicks);
    }

    private void renderBoardTab(MatrixStack ms) {
        String header;
        if (SHARED_GAME.getMode() == MiniBoardGame.Mode.PUZZLE) {
            MiniBoardGame.PuzzleSpec spec = MiniBoardGame.getPuzzleSpec(SHARED_GAME.getCurrentPuzzleIndex());
            header = spec.title + " | AP " + SHARED_GAME.getAp() + " | 步數 " + SHARED_GAME.getMovesUsed() + "/" + spec.parMoves;
        } else {
            header = "無盡第 " + SHARED_GAME.getWave() + " 波 | AP " + SHARED_GAME.getAp() + " | 分數 " + SHARED_GAME.getScore() + " | 連段 " + SHARED_GAME.getCombo();
        }
        int maxTextW = panelWidth - 16;
        drawString(ms, font, fitText(header, maxTextW), panelLeft + 10, compact ? 27 : 42, 0xFFD966);

        for (int y = 0; y < MiniBoardGame.SIZE; y++) {
            for (int x = 0; x < MiniBoardGame.SIZE; x++) {
                int px = boardLeft + x * cellSize;
                int py = boardTop + y * cellSize;
                MiniBoardGame.Tile tile = SHARED_GAME.getTile(x, y);
                fill(ms, px, py, px + cellSize - 1, py + cellSize - 1, tileColor(tile));
                drawCenteredString(ms, font, tileGlyph(tile), px + cellSize / 2, py + (compact ? 1 : 3), 0xDDDDDD);

                MiniBoardGame.Enemy enemy = SHARED_GAME.getEnemyAt(x, y);
                if (enemy != null) {
                    int badgeColor = enemy.isFrozen() ? 0xFF3DA5D9 : (enemy.isBurning() ? 0xFFE65C00 : 0xFFC0392B);
                    fill(ms, px + 2, py + cellSize / 2, px + cellSize - 3, py + cellSize - 2, badgeColor);
                    drawCenteredString(ms, font, String.valueOf(enemy.getHp()), px + cellSize / 2, py + cellSize / 2 + 1, 0xFFFFFF);
                }
            }
        }

        int logY = boardTop + MiniBoardGame.SIZE * cellSize + (compact ? 5 : 6);
        String logLine = "狀態:" + SHARED_GAME.getStatus().name() + " | " + SHARED_GAME.getLastEvent();
        drawString(ms, font, fitText(logLine, maxTextW), panelLeft + 10, logY, 0x8CE99A);

        int relicTextY = logY + (compact ? 34 : 42);
        if (!SHARED_GAME.getOwnedRelics().isEmpty()) {
            StringBuilder sb = new StringBuilder("遺物: ");
            for (MiniBoardGame.Relic r : SHARED_GAME.getOwnedRelics()) {
                sb.append(r.getDisplayName()).append(" ");
            }
            drawString(ms, font, fitText(sb.toString(), maxTextW), panelLeft + 10, relicTextY, 0xA5D8FF);
        }
        int hintY = logY + (compact ? 46 : 56);
        if (hintY + 9 < height - 4) {
            drawString(ms, font, fitText("點擊棋盤格施放符印；界躍依右側方向震退。", maxTextW), panelLeft + 10, hintY, 0xAAAAAA);
        }
    }

    private void renderCodexTab(MatrixStack ms) {
        int x = panelLeft + 12;
        int y = compact ? 29 : 46;
        int step = compact ? 11 : 14;
        int maxTextW = panelWidth - 20;
        drawString(ms, font, "六大元素連鎖反應", x, y, 0xFFD966);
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
            drawString(ms, font, fitText(line, maxTextW), x, y, 0xE9ECEF);
            y += step;
        }
        y += compact ? 6 : 10;
        drawString(ms, font, "免 OP 常用觸發指令（1.16.5 資料包）", x, y, 0x74C0FC);
        y += compact ? 12 : 16;
        String[] cmds = new String[]{
            "/trigger sr_play       開啟 3 波浮島戰場",
            "/trigger sr_kit        領取 5 枚元素符印（含界躍）",
            "/trigger sr_pick set N 選擇波次祝福 (第 2/3 波)",
            "/trigger sr_safe       切換開放世界地形自動復原",
            "/trigger sr_about      查看版本資訊與生態連結",
            "按 K 或 Mods -> Config 開啟碎界星盤小遊戲",
        };
        for (String line : cmds) {
            drawString(ms, font, fitText(line, maxTextW), x, y, 0xCED4DA);
            y += step;
        }
    }

    private void renderAboutTab(MatrixStack ms) {
        drawCenteredString(ms, font, "Shattered Realms (碎界) v" + SrConstants.VERSION, panelLeft + panelWidth / 2, compact ? 29 : 44, 0xFFD966);
        drawCenteredString(ms, font, "免 OP · 5 元素符印 · 波次祝福 · 獨立星盤", panelLeft + panelWidth / 2, compact ? 41 : 58, 0xADB5BD);
    }

    private String fitText(String text, int maxWidth) {
        if (font == null || text == null || font.width(text) <= maxWidth) {
            return text == null ? "" : text;
        }
        String ellipsis = "...";
        int target = Math.max(8, maxWidth - font.width(ellipsis));
        return font.plainSubstrByWidth(text, target) + ellipsis;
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
