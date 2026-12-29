# 平台發布文案包與 Phase 2 路線圖

本文件整理 `sr-mc` v0.1.0 上架 **Modrinth**、**CurseForge**、**Planet Minecraft**、**MCMOD 百科** 與 **GitHub Releases** 可直接貼用的文案與中繼資料，並記錄未來若要升級為原生 Java 多載入器模組的 Phase 2 規劃。

> **上架前提醒**：請先完成真實 Minecraft Java 客戶端（至少 `1.21.1`、`1.21.5` 與最新 `1.21.9+`/`26.x` 各一）與 Fabric / NeoForge 實機截圖與驗收，再將頁面改為公開發布。

---

## 1. 通用識別資訊

- **Project Name**: `Shattered Realms (碎界)`
- **Slug**: `sr-mc` / `shattered-realms-mc`
- **License**: `Apache-2.0`
- **Source Code**: `https://github.com/Hoshivel/sr-mc`
- **Issue Tracker**: `https://github.com/Hoshivel/sr-mc/issues`
- **Website**: `https://sr.hoshivel.com/?utm_source=sr_mc`
- **Web Demo**: `https://demo.sr.hoshivel.com/?utm_source=sr_mc`
- **Supported Versions**: `1.21`, `1.21.1`, `1.21.2`, `1.21.3`, `1.21.4`, `1.21.5`, `1.21.6`, `1.21.7`, `1.21.8`, `1.21.9+`, `26.x`

---

## 2. Modrinth Listing Kit

- **Categories**: `game-mechanics`, `combat`, `minigame`
- **Loaders**: `datapack`, `fabric`, `quilt`, `forge`, `neoforge`
- **Client / Server**: `optional` client / `required` server (Data Pack logic runs server-side; zero custom assets required on client)
- **Dependencies** (Fabric / Quilt JAR only): `fabric-api` (`optional` for universal archive listing, required on Fabric) / `quilted_fabric_api` (Quilt)
- **Summary (<= 160 chars)**:
  `Zero-setup elemental terrain tactics in Minecraft Java: 4 runes, elemental combos, and an instant 3-wave floating arena. No OP or resource pack needed.`
- **Description Body**:

```markdown
**Shattered Realms (碎界)** brings fast, zero-setup elemental terrain tactics straight into Minecraft Java Edition (1.21–26.x).

### Instant Play (No OP, No `/gamerule` Changes)
- Click **[▶ 立即試玩浮島戰場]** in chat or run `/trigger sr_play` to summon the **Frostfire Crossing** floating island and face 3 escalating waves.
- Click **[⚔ 領取4元素符印]** or run `/trigger sr_kit` to test the 4 runes anywhere in your world (terrain-safe auto-restore is ON by default; toggle with `/trigger sr_safe`).
- Click **[離開戰場]** or run `/trigger sr_leave` to clean up all arena blocks and return to your saved coordinates.

### 4 Elemental Runes & Reactions
- **Flame Rune (赤焰)**: Ignites grass/leaves/moss into a 3-ring spreading wildfire, vaporizes water into steam clouds (cools back to water), melts ice, and detonates Vine-primed mobs (**Vine Burn**).
- **Frost Rune (白棠)**: Freezes 3×3 water into a crossing bridge, extinguishes fire/magma into steam, stacks Frost to **Freeze** targets, and triggers **Shatter** bonus damage.
- **Wall Rune (碎界)**: Raises a 3×3 temporary stone brick wall perpendicular to your facing direction (auto-clears after 12s).
- **Vine Rune (青蘿)**: Erupts a thorny moss patch that roots and poisons enemies, priming them for **Vine Burn**.

### Downloads
- `.zip` — Vanilla, Realms, Paper, Spigot, Purpur, Folia (`world/datapacks/`)
- `.jar` — Fabric (with Fabric API), Quilt (with Quilted Fabric API), Forge & NeoForge (`mods/`)
```

---

## 3. CurseForge Listing Kit

- **Project Type**: 雙軌上傳（`Data Packs` 分類放 `*-datapack.zip`；`Mods` 分類放 `*-universal-mod.jar`）
- **Primary Categories**: `Combat` / `Minigames` / `Adventure and RPG`
- **Short Description**:
  `Zero-setup elemental terrain tactics with 4 runes, Frost/Flame/Vine combos, and an instant 3-wave floating arena. Works on Vanilla & all major loaders.`
- **Release Notes Template (`v0.1.0`)**:
  - Initial public release covering `1.21–1.21.4`, `1.21.5–1.21.8`, and `1.21.9–26.x`.
  - Ships deterministic `.zip` Data Packs and universal multi-loader `.jar` builds (`Fabric`, `Quilt`, `Forge`, `NeoForge`).
  - Zero-OP `/trigger` UX, terrain-safe auto-restore mode, and no `/gamerule` modifications.
  - Note: automated build and strict static validation passed; live in-game test feedback is welcome via GitHub Issues.

---

## 4. Planet Minecraft Listing Kit

- **Section**: Data Packs (`1.21+`)
- **Title**: `Shattered Realms (碎界) — Elemental Terrain Tactics & Instant Arena [1.21–26.x]`
- **Tags**: `tactics`, `elemental`, `arena`, `magic`, `combat`, `multiplayer`, `datapack`, `no-resource-pack`
- **Highlight Copy**:
  `Drop it in, click chat, fight! Turn grass into spreading wildfire, freeze rivers mid-fight, raise instant stone walls, and detonate vine-snared foes — all with zero OP, zero resource pack, and automatic terrain restoration.`

---

## 5. MCMOD 百科（MC 百科）收錄摘要

- **中文名稱**：碎界（Shattered Realms）
- **英文名稱**：Shattered Realms
- **運作方式**：資料包（`.zip`）／ 通用多載入器模組包（`.jar`，Fabric / Quilt 需對應 API，Forge / NeoForge 走 `lowcodefml`）
- **支援版本**：Java 版 `1.21–1.21.4`、`1.21.5–1.21.8`、`1.21.9–26.x`
- **一句話介紹**：免 OP、免資源包、零設定的元素地形戰術資料包，內建 4 種元素符印與可自動清除的 3 波「霜焰斷橋」浮島戰場。
- **特色標籤**：`戰鬥`、`關卡／競技場`、`原版增強`、`免指令權限`
- **備註**：開源授權 Apache-2.0；`1.21.5+` 版本自動啟用原生物品模型覆寫（`item_model`），無需安裝資源包即可辨識四種符印外觀。

---

## 6. GitHub Releases 文案範本

推送 `v0.1.0` 標籤後，`.github/workflows/release.yml` 會自動建置並上傳 `dist/*` 至 GitHub Release。建議補充說明：

- 依 Minecraft Java 版本挑選對應檔案：`1.21–1.21.4`、`1.21.5–1.21.8`、`1.21.9–26.x`。
- 原版／Realms／Paper／Purpur 選 `*-datapack.zip`；Fabric／Quilt／Forge／NeoForge 選 `*-universal-mod.jar`。
- 可透過隨附 `SHA256SUMS.txt` 核對雜湊值。
- 已知狀態：v0.1.0 已通過決定性封裝與靜態語法／跨版本／公開邊界驗證；實機遊玩驗證持續進行中。

---

## 7. Phase 2：原生 Java 多載入器模組路線圖

v0.1.0 以「零 Java 相依、最小安裝門檻、單一來源跨 1.21–26.x」為目標。若未來希望支援更深的遊戲體驗，可評估切入 **Phase 2（Architectury / Stonecutter 原生 Java 專案）**：

1. **獨立客戶端 HUD 與冷卻環**：以渲染層繪製元素附著圖示（寒霜層數、燃燒、荊棘）、反應連擊提示與技能冷卻條，取代純 actionbar 文字。
2. **自訂方塊與實體**：新增真實蒸氣雲方塊、元素投射物實體、專屬音效與粒子，消除 `marker` 計時輪詢開銷。
3. **伺服器端設定檔與區域保護整合**：提供原生設定檔管理傷害、冷卻與地形復原策略，並支援主流領地／權限外掛。
4. **Folia 原生排程器適配**：透過區域排程 API 完整支援多執行緒伺服器上的浮島戰場生成與清理。
5. **雙軌並存策略**：持續保留輕量 Data Pack 供 Vanilla 與 Realms 玩家使用，原生多載入器 Mod 作為進階體驗分支。
