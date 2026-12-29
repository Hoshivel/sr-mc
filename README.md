# Shattered Realms (碎界) for Minecraft (`sr-mc`)

免設定、免 OP、免資源包的元素地形戰術 **Data Pack（資料包）＋ Universal Multi-Loader Mod JAR（通用多載入器模組）**，支援 **Minecraft Java Edition 1.21–26.4**。

> **English Summary:** *Shattered Realms (`sr-mc`)* brings zero-setup elemental terrain tactics to Minecraft Java Edition (`1.21–1.21.4`, `1.21.5–1.21.8`, `1.21.9–1.21.11`, and `26.1–26.4`). Drop the `.zip` into Vanilla/Realms/Paper/Spigot/Purpur/Folia `datapacks/` or drop the `.jar` into Fabric/Quilt (1.21–1.21.1)/Forge/NeoForge `mods/` — no OP, no `/gamerule` edits, and no resource pack required.

---

## 核心特色

- **零門檻即開即玩**：載入後聊天欄自動出現可點擊按鈕 `[▶ 立即試玩浮島戰場]` 與 `[⚔ 領取4元素符印]`；所有玩家指令皆透過 `/trigger` 運作，一般玩家**無需 OP 權限**，也不修改任何 `/gamerule`。
- **4 枚零教學元素符印**（`1.21.5+` 原生套用 `item_model` 外觀，無需額外資源包）：
  - **赤焰 · 烈焰符印**（`flame`）：點燃草叢／樹葉／苔蘚並向外擴散最多 3 圈野火；蒸發水流成蒸氣雲（冷卻後還原為水）；融化冰雪；引爆帶有荊棘狀態的敵人觸發 **荊棘燃爆**。
  - **白棠 · 寒霜符印**（`frost`）：凍結 3×3 水面成浮冰／藍冰通道；熄滅火焰／岩漿成蒸氣；疊加寒霜層數，達 3 層時**凍結**目標，再次命中觸發 **寒霜碎裂** 額外傷害。
  - **碎界 · 築牆符印**（`wall`）：依面向垂直升起 3 寬 × 3 高石磚掩體，12 秒後自動復原。
  - **青蘿 · 荊棘符印**（`vine`）：喚出 3×3 荊棘苔毯，減速並毒傷敵人，搭配烈焰符印可引爆 **荊棘燃爆**。
- **即時浮島戰場「霜焰斷橋」**：輸入 `/trigger sr_play` 會先對齊整數方塊中心並唯讀驗證上方 24 格處的完整 `23×14×23`（共 7,406 格）淨空與 8 個邊界角點載入狀態，確認全部淨空且建造落腳點驗證成功後才會傳送，生成浮島（草地、苔蘚、橡樹掩體、中央河道、木橋、高地石台與隱形防護牆），挑戰 3 波敵軍（草野劫掠者 → 高台射手＋渡河先鋒 → 暗影追獵者與霜焰護衛）。制霸第 3 波後聊天欄會顯示 `[再玩一局]` 與 `[立即返回]`，並在 **5 秒（100 ticks）後自動清除浮島與臨時標記並傳送回原位**（若返回錨點未載入或遺失則保留浮島並僅提醒一次）。中途輸入 `/trigger sr_leave` 亦可立即清除並返回原位（v0.1.0 採全服單一浮島實例，進行中不會覆蓋其他玩家的戰場；戰場清理僅移除戰場專屬 `sr_arena_marker` 與範圍內實體，不影響其他玩家在開放世界的臨時地形）。
- **預設地形保護（`sr_safe_mode`）**：開放世界預設開啟 `sr_safe_mode`，臨時牆體、冰橋、蒸氣、荊棘、野火與原生融化冰雪皆會在計時結束後自動復原；使用 `/trigger sr_safe` 關閉後，開放世界的符印地形改造會永久保留（浮島戰場內始終自動復原）。

### `sr_safe_mode` 復原範圍與限制（如實說明）

- **會自動復原**：築牆石磚（還原為空氣或水）、寒霜凝結的臨時冰橋（還原為水）、烈焰蒸發的水源（冷卻後還原為水）、荊棘苔毯（清除為空氣）、受追蹤之 15 種可燃植被與野火（含最多 3 圈擴散）、受追蹤之 6 種原生冰雪方塊（`ice`、`packed_ice`、`blue_ice`、`frosted_ice`、`snow`、`snow_block`；若融水隨後被蒸發，會先還原水再還原原生冰雪）。
- **已知限制**：
  - `minecraft:snow`（積雪層）復原時一律回復為 **1 層**積雪，不會保留原本的 `layers` 高度。
  - 各類樹葉復原時一律附帶 `persistent=true`，以避免因鄰近原木變動而立即腐爛掉落。
  - 因本包維持**零 `/gamerule` 修改**，若伺服器開啟原版 `doFireTick`，由原版遊戲規則自行蔓延至 `sr_fire_tile` 追蹤圈外的火焰不在 marker 自動復原範圍內。

---

## 支援版本與下載選擇

每次建置都會在 `dist/` 產生 **8 個**逐位元組決定性的封裝檔（4 個 `.zip` + 4 個 `.jar`），以及 `SHA256SUMS.txt` 與 `manifest.json`：

| Minecraft Java 版本 | Data Pack (`.zip`) | Universal Mod (`.jar`) | `pack.mcmeta` 格式界線 | 語法與關鍵差異 |
| --- | --- | --- | --- | --- |
| `1.21–1.21.4` | `sr-mc-0.1.0-mc1.21-1.21.4-datapack.zip` | `sr-mc-0.1.0-mc1.21-1.21.4-universal-mod.jar` | `pack_format: 48`、`supported_formats: [48, 61]` | JSON 文字元件（`clickEvent`／`hoverEvent`）、舊式裝備欄位、無 `item_model` |
| `1.21.5–1.21.8` | `sr-mc-0.1.0-mc1.21.5-1.21.8-datapack.zip` | `sr-mc-0.1.0-mc1.21.5-1.21.8-universal-mod.jar` | `pack_format: 71`、`supported_formats: [71, 81]` | SNBT 文字元件（`click_event`／`hover_event`）、`equipment`、`item_model` |
| `1.21.9–1.21.11` | `sr-mc-0.1.0-mc1.21.9-1.21.11-datapack.zip` | `sr-mc-0.1.0-mc1.21.9-1.21.11-universal-mod.jar` | `min_format: 88`、`max_format: 94`（不含 `pack_format`／`supported_formats`） | SNBT、`equipment`、`item_model` |
| `26.1–26.4` | `sr-mc-0.1.0-mc26.1-26.4-datapack.zip` | `sr-mc-0.1.0-mc26.1-26.4-universal-mod.jar` | `min_format: 101`、`max_format: 129`（不含 `pack_format`／`supported_formats`） | SNBT、`equipment`、`item_model` |

### 載入器相容矩陣

| 載入器 | 支援版本區間 | 必要前置依賴 | 備註 | 驗證狀態 |
| --- | --- | --- | --- | --- |
| **Vanilla / Realms / Paper / Spigot / Purpur / Folia** (`.zip`) | `1.21–1.21.4`、`1.21.5–1.21.8`、`1.21.9–1.21.11`、`26.1–26.4` | 無 | 放入 `world/datapacks/`；Folia 建議依多區域政策實測 | 僅靜態驗證，待實機啟動確認 |
| **Fabric** (`.jar`) | 全部 4 個區間（`>=1.21 <=1.21.4`、`>=1.21.5 <=1.21.8`、`>=1.21.9 <=1.21.11`、`>=26.1 <26.5`） | `fabric-api` | 透過 Fabric Resource Loader 載入內建 `data/` | 僅靜態驗證，待實機啟動確認 |
| **Quilt** (`.jar`) | 僅 `mc1.21-1.21.4` 內含 `quilt.mod.json`（宣告 `>=1.21 <=1.21.1`） | `quilted_fabric_api` | QFAPI 僅涵蓋早期 `1.21–1.21.1` 並自 MC `26.1` 起停止維護，故 `1.21.5+` 區間皆不包含 `quilt.mod.json` | 僅靜態驗證，待實機啟動確認 |
| **Forge** (`.jar`) | 全部 4 個區間（`[1.21,1.21.5)`、`[1.21.5,1.21.9)`、`[1.21.9,1.22)`、`[26.1,26.5)`） | 無 | 透過 `lowcodefml`（`loaderVersion="[47,)"`）載入 | 僅靜態驗證，待實機啟動確認 |
| **NeoForge** (`.jar`) | 全部 4 個區間（`[1.21,1.21.5)`、`[1.21.5,1.21.9)`、`[1.21.9,1.22)`、`[26.1,26.5)`） | 無 | `1.21–1.21.8` 使用 `lowcodefml`；`1.21.9+` 依 NeoForge 規範省略已棄用的 `modLoader`／`loaderVersion` | 僅靜態驗證，待實機啟動確認 |

---

## 安裝方式

### Data Pack（`.zip`）— Vanilla / Realms / Paper / Spigot / Purpur / Folia

1. 下載對應你 Minecraft 版本的 `*-datapack.zip`（**不要解壓縮**）。
2. 放入世界資料夾：`<世界資料夾>/datapacks/`。
3. 單人世界新建或重進即載入；已開啟的世界／伺服器執行 `/reload`。
4. 一般玩家直接點擊聊天欄按鈕，或輸入 `/trigger sr_play` 開始。

> **Folia 注意**：Folia 採用多區域執行緒架構；跨區塊傳送與動態建造浮島在單區域伺服器（Vanilla / Paper / Purpur）運作最穩定，Folia 環境請依伺服器管理政策測試。

### Universal Mod JAR（`.jar`）— Fabric / Quilt (1.21–1.21.1) / Forge / NeoForge

適用於 **Prism Launcher**、**Modrinth App**、**CurseForge App**、**PCL2**、**HMCL** 等啟動器：

1. 下載對應你 Minecraft 版本的 `*-universal-mod.jar`。
2. 放入遊戲實例的 `mods/` 資料夾。
3. 依上方「載入器相容矩陣」確認是否需要前置依賴（Fabric 需 `Fabric API`；Quilt 僅 `1.21–1.21.1` 需 `Quilted Fabric API`；Forge／NeoForge 無需額外前置）。

---

## 玩家指令（免 OP）

| 指令 | 功能 |
| --- | --- |
| `/trigger sr_play` | 檢查上方淨空後建立「霜焰斷橋」浮島戰場並開始 3 波挑戰（進行中可重玩） |
| `/trigger sr_kit` | 領取 4 枚元素符印（烈焰／寒霜／築牆／荊棘） |
| `/trigger sr_leave` | 清除浮島戰場與戰場專屬臨時標記，傳送回原座標 |
| `/trigger sr_safe` | 切換開放世界地形自動復原模式（預設開啟） |

---

## 本機建置與驗證

需求：Node.js `>= 22.23.4`（零外部相依）。

```sh
npm run build
hoshi test
```

`npm run build` 會執行：
1. `scripts/build-packs.mjs`：產生 64×64 PNG 圖示、8 個決定性封裝檔、`dist/SHA256SUMS.txt` 與 `dist/manifest.json`（含各產物的 `loaders`、`packFormatRange` 與 `requiredDependencies`）。
2. `scripts/test-packs.mjs`：解析每個封裝檔的 ZIP 中央目錄與 CRC32、驗證決定性重現、JSON／TOML、`pack.mcmeta` 四區間格式規則、Quilt 與 NeoForge 中繼資料邊界、所有 `.mcfunction` 語法／記分板／函數引用、浮島相對座標模擬與 `7,406` 格淨空驗證模擬、戰場標記隔離、原生冰雪復原覆蓋、`/trigger sr_leave` 與勝利自動返回流程，以及公開倉庫邊界。

---

## 目前驗證狀態

- **已完成（靜態與離線模擬）**：純 Node 決定性封裝與嚴格自動化驗證（包含格式、CRC32、跨版本語法分離、4 區間 `pack.mcmeta`／loader 中繼資料、浮島相對座標與 `23×14×23` 淨空邏輯模擬、函數／記分板參照與公開邊界掃描）。
- **待驗收（實機客戶端／伺服器）**：尚未在真實 Minecraft Java Edition 客戶端或伺服器啟動遊玩；各版本與載入器實機相容性、手感數值、效能（包含單次淨空檢查 7,406 格）與 Folia 區域行為待人工試玩確認。

---

## 相關連結與授權

- 瀏覽器免登入試玩：<https://demo.sr.hoshivel.com/?utm_source=sr_mc>
- 官方網站：<https://sr.hoshivel.com/?utm_source=sr_mc>
- 問題回報：<https://github.com/Hoshivel/sr-mc/issues>
- 發布素材與路線圖：[`docs/publishing.md`](./docs/publishing.md)
- 授權條款：[Apache License 2.0](./LICENSE)
