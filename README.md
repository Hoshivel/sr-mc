# Shattered Realms (碎界) for Minecraft (`sr-mc`)

免設定、免 OP、免資源包的元素地形戰術 **Data Pack（資料包）＋ Universal Multi-Loader Mod JAR（通用多載入器模組）**，支援 **Minecraft Java Edition 1.21–26.x**。

> **English Summary:** *Shattered Realms (`sr-mc`)* brings zero-setup elemental terrain tactics to Minecraft Java Edition (`1.21–1.21.4`, `1.21.5–1.21.8`, and `1.21.9–26.x`). Drop the `.zip` into Vanilla/Realms/Paper/Spigot/Purpur/Folia `datapacks/` or drop the `.jar` into Fabric/Quilt/Forge/NeoForge `mods/` — no OP, no `/gamerule` edits, and no resource pack required.

---

## 核心特色

- **零門檻即開即玩**：載入後聊天欄自動出現可點擊按鈕 `[▶ 立即試玩浮島戰場]` 與 `[⚔ 領取4元素符印]`；所有玩家指令皆透過 `/trigger` 運作，一般玩家**無需 OP 權限**，也不修改任何 `/gamerule`。
- **4 枚零教學元素符印**（`1.21.5+` 原生套用 `item_model` 外觀，無需額外資源包）：
  - **赤焰 · 烈焰符印**（`flame`）：點燃草叢／樹葉／苔蘚並向外擴散最多 3 圈野火；蒸發水流成蒸氣雲（冷卻後還原為水）；融化冰雪；引爆帶有荊棘狀態的敵人觸發 **荊棘燃爆**。
  - **白棠 · 寒霜符印**（`frost`）：凍結 3×3 水面成浮冰／藍冰通道；熄滅火焰／岩漿成蒸氣；疊加寒霜層數，達 3 層時**凍結**目標，再次命中觸發 **寒霜碎裂** 額外傷害。
  - **碎界 · 築牆符印**（`wall`）：依面向垂直升起 3 寬 × 3 高石磚掩體，12 秒後自動復原。
  - **青蘿 · 荊棘符印**（`vine`）：喚出 3×3 荊棘苔毯，減速並毒傷敵人，搭配烈焰符印可引爆 **荊棘燃爆**。
- **即時浮島戰場「霜焰斷橋」**：輸入 `/trigger sr_play` 即可在上方 24 格淨空處生成浮島（草地、橡樹掩體、中央河道、木橋、高地石台與隱形防護牆），挑戰 3 波敵軍（草野劫掠者 → 高台射手＋渡河先鋒 → 暗影追獵者與霜焰護衛）。完成或輸入 `/trigger sr_leave` 後，浮島與臨時方塊會完整清除並傳送回原位（v0.1.0 採全服單一浮島實例，進行中不會覆蓋其他玩家的戰場；離開前會確認返回錨點已載入）。
- **預設地形保護**：開放世界預設開啟 `sr_safe_mode`，臨時牆體、冰橋、蒸氣、荊棘與野火皆會在計時結束後自動復原；使用 `/trigger sr_safe` 關閉後，開放世界的符印地形改造會永久保留（浮島戰場內始終自動復原）。

---

## 支援版本與下載選擇

每次建置都會在 `dist/` 產生 6 個逐位元組決定性的封裝檔，以及 `SHA256SUMS.txt` 與 `manifest.json`：

| Minecraft Java 版本 | Data Pack (`.zip`) | Universal Mod (`.jar`) | 格式差異處理 |
| --- | --- | --- | --- |
| `1.21–1.21.4` | `sr-mc-0.1.0-mc1.21-1.21.4-datapack.zip` | `sr-mc-0.1.0-mc1.21-1.21.4-universal-mod.jar` | `pack_format: 48`、`supported_formats: [48, 61]`、JSON 文字元件（`clickEvent`／`hoverEvent`）、舊式裝備欄位 |
| `1.21.5–1.21.8` | `sr-mc-0.1.0-mc1.21.5-1.21.8-datapack.zip` | `sr-mc-0.1.0-mc1.21.5-1.21.8-universal-mod.jar` | `pack_format: 71`、`supported_formats: [71, 81]`、SNBT 文字元件（`click_event`／`hover_event`）、`equipment`、`item_model` |
| `1.21.9–26.x` | `sr-mc-0.1.0-mc1.21.9-26.x-datapack.zip` | `sr-mc-0.1.0-mc1.21.9-26.x-universal-mod.jar` | 僅使用 `min_format: 88` 與 `max_format: 121`（依 1.21.9+ 規範不寫入 `pack_format`／`supported_formats`）、SNBT 與 `item_model` |

---

## 安裝方式

### Data Pack（`.zip`）— Vanilla / Realms / Paper / Spigot / Purpur / Folia

1. 下載對應你 Minecraft 版本的 `*-datapack.zip`（**不要解壓縮**）。
2. 放入世界資料夾：`<世界資料夾>/datapacks/`。
3. 單人世界新建或重進即載入；已開啟的世界／伺服器執行 `/reload`。
4. 一般玩家直接點擊聊天欄按鈕，或輸入 `/trigger sr_play` 開始。

> **Folia 注意**：Folia 採用多區域執行緒架構；跨區塊傳送與動態建造浮島在單區域伺服器（Vanilla / Paper / Purpur）運作最穩定，Folia 環境請依伺服器管理政策測試。

### Universal Mod JAR（`.jar`）— Fabric / Quilt / Forge / NeoForge

適用於 **Prism Launcher**、**Modrinth App**、**CurseForge App**、**PCL2**、**HMCL** 等啟動器：

1. 下載對應你 Minecraft 版本的 `*-universal-mod.jar`。
2. 放入遊戲實例的 `mods/` 資料夾。
3. 載入器需求：
   - **Fabric**：需一併安裝 **Fabric API**（透過 Fabric Resource Loader 自動載入內建 `data/` 資料包）。
   - **Quilt**：需一併安裝 **Quilted Fabric API**。
   - **Forge**：透過內建 `lowcodefml` 直接載入，無需額外前置。
   - **NeoForge**：透過內建 `lowcodefml` 直接載入，無需額外前置。

---

## 玩家指令（免 OP）

| 指令 | 功能 |
| --- | --- |
| `/trigger sr_play` | 建立「霜焰斷橋」浮島戰場並開始 3 波挑戰 |
| `/trigger sr_kit` | 領取 4 枚元素符印（烈焰／寒霜／築牆／荊棘） |
| `/trigger sr_leave` | 清除浮島戰場與臨時方塊，傳送回原座標 |
| `/trigger sr_safe` | 切換開放世界地形自動復原模式（預設開啟） |

---

## 本機建置與驗證

需求：Node.js `>= 22.23.4`（零外部相依）。

```sh
npm run build
hoshi test
```

`npm run build` 會執行：
1. `scripts/build-packs.mjs`：產生 64×64 PNG 圖示、6 個決定性封裝檔、`dist/SHA256SUMS.txt` 與 `dist/manifest.json`。
2. `scripts/test-packs.mjs`：解析每個封裝檔的 ZIP 中央目錄與 CRC32、驗證決定性重現、JSON／TOML、`pack.mcmeta` 版本規則、所有 `.mcfunction` 語法／記分板／函數引用、禁止 `/gamerule` 與前導斜線，以及公開倉庫邊界。

---

## 目前驗證狀態

- **已完成**：純 Node 決定性封裝與嚴格自動化靜態驗證（包含格式、CRC32、跨版本語法分離、函數／記分板參照、公開邊界掃描與 GitHub Actions CI／安全掃描設定）。
- **待驗收**：尚未在真實 Minecraft Java Edition 客戶端或伺服器實機啟動遊玩；各版本實機相容性、手感數值與 Folia 區域行為待人工試玩確認。

---

## 相關連結與授權

- 瀏覽器免登入試玩：<https://demo.sr.hoshivel.com/?utm_source=sr_mc>
- 官方網站：<https://sr.hoshivel.com/?utm_source=sr_mc>
- 問題回報：<https://github.com/Hoshivel/sr-mc/issues>
- 發布素材與路線圖：[`docs/publishing.md`](./docs/publishing.md)
- 授權條款：[Apache License 2.0](./LICENSE)
