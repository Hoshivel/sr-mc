# 平台發布文案包與 Phase 2 路線圖

本文件整理 `sr-mc` v0.1.0 上架 **Modrinth**、**CurseForge**、**Planet Minecraft**、**MCMOD 百科** 與 **GitHub Releases** 可直接貼用的文案與中繼資料，並記錄未來若要升級為原生 Java 多載入器模組的 Phase 2 規劃。

> **上架前提醒**：請先完成真實 Minecraft Java 客戶端（至少 `1.21.1`、`1.21.5`、`1.21.11` 與 `26.1+` 各一）與 Fabric / NeoForge 實機截圖與驗收，再將頁面改為公開發布。

---

## 1. 通用識別資訊

- **Project Name**: `Shattered Realms (碎界)`
- **Slug**: `sr-mc` / `shattered-realms-mc`
- **License**: `Apache-2.0`
- **Source Code**: `https://github.com/Hoshivel/sr-mc`
- **Issue Tracker**: `https://github.com/Hoshivel/sr-mc/issues`
- **Website**: `https://sr.hoshivel.com/?utm_source=sr_mc`
- **Web Demo**: `https://demo.sr.hoshivel.com/?utm_source=sr_mc`
- **Supported Versions**: `1.21–1.21.4`、`1.21.5–1.21.8`、`1.21.9–1.21.11`、`26.1–26.4`

### 載入器與格式相容表

| 版本區間 | `pack.mcmeta` | Data Pack (`.zip`) | Fabric | Quilt | Forge | NeoForge |
| --- | --- | --- | --- | --- | --- | --- |
| `1.21–1.21.4` | `pack_format: 48`, `supported_formats: [48, 61]` | 無前置 | 需 `fabric-api` (`>=1.21 <=1.21.4`) | 需 `quilted_fabric_api` (`>=1.21 <=1.21.1`) | `lowcodefml` (`[1.21,1.21.5)`) | `lowcodefml` (`[1.21,1.21.5)`) |
| `1.21.5–1.21.8` | `pack_format: 71`, `supported_formats: [71, 81]` | 無前置 | 需 `fabric-api` (`>=1.21.5 <=1.21.8`) | 不提供（QFAPI 僅支援至 `1.21.1`） | `lowcodefml` (`[1.21.5,1.21.9)`) | `lowcodefml` (`[1.21.5,1.21.9)`) |
| `1.21.9–1.21.11` | `min_format: 88`, `max_format: 94` | 無前置 | 需 `fabric-api` (`>=1.21.9 <=1.21.11`) | 不提供（QFAPI 僅支援至 `1.21.1`） | `lowcodefml` (`[1.21.9,1.22)`) | 省略 `lowcodefml` (`[1.21.9,1.22)`) |
| `26.1–26.4` | `min_format: 101`, `max_format: 129` | 無前置 | 需 `fabric-api` (`>=26.1 <26.5`) | 不提供（QFAPI 自 26.1 停更） | `lowcodefml` (`[26.1,26.5)`) | 省略 `lowcodefml` (`[26.1,26.5)`) |

> **驗證範圍說明**：目前所有區間皆為「靜態封裝與離線模擬驗證通過」，尚未在真實 Minecraft Java 客戶端或伺服器啟動實測。

---

## 2. Modrinth Listing Kit

- **Categories**: `game-mechanics`, `combat`, `minigame`
- **Loaders**: `datapack`, `fabric`, `forge`, `neoforge`（僅 `mc1.21-1.21.4` 產物額外標記 `quilt`）
- **Client / Server**: `optional` client / `required` server (Data Pack logic runs server-side; zero custom assets required on client)
- **Dependencies** (Fabric / Quilt JAR only): `fabric-api` (required on Fabric) / `quilted_fabric_api` (Quilt `1.21–1.21.1` only; omitted on later bands)
- **Summary (<= 160 chars)**:
  `Zero-setup elemental terrain tactics in Minecraft Java: 4 runes, elemental combos, and an instant 3-wave floating arena. No OP or resource pack needed.`
- **Description Body**:

```markdown
**Shattered Realms (碎界)** brings fast, zero-setup elemental terrain tactics straight into Minecraft Java Edition (1.21–26.4).

### Instant Play (No OP, No `/gamerule` Changes)
- Click **[▶ 立即試玩浮島戰場]** in chat or run `/trigger sr_play` to verify sky clearance and summon the **Frostfire Crossing** floating island for 3 escalating waves (auto-cleans and returns 5s after victory, with `[再玩一局]` / `[立即返回]`).
- Click **[⚔ 領取4元素符印]** or run `/trigger sr_kit` to test the 4 runes anywhere in your world (terrain-safe auto-restore is ON by default; toggle with `/trigger sr_safe`).
- Click **[立即返回]** or run `/trigger sr_leave` to clean up arena-owned blocks/markers and return to your saved coordinates.

### 4 Elemental Runes & Reactions
- **Flame Rune (赤焰)**: Ignites grass/leaves/moss into a 3-ring spreading wildfire, vaporizes water into steam clouds (cools back to water), melts ice/snow (native ice/snow auto-restores in safe/arena mode), and detonates Vine-primed mobs (**Vine Burn**).
- **Frost Rune (白棠)**: Freezes 3×3 water into a crossing bridge, extinguishes fire/magma into steam, stacks Frost to **Freeze** targets, and triggers **Shatter** bonus damage.
- **Wall Rune (碎界)**: Raises a 3×3 temporary stone brick wall perpendicular to your facing direction (auto-clears after 12s).
- **Vine Rune (青蘿)**: Erupts a thorny moss patch that roots and poisons enemies, priming them for **Vine Burn**.

### Downloads
- `.zip` — Vanilla, Realms, Paper, Spigot, Purpur, Folia (`world/datapacks/`)
- `.jar` — Fabric (with Fabric API), Quilt 1.21–1.21.1 only (with Quilted Fabric API), Forge & NeoForge (`mods/`)
```

---

## 3. CurseForge Listing Kit

- **Project Type**: 雙軌上傳（`Data Packs` 分類放 `*-datapack.zip`；`Mods` 分類放 `*-universal-mod.jar`）
- **Primary Categories**: `Combat` / `Minigames` / `Adventure and RPG`
- **Short Description**:
  `Zero-setup elemental terrain tactics with 4 runes, Frost/Flame/Vine combos, and an instant 3-wave floating arena. Works on Vanilla & all major loaders.`
- **Release Notes Template (`v0.1.0`)**:
  - Initial public release covering `1.21–1.21.4`, `1.21.5–1.21.8`, `1.21.9–1.21.11`, and `26.1–26.4`.
  - Ships 8 deterministic archives: 4 `.zip` Data Packs and 4 multi-loader `.jar` builds (`Fabric`, `Forge`, `NeoForge`, plus `Quilt` on `1.21–1.21.1`).
  - Zero-OP `/trigger` UX, terrain-safe auto-restore mode (including native ice/snow restoration), and no `/gamerule` modifications.
  - Note: automated build, static validation, and offline arena coordinate simulations passed; live in-game test feedback is welcome via GitHub Issues.

---

## 4. Planet Minecraft Listing Kit

- **Section**: Data Packs (`1.21+`)
- **Title**: `Shattered Realms (碎界) — Elemental Terrain Tactics & Instant Arena [1.21–26.4]`
- **Tags**: `tactics`, `elemental`, `arena`, `magic`, `combat`, `multiplayer`, `datapack`, `no-resource-pack`
- **Highlight Copy**:
  `Drop it in, click chat, fight! Turn grass into spreading wildfire, freeze rivers mid-fight, raise instant stone walls, and detonate vine-snared foes — all with zero OP, zero resource pack, and automatic terrain restoration.`

---

## 5. MCMOD 百科（MC 百科）收錄摘要

- **中文名稱**：碎界（Shattered Realms）
- **英文名稱**：Shattered Realms
- **運作方式**：資料包（`.zip`）／ 通用多載入器模組包（`.jar`，Fabric 需 `fabric-api`；Quilt 僅 `1.21–1.21.1` 需 `quilted_fabric_api`；Forge 與 NeoForge `1.21–1.21.8` 走 `lowcodefml`，NeoForge `1.21.9+` 省略已棄用的 `modLoader`／`loaderVersion`）
- **支援版本**：Java 版 `1.21–1.21.4`、`1.21.5–1.21.8`、`1.21.9–1.21.11`、`26.1–26.4`
- **一句話介紹**：免 OP、免資源包、零設定的元素地形戰術資料包，內建 4 種元素符印與可自動清除的 3 波「霜焰斷橋」浮島戰場。
- **特色標籤**：`戰鬥`、`關卡／競技場`、`原版增強`、`免指令權限`
- **備註**：開源授權 Apache-2.0；`1.21.5+` 版本自動啟用原生物品模型覆寫（`item_model`），無需安裝資源包即可辨識四種符印外觀。

---

## 6. GitHub Releases 文案範本

推送 `v0.1.0` 標籤後，`.github/workflows/release.yml` 會自動建置並上傳 `dist/*` 至 GitHub Release。建議補充說明：

- 依 Minecraft Java 版本挑選對應檔案：`1.21–1.21.4`、`1.21.5–1.21.8`、`1.21.9–1.21.11`、`26.1–26.4`。
- 原版／Realms／Paper／Purpur 選 `*-datapack.zip`；Fabric／Quilt（僅 `1.21–1.21.1`）／Forge／NeoForge 選 `*-universal-mod.jar`。
- 可透過隨附 `SHA256SUMS.txt` 與 `manifest.json` 核對雜湊值、格式區間與載入器需求。
- 已知狀態：v0.1.0 已通過決定性封裝、靜態語法／跨版本／公開邊界驗證與浮島座標模擬；實機遊玩驗證尚待進行。

---

## 7. Phase 2：原生 Java 多載入器模組路線圖

v0.1.0 以「零 Java 相依、最小安裝門檻、單一來源跨 1.21–26.4」為目標。若未來希望支援更深的遊戲體驗，可評估切入 **Phase 2（Architectury / Stonecutter 原生 Java 專案）**：

1. **獨立客戶端 HUD 與冷卻環**：以渲染層繪製元素附著圖示（寒霜層數、燃燒、荊棘）、反應連擊提示與技能冷卻條，取代純 actionbar 文字。
2. **自訂方塊與實體**：新增真實蒸氣雲方塊、元素投射物實體、專屬音效與粒子，消除 `marker` 計時輪詢開銷。
3. **伺服器端設定檔與區域保護整合**：提供原生設定檔管理傷害、冷卻與地形復原策略，並支援主流領地／權限外掛。
4. **Folia 原生排程器適配**：透過區域排程 API 完整支援多執行緒伺服器上的浮島戰場生成與清理。
5. **雙軌並存策略**：持續保留輕量 Data Pack 供 Vanilla 與 Realms 玩家使用，原生多載入器 Mod 作為進階體驗分支。
