<!-- hoshivel:agent-rules v1 -> https://github.com/Hoshivel/workspace -->

# AGENTS.md — sr-mc

> 共通流程以 [workspace](https://github.com/Hoshivel/workspace) 的 `AGENTS.md`
> 為準；本檔只列本倉庫規則。

## 0. 開工前

1. 讀 `../workspace/focus.md` 與 `../workspace/AGENTS.md`；缺少時先
   `git clone https://github.com/Hoshivel/workspace.git ../workspace`，
   取不到就停止並說明。
2. 待辦與日誌在 `workspace/todo/sr-mc/`、`workspace/logs/sr-mc/`；
   不得在本倉庫另建副本。

## 1. 入場閱讀順序

1. `README.md` —— 本倉庫的定位、支援版本、安裝方式與驗證狀態。
2. `src/pack/editions.mjs` 與 `src/pack/functions.mjs` —— 多版本輸出定義與 `sr_mc` 命名空間資料包邏輯。
3. `src/meta/mod-metadata.mjs` —— Fabric / Quilt / Forge / NeoForge 通用 Mod JAR 中繼資料。
4. `scripts/build-packs.mjs` 與 `scripts/test-packs.mjs` —— 決定性封裝器與嚴格驗證器。
5. `docs/publishing.md` —— 各平台發布文案與 Phase 2 原生 Java 多載入器規劃。

## 2. 驗證

改動後執行；綠燈再更新該事項的 `Status:`（`Editing` → `待驗證`）：

```sh
npm run build
hoshi test
```

`npm run build` 會產生 `dist/` 下的 8 個決定性產物、`dist/SHA256SUMS.txt` 與 `dist/manifest.json`，並執行 `scripts/test-packs.mjs` 驗證格式、跨版本語法差異、函數／記分板參照、決定性重現與公開邊界。

## 3. 這個倉庫的特殊規則

- **本倉庫是公開倉庫**，採 Apache-2.0 授權。不得提交內部服務名稱、內網位址、連接埠、金鑰、憑證、私有倉庫 Git 歷史或任何非公開資料。
- **零外部相依與決定性建置**：建置與測試僅使用 Node.js 內建模組，不新增 `dependencies` 或 `devDependencies`；相同來源重建之 `.zip`／`.jar` 必須逐位元組一致。
- **免 OP 與零 `/gamerule`**：玩家互動一律透過 `/trigger`；任何 `.mcfunction` 不得呼叫 `/gamerule`，以維持 MC 1.21–26.4 與伺服器環境相容性。
- **嚴格版本分層**：
  - `1.21–1.21.4` 使用 `pack_format` + `supported_formats`、JSON 文字元件（`clickEvent`／`hoverEvent`）、舊式實體裝備欄位，不含 `item_model`；僅此區間內含 `quilt.mod.json`（`>=1.21 <=1.21.1`）。
  - `1.21.5–1.21.8` 使用 `pack_format` + `supported_formats`、SNBT 文字元件（`click_event`／`hover_event`）、`equipment` 裝備結構與 `item_model`。
  - `1.21.9–1.21.11`（`88..94`）與 `26.1–26.4`（`101..129`）使用 `min_format` + `max_format`，**不得**包含 `pack_format` 或 `supported_formats`，且 NeoForge 省略已棄用的 `modLoader`／`loaderVersion`。
- **如實回報驗證範圍**：未於真實 Minecraft Java 客戶端／伺服器啟動實測前，文件與報告必須明確標示為「自動化工具驗證通過、待實機試玩驗收」。
- 文件與註解沿用倉庫既有風格：**正體中文為主**（程式碼註解英文），
  狀態關鍵字（`Status:` 的那幾個值）保持原樣以利機器辨識。
