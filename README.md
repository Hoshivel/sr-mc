# Shattered Realms: Astral Sandbox (`sr-mc` v1.0.0)

> **[官方網站](https://sr.hoshivel.com/?utm_source=minecraft&utm_medium=readme&utm_campaign=sr_mc_v1)** · **[免登入網頁試玩版](https://demo.sr.hoshivel.com/?utm_source=minecraft&utm_medium=readme&utm_campaign=sr_mc_v1)** · **[Hoshivel 生態總覽](https://hoshivel.com/?utm_source=minecraft&utm_medium=readme&utm_campaign=sr_mc_v1)** · **[問題回報](https://github.com/Hoshivel/sr-mc/issues)**
>
> **跨遊戲生態**：`sr-mc`（Minecraft） · [網頁試玩版](https://demo.sr.hoshivel.com/?utm_source=minecraft&utm_medium=readme&utm_campaign=sr_mc_v1) · [sr-mini](https://github.com/Hoshivel/sr-mini) · [sr-wallpaper](https://github.com/Hoshivel/sr-wallpaper) · [sr-dst](https://github.com/Hoshivel/sr-dst) · [sr-balatro](https://github.com/Hoshivel/sr-balatro) · [sr-mindustry](https://github.com/Hoshivel/sr-mindustry) · [sr-terraria](https://github.com/Hoshivel/sr-terraria) · [sr-stardew](https://github.com/Hoshivel/sr-stardew) · [sr-sts](https://github.com/Hoshivel/sr-sts)

---

## 徹底重製：`v1.0.0`《碎界星樞：微縮立體沙盤》

`v1.0.0` **完全移除**舊版純資料包、空殼 `lowcodefml` 萬用包、胡蘿蔔釣竿與高空傳送競技場，改以**原創手繪風像素美術**與**100% 自繪 2.5D 等角 OpenGL 畫布介面**打造真正獨立且可互動的桌面立體沙盤模組，橫跨 **Minecraft `26.3` 至 `1.7.10` 共 9 支真正編譯的 Java Mod JAR**。

### 三件原創內容（零原版貼圖復用）
1. **碎界星樞台（`sr_mc:astral_sandbox_table`）**：黑曜石鑲嵌仿古黃銅雕花桌體，上方懸浮**即時旋轉的 3D 全息微縮浮島**（含碎界樹、河流、雪峰、火焰與環繞星晶），並與玩家操作雙向同步。
2. **星樞星盤（`sr_mc:astral_astrolabe`）**：右鍵隨時隨地展開完整 2.5D 沙盤介面。
3. **元素魔筆（`sr_mc:elemental_wand`）**：右鍵星樞台切換 4 種預設地形全息景觀；潛行右鍵直開《星樞圖鑑》；手持右鍵直開《創世沙盤》。

亦可隨時按 **`K` 鍵** 或輸入 **`/sr`**（`/sr sandbox`、`/sr codex`，**免 OP 權限**）開啟。

### 三種完整遊戲模式
- **模式一｜《星途破局》**：2.5D 浮空島戰術卡牌闖關。包含 3 名英雄（白棠、赤炎、暗影）、12 張懸浮卡牌、敵方攻擊意圖預告、元素連鎖反應（火+雪→融雪溪流、火+水→蒸氣擴散、火+林→燎原蔓延、霜+水→驟凍冰橋、風+懸崖→墜落重創）與分支**碎界樹星圖**（星戰／星遺物／休整／星穹巨像 Boss）。
- **模式二｜《創世沙盤》**：神明生態與勢力模擬器。支援 **12 種拖曳筆刷**（抬升／鑿低／注水／降雪／點火／育林／吹風／落雷／裂隙／炎裔／霜裔／影裔）、流速控制（暫停／`1×`／`3×`／單步）、4 種預設劇本，以及**水往低處流、融雪蒸發成移動暴風雲、降雨滅火與森林再生、三自主 AI 勢力擴張交戰**。
- **模式三｜《星樞圖鑑》**：即時動畫 `5×5` 元素反應劇院與官方 UTM 傳送門卡片（觸發原版安全確認視窗 `ConfirmLinkScreen`）。

支援四語自動偵測與即時切換：**正體中文 / 简体中文 / English / 日本語**。

---

## 發行版本與驗證矩陣

| Minecraft 版本 | 載入器 | 發行檔名 | 位元組碼 | 驗證狀態 |
| --- | --- | --- | --- | --- |
| **`26.3`** | Fabric | `sr-mc-1.0.0-mc26.3-fabric.jar` | Java 25 (`69`) | **雲端實機啟動通過**（Lavapipe CPU Vulkan 1.3，6 張 `1280×720` 截圖目視核對） |
| **`26.3`** | NeoForge | `sr-mc-1.0.0-mc26.3-neoforge.jar` | Java 25 (`69`) | 編譯／位元組碼／資源／隔離檢核通過（待本機實機試玩） |
| **`1.21.1`** | Fabric | `sr-mc-1.0.0-mc1.21.1-fabric.jar` | Java 21 (`65`) | 編譯／Intermediary 重映射／ABGR 檢核通過（待本機實機試玩） |
| **`1.21.1`** | NeoForge | `sr-mc-1.0.0-mc1.21.1-neoforge.jar` | Java 21 (`65`) | 編譯／位元組碼／ABGR 檢核通過（待本機實機試玩） |
| **`1.20.1`** | Fabric | `sr-mc-1.0.0-mc1.20.1-fabric.jar` | Java 17 (`61`) | 編譯／Intermediary 重映射／ABGR 檢核通過（待本機實機試玩） |
| **`1.20.1`** | Forge | `sr-mc-1.0.0-mc1.20.1-forge.jar` | Java 17 (`61`) | 編譯／SRG 重映射／ABGR 檢核通過（待本機實機試玩） |
| **`1.16.5`** | Forge | `sr-mc-1.0.0-mc1.16.5-forge.jar` | Java 8 (`52`) | 編譯／SRG 重映射／ABGR 檢核通過（待本機實機試玩） |
| **`1.12.2`** | Forge | `sr-mc-1.0.0-mc1.12.2-forge.jar` | Java 8 (`52`) | **雲端實機啟動通過**（Mesa `llvmpipe` OpenGL，2 張 `1280×720` 截圖目視核對） |
| **`1.7.10`** | Forge | `sr-mc-1.0.0-mc1.7.10-forge.jar` | Java 8 (`52`) | 編譯／SRG 重映射／ARGB 檢核通過（待本機實機試玩） |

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
