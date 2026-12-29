# 平台發布文案包與路線圖（v0.3.0）

本文件整理 `sr-mc` v0.3.0 上架 **Modrinth**、**CurseForge**、**Planet Minecraft**、**MCMOD 百科** 與 **GitHub Releases** 可直接貼用的文案與中繼資料，完整涵蓋 **經典低版本下沉市場（`1.7.10`、`1.12.2`／Cleanroom、`1.16.5`）** 與 **現代版（`1.18.2–26.4`）**。

> **上架前提醒**：請先完成真實 Minecraft Java 客戶端（建議抽驗 `1.7.10`、`1.12.2`、`1.16.5`、`1.18.2`、`1.20.1`、`1.20.4`、`1.20.6`、`1.21.1`、`1.21.5`、`1.21.11` 與 `26.1+`）截圖與實機試玩驗收，再將頁面改為公開發布。

---

## 1. 通用識別資訊

- **Project Name**: `Shattered Realms (碎界)`
- **Slug**: `sr-mc` / `shattered-realms-mc`
- **Version**: `0.3.0`
- **License**: `Apache-2.0`
- **Source Code**: `https://github.com/Hoshivel/sr-mc`
- **Issue Tracker**: `https://github.com/Hoshivel/sr-mc/issues`
- **Website**: `https://sr.hoshivel.com/?utm_source=sr_mc&utm_medium=mod_about`
- **Web Demo**: `https://demo.sr.hoshivel.com/?utm_source=sr_mc&utm_medium=mod_about`
- **Supported Versions (25 artifacts)**: `1.7.10`、`1.12.2`（含 Cleanroom）、`1.16.2–1.16.5`、`1.18.2`、`1.19–1.19.3`、`1.19.4`、`1.20–1.20.1`、`1.20.3–1.20.4`、`1.20.5–1.20.6`、`1.21–1.21.4`、`1.21.5–1.21.8`、`1.21.9–1.21.11`、`26.1–26.4`

> **驗證範圍說明**：目前所有資料包／通用 JAR 皆通過靜態封裝與離線模擬驗證，三份低版本 Forge JAR（`1.7.10`、`1.12.2`、`1.16.5`）皆通過 Java 8 實編譯與 `javap` SRG 位元組碼驗證；尚未在真實 Minecraft Java 客戶端或伺服器啟動實測。

---

## 2. Modrinth Listing Kit

- **Categories**: `game-mechanics`, `combat`, `minigame`
- **Loaders**: `datapack`, `fabric`, `forge`, `neoforge`, `quilt`（依各檔案中繼資料精準標記；`1.7.10`／`1.12.2` 僅 `forge`［`1.12.2` 另相容 Cleanroom］）
- **Client / Server**: `optional` client / `required` server（伺服器端運算即可遊玩，免強制客戶端安裝）
- **Dependencies**: `fabric-api`（Fabric JAR）、`quilted_fabric_api`（Quilt JAR）；Forge／Cleanroom／NeoForge／Data Pack 無額外前置
- **Summary (<= 160 chars)**:
  `Zero-setup elemental terrain tactics across MC 1.7.10, 1.12.2 & 1.16.5–26.4: 5 runes, wave blessings, and standalone Shattered Astrolabe GUI. No OP needed.`
- **Low-Version Highlight Copy**:
  `Still running a classic 1.7.10, 1.12.2 (Forge/Cleanroom), 1.16.5, 1.18.2, or 1.20.1 modpack? Shattered Realms ships real compiled Java 8 SRG-reobfuscated Forge mods for 1.7.10 & 1.12.2, standalone 6x6 Shattered Astrolabe board GUI (1.7.10/1.12.2/1.16.5), plus tailored builds up to 26.4!`

---

## 3. CurseForge Listing Kit

- **Project Type**: 雙軌上傳（`Data Packs` 分類放 `*-datapack.zip`；`Mods` 分類放 `*-forge-mod.jar`、`*-fabric-mod.jar` 與 `*-universal-mod.jar`）
- **Primary Categories**: `Combat` / `Minigames` / `Adventure and RPG`
- **Release Notes Template (`v0.3.0`)**:
  - **Standalone 6x6 Board Mini-Game ("Shattered Astrolabe")**: added a pure Java 8 6x6 elemental chain puzzle (6 handcrafted 1–2 move levels) and endless roguelite relic-draft engine, accessible via `K`, **Mods → Config**, or `/sr board` on Forge `1.7.10`, `1.12.2`, and `1.16.5` (strictly client-isolated).
  - **5th Rune — Rift (`界躍 · 震退符印`)**: directional knockback with wall-slam stun/damage, chasm instant-kill, and burning/vine double reactions across legacy Java mods and all 11 Data Pack eras (`wind_charge` model on `1.21.5+`).
  - **Non-blocking Wave Blessings & About Navigation**: added optional 3-pick-1 blessings after Waves 1 & 2 (`/sr pick 1|2|3` or `/trigger sr_pick set 1|2|3`), `/sr about` / `/trigger sr_about`, and Fabric ModMenu links with UTM tracking.
  - Note: automated builds, static/simulation checks, JUnit 4 board tests, and Java 8 SRG/side-safety bytecode verification passed; live in-game test reports are welcome via GitHub Issues.

---

## 4. MCMOD 百科（MC 百科）收錄摘要

- **中文名稱**：碎界（Shattered Realms）
- **英文名稱**：Shattered Realms
- **支援版本**：Java 版 `1.7.10`、`1.12.2`（含 Cleanroom）、`1.16.5`、`1.18.2`、`1.19–1.19.4`、`1.20–1.20.1`、`1.20.3–1.20.6`、`1.21–1.21.11`、`26.1–26.4`（對 PCL2／HMCL／舊版整合包玩家特別友好）
- **運作方式**：
  - `1.7.10`／`1.12.2`：原生 Java 8 Forge 模組（指令 `/sr play|kit|leave|safe|pick|board|about`，免 OP；按 `K` 開啟碎界星盤 GUI）
  - `1.16.5`：Fabric JAR（含 ModMenu 連結）／Forge 編譯封裝 JAR（含星盤 GUI）／原版資料包
  - `1.18.2–26.4`：資料包（`.zip`）＋ 多載入器通用模組（`.jar`）
- **特色標籤**：`戰鬥`、`關卡／競技場`、`益智小遊戲`、`低版本支援`、`原版增強`、`免指令權限`

---

## 5. GitHub Releases 文案範本

推送 `v0.3.0` 標籤後，`.github/workflows/release.yml` 會自動建置並上傳全部 **25 份產物**、`SHA256SUMS.txt` 與 `manifest.json`。

- 經典整合包：`1.7.10`／`1.12.2`（含 Cleanroom）下載 `*-forge-mod.jar`（使用 `/sr` 指令）。
- `1.16.5`：Forge 下載 `*-mc1.16.5-forge-mod.jar`；Fabric 下載 `*-mc1.16.5-fabric-mod.jar`；原版／伺服器下載 `*-mc1.16.5-datapack.zip`。
- `1.18.2–26.4`：原版／Paper／Purpur／Folia 下載 `*-datapack.zip`；Fabric／Quilt／Forge／NeoForge 下載 `*-universal-mod.jar`。

---

## 6. 後續路線圖

1. **客戶端實機驗收矩陣**：於真實 Java 客戶端與整合包啟動器（PCL2／HMCL／Prism）實測代表版本並補齊截圖與 GIF。
2. **原生客戶端 HUD／自訂粒子（進階分支）**：評估在 `1.12.2`／`1.20.1`／`1.21.1` 提供可選客戶端 HUD（寒霜層數、燃燒、荊棘、冷卻環），同時維持純伺服器端可玩特性。
3. **1.16.5–1.20.1 細節優化**：依實機回饋調校 `7,406` 格淨空檢查在低配伺服器的單 tick 耗時與元素反應傷害數值。
