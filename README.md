# Shattered Realms (碎界) for Minecraft (`sr-mc`)

免設定、免 OP、免資源包的元素地形戰術 **Data Pack（資料包）＋ Multi-Loader Mod JAR（多載入器模組）＋ 原生 Java 8 低版本 Forge 模組**，完整覆蓋 **Minecraft Java Edition `1.7.10`、`1.12.2`（含 Cleanroom）與 `1.16.5–26.4`**。

> **English Summary:** *Shattered Realms (`sr-mc`)* brings zero-setup elemental terrain tactics across nearly every major Minecraft Java Edition era — from nostalgic legacy modpack mainstays (`1.7.10`, `1.12.2` + Cleanroom) through `1.16.5–1.20.6` and modern `1.21–26.4`. Drop the `.zip` into `datapacks/` (`1.16.5–26.4`) or the `.jar` into `mods/` (`Forge` / `Cleanroom` / `Fabric` / `Quilt` / `NeoForge`) — no OP, no `/gamerule` edits, and no resource pack required.

---

## 核心特色

- **零門檻即開即玩**：
  - `1.16.5–26.4`（資料包／多載入器模組）：載入後聊天欄自動出現可點擊按鈕 `[▶ 立即試玩浮島戰場]` 與 `[⚔ 領取4元素符印]`；全部玩家指令透過 `/trigger` 運作，一般玩家**無需 OP 權限**，也不修改任何 `/gamerule`。
  - `1.7.10`／`1.12.2`（原生 Java 8 Forge 模組，伺服器相容無需客戶端強制安裝）：提供免 OP `/sr play`、`/sr kit`、`/sr leave`、`/sr safe` 與可點擊聊天按鈕／導流連結。
- **4 枚零教學元素符印**（`1.21.5+` 原生套用 `item_model` 外觀，無需額外資源包）：
  - **赤焰 · 烈焰符印**（`flame`）：點燃草叢／樹葉／苔蘚（`1.7.10`／`1.12.2`／`1.16.5` 對應綠色羊毛與地毯）並向外擴散最多 3 圈野火；蒸發水流成蒸氣雲（冷卻後還原為水）；融化冰雪；引爆帶有荊棘狀態的敵人觸發 **荊棘燃爆**。
  - **白棠 · 寒霜符印**（`frost`）：凍結 3×3 水面成浮冰／藍冰通道（`1.7.10`／`1.12.2` 為浮冰）；熄滅火焰／岩漿成蒸氣；疊加寒霜層數，達 3 層時**凍結**目標，再次命中觸發 **寒霜碎裂** 額外傷害。
  - **碎界 · 築牆符印**（`wall`）：依面向垂直升起 3 寬 × 3 高石磚掩體，12 秒後自動復原。
  - **青蘿 · 荊棘符印**（`vine`）：喚出 3×3 荊棘苔毯，減速並毒傷敵人，搭配烈焰符印可引爆 **荊棘燃爆**。
- **即時浮島戰場「霜焰斷橋」**：執行 `/trigger sr_play`（或低版本 `/sr play`）會先對齊整數方塊中心並唯讀驗證上方 24 格處的完整 `23×14×23`（共 7,406 格）淨空與 8 個邊界角點載入狀態，確認全部淨空且落腳點驗證成功後才會傳送，挑戰 3 波敵軍（草野劫掠者 → 高台射手＋渡河先鋒 → 暗影追獵者與霜焰護衛）。制霸第 3 波後顯示 `[再玩一局]` 與 `[立即返回]`，並在 **5 秒（100 ticks）後自動清除浮島與專屬標記並返回原位**。
  - 注：`1.7.10` 無原版 `Barrier` 方塊，改採低石磚階梯護欄搭配伺服器端軟邊界拉回保護。
- **預設地形保護（`sr_safe_mode`）**：開放世界預設開啟 `sr_safe_mode`，臨時牆體、冰橋、蒸氣、荊棘、野火與原生融化冰雪皆會在計時結束後自動復原；關閉後開放世界改造會保留（浮島戰場內始終自動復原）。

---

## 支援版本與 25 份產物矩陣（v0.2.0）

每次完整建置會在 `dist/` 產生 **25 份**產物（3 份原生 Java 8 Forge `.jar` + 11 份 `.zip` 資料包 + 11 份 Fabric／通用多載入器 `.jar`），並附統一的 `SHA256SUMS.txt` 與 `manifest.json`：

### 一、經典低版本原生 Java 8 Forge 模組（免資料包）

| Minecraft 版本 | 產物檔名 | 類型／載入器 | 關鍵特性與需求 | 驗證狀態 |
| --- | --- | --- | --- | --- |
| `1.7.10` | `sr-mc-0.2.0-mc1.7.10-forge-mod.jar` | 原生 Java 8 Forge (`10.13.4.1614`+) | 完整 4 符印、元素連鎖、`SafeRestoreTracker`、浮島 3 波戰場、免 OP `/sr` 指令；無需客戶端必裝 | Java 8 實編譯與 SRG 位元組碼驗證通過，待實機啟動確認 |
| `1.12.2` | `sr-mc-0.2.0-mc1.12.2-forge-mod.jar` | 原生 Java 8 Forge (`14.23.5.2847`+)／Cleanroom | 同上，並支援 actionbar HUD、`EntityHusk`／`EntityStray`／`EntityWitherSkeleton` 與隱形邊界屏障 | Java 8 實編譯與 SRG 位元組碼驗證通過，待實機啟動確認 |
| `1.16.5` | `sr-mc-0.2.0-mc1.16.5-forge-mod.jar` | Java 8 Forge (`36.2.42`+) `@Mod` 封裝內嵌 `mc1.16.5` 資料包 | 因 Forge `1.16.x` 無 `lowcodefml`，以編譯版 `@Mod("sr_mc")` 載入內建 `mc1.16.5` 資料包 | Java 8 實編譯與內容驗證通過，待實機啟動確認 |

### 二、`1.16.5–26.4` 資料包與多載入器通用模組（22 份純 Node 決定性封裝）

| Minecraft Java 版本 | Data Pack (`.zip`) | Mod JAR (`.jar`) | `pack.mcmeta` | 資料夾／語法／載入器差異 |
| --- | --- | --- | --- | --- |
| `1.16.2–1.16.5` | `*-mc1.16.5-datapack.zip` | `*-mc1.16.5-fabric-mod.jar` | `pack_format: 6` | 複數資料夾、`armor_stand`、NBT 物品、`grass`、無 `moss`/`snowflake`/`/damage`/`return`/`if loaded`；Forge 請改用上方 `forge-mod.jar` |
| `1.18.2` | `*-mc1.18.2-datapack.zip` | `*-mc1.18.2-universal-mod.jar` | `pack_format: 9` | 複數資料夾、`marker`、NBT 物品、`grass`、無 `/damage`/`return`/`if loaded`；Fabric / Quilt / Forge `[40,)` |
| `1.19–1.19.3` | `*-mc1.19-1.19.3-datapack.zip` | `*-mc1.19-1.19.3-universal-mod.jar` | `pack_format: 10` | 同 `1.18.2` 指令集；Fabric / Quilt / Forge `[41,)` |
| `1.19.4` | `*-mc1.19.4-datapack.zip` | `*-mc1.19.4-universal-mod.jar` | `pack_format: 12` | 複數資料夾、啟用 `/damage` 與 `execute if loaded`、無 `return run`；Fabric / Quilt / Forge `[45,)` |
| `1.20–1.20.1` | `*-mc1.20-1.20.1-datapack.zip` | `*-mc1.20-1.20.1-universal-mod.jar` | `pack_format: 15` | 同 `1.19.4` 指令集；Forge `[46,)` `mods.toml`（亦相容 NeoForge `1.20.1` `47.1.x`）/ Fabric / Quilt |
| `1.20.3–1.20.4` | `*-mc1.20.3-1.20.4-datapack.zip` | `*-mc1.20.3-1.20.4-universal-mod.jar` | `pack_format: 26`, `[26,26]` | 複數資料夾、`return run`、`short_grass`、NBT 物品；`mods.toml` 同時宣告 `mandatory=true` 與 `type="required"` 相容 Forge 49 與 NeoForge 20.4 / Fabric / Quilt |
| `1.20.5–1.20.6` | `*-mc1.20.5-1.20.6-datapack.zip` | `*-mc1.20.5-1.20.6-universal-mod.jar` | `pack_format: 41`, `[41,41]` | 複數資料夾、無 `@n`、改用 item components 與 `count:1`；Fabric / Quilt / Forge `[50,)` / NeoForge `neoforge.mods.toml` |
| `1.21–1.21.4` | `*-mc1.21-1.21.4-datapack.zip` | `*-mc1.21-1.21.4-universal-mod.jar` | `pack_format: 48`, `[48,61]` | 單數資料夾、`@n`、JSON 文字元件、無 `item_model`；Quilt 僅涵蓋 `>=1.21 <=1.21.1` |
| `1.21.5–1.21.8` | `*-mc1.21.5-1.21.8-datapack.zip` | `*-mc1.21.5-1.21.8-universal-mod.jar` | `pack_format: 71`, `[71,81]` | SNBT 文字元件、`equipment`、`item_model`；Fabric / Forge / NeoForge |
| `1.21.9–1.21.11` | `*-mc1.21.9-1.21.11-datapack.zip` | `*-mc1.21.9-1.21.11-universal-mod.jar` | `min_format: 88`, `max_format: 94` | 僅 `min_format`/`max_format`；NeoForge 省略 `lowcodefml` |
| `26.1–26.4` | `*-mc26.1-26.4-datapack.zip` | `*-mc26.1-26.4-universal-mod.jar` | `min_format: 101`, `max_format: 129` | 僅 `min_format`/`max_format`；NeoForge 省略 `lowcodefml` |

> **載入器前置依賴**：Fabric JAR 需 `Fabric API`；Quilt JAR 需 `Quilted Fabric API`（依各區間實際支援版本提供）；Forge / Cleanroom / NeoForge / Data Pack 無額外前置依賴。所有區間皆為「靜態封裝、離線模擬或 Java 8 實編譯／SRG 位元組碼驗證通過」，尚未於真實 Minecraft Java 客戶端啟動試玩。

---

## 安裝方式

- **Data Pack（`.zip`，`1.16.5–26.4`）**：放入 `<世界資料夾>/datapacks/`（勿解壓），進入世界或執行 `/reload` 後點擊聊天欄按鈕或輸入 `/trigger sr_play`。
- **Mod JAR（`.jar`）**：放入遊戲實例的 `mods/` 資料夾（支援 Prism Launcher、Modrinth App、CurseForge App、PCL2、HMCL）。
  - `1.7.10` / `1.12.2`：裝入後使用 `/sr play`、`/sr kit`、`/sr leave`、`/sr safe`。
  - `1.16.5` Forge 選 `*-mc1.16.5-forge-mod.jar`；`1.16.5` Fabric 選 `*-mc1.16.5-fabric-mod.jar`。

---

## 玩家指令（免 OP）

| 功能 | `1.7.10` / `1.12.2`（Forge 原生） | `1.16.5–26.4`（Data Pack / Mod） |
| --- | --- | --- |
| 開始／重玩浮島戰場 | `/sr play` | `/trigger sr_play` |
| 領取 4 枚元素符印 | `/sr kit` | `/trigger sr_kit` |
| 清除浮島並返回原位 | `/sr leave` | `/trigger sr_leave` |
| 切換開放世界地形自動復原 | `/sr safe` | `/trigger sr_safe` |

---

## 本機建置與驗證

```sh
# 1. 純 Node 決定性產生 22 份資料包／通用 JAR 並驗證（零外部相依）
npm run build
hoshi test

# 2. 完整建置：含 mods/core JUnit 測試、Java 8 實編譯並 SRG 反混淆 3 份低版本 Forge JAR（共 25 份產物）
./scripts/build-legacy-mods.sh
```

`./scripts/build-legacy-mods.sh` 需要 **JDK 21**（Gradle `8.8`）、**JDK 17**（`JAVA17_HOME` 或 `/usr/lib/jvm/java-17-openjdk-amd64`，供 RFG 1.7.10 Fernflower 反編譯）與 **JDK 8**（`JAVA8_HOME` 或 `/usr/lib/jvm/java-8-openjdk-amd64`），並使用 RetroFuturaGradle `1.4.9` 與 ForgeGradle `6.0.54`。

---

## 相關連結與授權

- 瀏覽器免登入試玩：<https://demo.sr.hoshivel.com/?utm_source=sr_mc>
- 官方網站：<https://sr.hoshivel.com/?utm_source=sr_mc>
- 問題回報：<https://github.com/Hoshivel/sr-mc/issues>
- 發布素材與路線圖：[`docs/publishing.md`](./docs/publishing.md)
- 授權條款：[Apache License 2.0](./LICENSE)
