# Shattered Realms: Astral Sandbox (`sr-mc` v2.0.0)

> **[官方網站](https://sr.hoshivel.com/?utm_source=minecraft&utm_medium=readme&utm_campaign=sr_mc_v1)** · **[免登入網頁試玩版](https://demo.sr.hoshivel.com/?utm_source=minecraft&utm_medium=readme&utm_campaign=sr_mc_v1)** · **[Hoshivel 生態總覽](https://hoshivel.com/?utm_source=minecraft&utm_medium=readme&utm_campaign=sr_mc_v1)** · **[問題回報](https://github.com/Hoshivel/sr-mc/issues)**
>
> **跨遊戲生態**：`sr-mc`（Minecraft） · [網頁試玩版](https://demo.sr.hoshivel.com/?utm_source=minecraft&utm_medium=readme&utm_campaign=sr_mc_v1) · [sr-mini](https://github.com/Hoshivel/sr-mini) · [sr-wallpaper](https://github.com/Hoshivel/sr-wallpaper) · [sr-dst](https://github.com/Hoshivel/sr-dst) · [sr-balatro](https://github.com/Hoshivel/sr-balatro) · [sr-mindustry](https://github.com/Hoshivel/sr-mindustry) · [sr-terraria](https://github.com/Hoshivel/sr-terraria) · [sr-stardew](https://github.com/Hoshivel/sr-stardew) · [sr-sts](https://github.com/Hoshivel/sr-sts)

---

## 深度進化：`v2.0.0`《碎界星樞：微縮立體沙盤 2.0》

`sr-mc` **零舊版資料包、零空殼包裝、零原版貼圖復用**，以原創手繪風像素圖庫（`astral_sheet.png` 全新擴充 5–7 列精靈）與 **100% 自繪 2.5D 等角 OpenGL 畫布介面**打造真正可長玩的獨立立體沙盤與 Minecraft 主世界生存聯動模組，橫跨 **Minecraft `26.3` 至 `1.7.10` 共 9 支真正編譯的 Java Mod JAR**。

### 三件原創內容與主世界深度聯動
1. **碎界星樞台（`sr_mc:astral_sandbox_table`）**：
   - 黑曜石鑲嵌仿古黃銅雕花桌體，上方懸浮**即時旋轉的 3D 全息微縮浮島**（完整投影 7 種微縮建築：營火／星靈塔／星木橋／拒馬／星樞祭壇／魔物巢穴／裂隙傳送門、飄浮 3D 雲層、勢力旗幟與外環元素祝福光環）。
   - **生態域即時掃描投影**：放置星樞台（或以星盤潛行右鍵星樞台、或輸入 `/sr scan`）自動掃描周遭 Minecraft 生態域（霜雪／火山／海洋／森林／沙漠／高山／終界虛空）並即時投影為對應微縮浮島。
   - **防作弊生存回饋與光環**：在星樞台完成遠征節點或元素煉金試煉並同步回伺服器時，伺服器依冷卻時間與單調增量驗證發放經驗值、分階生存戰利品（青金石／螢石粉／烈焰粉／綠寶石／首領里程碑鑽石）並對周遭 8 格玩家施放對應元素光環（霜護／熾炎／翠生／潮汐／虛空／星樞急迫）。
2. **星樞星盤（`sr_mc:astral_astrolabe`）**：右鍵隨時隨地展開完整 2.5D 沙盤介面；潛行右鍵星樞台重新掃描投影周邊生態域。
3. **元素魔筆（`sr_mc:elemental_wand`）**：右鍵星樞台切換 6 種預設地形全息景觀；潛行右鍵星樞台直開《元素煉金試煉》；**潛行右鍵主世界地面**施放無破壞觸覺元素脈衝（霜環震退／熾炎迸發／疾風躍動／潮汐淨化，僅推擊敵對生物，零方塊破壞、內建 2 秒伺服器冷卻）。

亦可隨時按 **`K` 鍵** 或輸入 **`/sr`**（`/sr sandbox`、`/sr codex`、`/sr trials`、`/sr scan`，**免 OP 權限**）開啟。

### 三大深度遊玩系統
- **模式一｜《星途破局 2.0》深度戰術肉鴿**：
  - **全五位碎界英雄編隊**：白棠（3 層霜印凍結）、赤炎（鳳凰涅槃）、暗影（高地／側襲背刺）、青蘿（劇毒＋藤蔓定身）、灰燼（灰史殘響返 AP），支援自由切換三人小隊、**手動戰術走位與高地差 +25% 壓制**、**英雄終結技充能條（0–100%）**與場上建築部署（營火／拒馬／星靈箭塔）。
  - **完整構築成長循環**：**24 張可鍛造升級卡牌**（含消耗牌防無限循環）、**12 件機制遺物**、**10 節點五層分支碎界樹星圖**（星戰／菁英／奇遇事件／星使商店／三選一遺物／休整或鍛造／雙階段星穹巨像首領）與戰後**三選一選牌構築**。
- **模式二｜《創世沙盤 2.0》活體生態與天災模擬**：
  - 12 種拖曳筆刷（同格防抖不連觸）＋ **7 種微縮建築筆刷** ＋ **6 種浮島劇本** ＋ **藍圖存檔／還原** ＋ **6 種生態紀元演算**。
  - **活體自主住民與魔像**：炎裔／霜裔／影裔行者與元素魔像在浮島上平滑行走、採集資源、**自主建造營火／箭塔／星木橋／祭壇（同步浮現於 MC 3D 全息桌）**並與野生魔物交戰。
  - **5 大天災與神蹟**：星隕天降、極寒風雪、永夜日蝕（附日蝕天幕與日冕）、地脈震盪、碎界樹盛放。
- **模式三｜《元素煉金試煉（8 關）》＋《星樞圖鑑》**：
  - 新增 **8 關純確定性可解元素解謎試煉**（融雪成溪／驟凍冰橋／燎原連鎖／蒸氣迷霧／疾風墜淵／雙極共振／守衛碎界樹／五重煉金極限），含步數限制、標準三星評價（滿星 24★）、無限復原／重置，並保留原版 5 組元素連鎖劇院與官方安全確認傳送門（`ConfirmLinkScreen`）。

支援四語自動偵測與即時切換：**正體中文 / 简体中文 / English / 日本語**（全數 290+ 詞條四語零缺漏對齊）。

---

## 發行版本與驗證矩陣

| Minecraft 版本 | 載入器 | 發行檔名 | 位元組碼 | 驗證狀態 |
| --- | --- | --- | --- | --- |
| **`26.3`** | Fabric | `sr-mc-2.0.0-mc26.3-fabric.jar` | Java 25 (`69`) | **雲端實機啟動通過**（Lavapipe CPU Vulkan 1.3，7 張 `1280×720` 截圖目視核對） |
| **`26.3`** | NeoForge | `sr-mc-2.0.0-mc26.3-neoforge.jar` | Java 25 (`69`) | 編譯／位元組碼／資源／隔離檢核通過（待本機實機試玩） |
| **`1.21.1`** | Fabric | `sr-mc-2.0.0-mc1.21.1-fabric.jar` | Java 21 (`65`) | 編譯／Intermediary 重映射／ABGR 檢核通過（待本機實機試玩） |
| **`1.21.1`** | NeoForge | `sr-mc-2.0.0-mc1.21.1-neoforge.jar` | Java 21 (`65`) | 編譯／位元組碼／ABGR 檢核通過（待本機實機試玩） |
| **`1.20.1`** | Fabric | `sr-mc-2.0.0-mc1.20.1-fabric.jar` | Java 17 (`61`) | 編譯／Intermediary 重映射／ABGR 檢核通過（待本機實機試玩） |
| **`1.20.1`** | Forge | `sr-mc-2.0.0-mc1.20.1-forge.jar` | Java 17 (`61`) | 編譯／SRG 重映射／ABGR 檢核通過（待本機實機試玩） |
| **`1.16.5`** | Forge | `sr-mc-2.0.0-mc1.16.5-forge.jar` | Java 8 (`52`) | 編譯／SRG 重映射／ABGR 檢核通過（待本機實機試玩） |
| **`1.12.2`** | Forge | `sr-mc-2.0.0-mc1.12.2-forge.jar` | Java 8 (`52`) | **雲端實機啟動通過**（Mesa `llvmpipe` OpenGL，2 張 `1280×720` 截圖目視核對） |
| **`1.7.10`** | Forge | `sr-mc-2.0.0-mc1.7.10-forge.jar` | Java 8 (`52`) | 編譯／SRG 重映射／ARGB 檢核通過（待本機實機試玩） |

---

## 本機開發與驗證

```sh
# 1. 重新產生並驗證原創像素美術與分世代資源
npm run assets
npm test

# 2. 執行純 Java 8 核心單元測試與 Java2D 視覺預覽圖
gradle -p mods/core test

# 3. 建置並驗證全部 9 支發行 Mod JAR
bash scripts/build-all-mods.sh all
npm run verify-jars
```

註：
- `fabric-loom` / `fabric-loom-remap` `1.20.2` 需以 **JDK 25** 啟動 Gradle daemon（各子專案仍以 `options.release` 產出對應的 Java 25／21／17 位元組碼）。
- `ForgeGradle 6.0.54`（`1.20.1`、`1.16.5`）與 `RetroFuturaGradle 1.4.9`（`1.12.2`、`1.7.10`）以 **JDK 17** 啟動 Gradle daemon，`1.16.5`／`1.12.2`／`1.7.10` 皆產出 Java 8（major `52`）位元組碼。
- 本專案為 **Apache-2.0** 公開倉庫，不包含任何 Mojang 或載入器 JAR，且 `package.json` 維持**零 npm 相依**。

## 合成配方（1.16.5+ 附 JSON 配方；1.7.10／1.12.2 內建配方）

- **碎界星樞台**：金錠 + 指南針 + 金錠 / 黑曜石 + 鑽石 + 黑曜石 / 金錠 + 書櫃 + 金錠
- **星樞星盤**：金錠（上）／金錠 + 指南針 + 金錠（中）／青金石（下）
- **元素魔筆**：海晶碎片（右上；1.7.10 為終界珍珠）／金錠（中）／木棒（左下）
