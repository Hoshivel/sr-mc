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

1. `README.md` —— 本倉庫的定位、支援版本（`1.7.10`／`1.12.2`／`1.16.5–26.4`）、安裝方式與驗證狀態。
2. `src/pack/editions.mjs` 與 `src/pack/functions.mjs` —— 11 個資料包／多載入器版本區間定義與 `sr_mc` 命名空間資料包邏輯。
3. `src/meta/mod-metadata.mjs` —— Fabric / Quilt / Forge / NeoForge 通用 Mod JAR 中繼資料。
4. `mods/core/`、`mods/forge-1.7.10/`、`mods/forge-1.12.2/`、`mods/forge-1.16.5/` —— 純 Java 8 核心邏輯與原生 Forge 模組。
5. `scripts/build-packs.mjs`、`scripts/test-packs.mjs`、`scripts/build-legacy-mods.sh`、`scripts/verify-legacy-jars.mjs` —— 決定性封裝器、驗證器與 Java 8 SRG 編譯驗證管線。
6. `docs/publishing.md` —— 各平台發布文案包與後續路線圖。

## 2. 驗證

改動後執行；綠燈再更新該事項的 `Status:`（`Editing` → `待驗證`）：

```sh
npm run build
hoshi test
./scripts/build-legacy-mods.sh
```

- `npm run build`／`hoshi test` 會產生 `dist/` 下的 **22 個**決定性 Node 封裝檔（11 區間 × `.zip`／`.jar`），並執行 `scripts/test-packs.mjs` 驗證格式、跨時代語法、函數／記分板參照、7,406 格淨空與 4 原點隔離模擬、決定性重現與公開邊界。
- `./scripts/build-legacy-mods.sh` 需要 JDK 21（Gradle 8.8 執行環境）、JDK 17（RFG 1.7.10 Fernflower 反編譯）與 JDK 8（編譯 toolchain）：會執行 `mods/core` JUnit 4 測試（含 `MiniBoardGame` 6 道謎題與無盡遺物驗證）、以 RetroFuturaGradle `1.4.9`／ForgeGradle `6.0.54` 實編譯並 SRG 反混淆 3 份 Forge `.jar`（`1.7.10`、`1.12.2`、`1.16.5`）、合併為 **25 份** `dist/manifest.json` 與 `dist/SHA256SUMS.txt`，並以 `scripts/verify-legacy-jars.mjs`（`javap`）驗證 Java 8 major `52`、`pack.png`、真實 SRG `func_`／`field_` 引用與非客戶端類別零 `net/minecraft/client/`／`org/lwjgl/` 引用。

## 3. 這個倉庫的特殊規則

- **本倉庫是公開倉庫**，採 Apache-2.0 授權。不得提交內部服務名稱、內網位址、連接埠、金鑰、憑證、私有倉庫 Git 歷史或任何非公開資料。
- **Node 層零外部相依與決定性建置**：根目錄 `package.json` 不新增 `dependencies` 或 `devDependencies`；相同來源重建之 `.zip`／`.jar` 必須逐位元組一致。
- **原生低版本 Java 模組必須真實編譯、SRG 反混淆與伺服器側邊安全**：`1.7.10`、`1.12.2` 不得改用假 stub 或未反混淆 MCP 名稱的 JAR；`1.16.5` Forge 缺乏 `lowcodefml`，須保留編譯版 `@Mod("sr_mc")` 封裝 JAR。任何共同或伺服器端類別不得引用 `net.minecraft.client.*` 或 `org.lwjgl.*`（客戶端 GUI 須經 `@SidedProxy` 或 `DistExecutor.safeRunWhenOn` 隔離）。
- **免 OP 與零 `/gamerule`**：`1.16.5–26.4` 玩家互動一律透過 `/trigger`（含 `sr_pick`、`sr_about`），`1.7.10`／`1.12.2` 透過免 OP `/sr` 指令（含 `pick`、`board`、`about`）；任何 `.mcfunction` 不得呼叫 `/gamerule`。
- **嚴格版本分層**：
  - `1.16.2–1.16.5`（`pack_format: 6`）：複數資料夾、`armor_stand` 標記、NBT 物品、`minecraft:grass`、無 `moss_*`／`snowflake`／`/damage`／`return`／`execute if loaded`；Forge 另提供 Track B 實編譯 JAR。
  - `1.18.2`（`9`）、`1.19–1.19.3`（`10`）：複數資料夾、`marker`、NBT 物品、`minecraft:grass`、無 `/damage`／`return`／`execute if loaded`；Forge `lowcodefml` + Fabric + Quilt。
  - `1.19.4`（`12`）、`1.20–1.20.1`（`15`）：複數資料夾、有 `/damage` 與 `execute if loaded`、無 `return run`、NBT 物品、`minecraft:grass`。
  - `1.20.3–1.20.4`（`26`, `[26,26]`）：複數資料夾、有 `return run` 與 `short_grass`、NBT 物品；`META-INF/mods.toml` 同時宣告 `mandatory=true` 與 `type="required"` 相容 Forge 49 與 NeoForge 20.4。
  - `1.20.5–1.20.6`（`41`, `[41,41]`）：複數資料夾、無 `@n`、改用 data components 與 `count:1`；NeoForge 改用 `META-INF/neoforge.mods.toml`。
  - `1.21–1.21.4`（`48..61`）：單數資料夾、`@n`、JSON 文字元件、無 `item_model`；`quilt.mod.json` 僅宣告 `>=1.21 <=1.21.1`。
  - `1.21.5–1.21.8`（`71..81`）：SNBT 文字元件、`equipment`、`item_model`。
  - `1.21.9–1.21.11`（`88..94`）與 `26.1–26.4`（`101..129`）：僅使用 `min_format` + `max_format`，**不得**包含 `pack_format` 或 `supported_formats`，且 NeoForge 省略已棄用的 `modLoader`／`loaderVersion`。
- **如實回報驗證範圍**：未於真實 Minecraft Java 客戶端／伺服器啟動實測前，文件與報告必須明確標示為「自動化靜態驗證、模擬與 Java 8 實編譯／SRG 位元組碼驗證通過，待實機試玩驗收」。
- 文件與註解沿用倉庫既有風格：**正體中文為主**（程式碼註解英文），
  狀態關鍵字（`Status:` 的那幾個值）保持原樣以利機器辨識。
