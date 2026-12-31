# AGENTS.md — sr-mc

## 定位

`sr-mc` 是公開倉庫（Apache-2.0），提供 **《碎界星樞：微縮立體沙盤》（Shattered Realms: Astral Sandbox）v2.0.0**。
本專案**已移除所有純資料包與 `lowcodefml` 空殼萬用包**，只交付 9 支真正編譯的 Java Mod JAR（`26.3`、`1.21.1`、`1.20.1`、`1.16.5`、`1.12.2`、`1.7.10`）。

## 常用驗證

```sh
npm test                          # 確認像素資產一致、無舊資料包殘留、無 AWT/ImageIO、零相依
gradle -p mods/core test          # 純 Java 8 共用核心單元測試與預覽圖
bash scripts/build-all-mods.sh all
npm run verify-jars               # 檢查 9 支發行 JAR 的位元組碼版本、重映射、貼圖與邊界
```

## 特殊規則

- **零 `java.awt` / `javax.imageio`**：`mods/core/src/main` 與全部 9 個模組的執行期程式碼皆不得匯入 AWT 或 ImageIO（防止 macOS `-XstartOnFirstThread` 死鎖與伺服器異常）。`AstralSpriteSheet` 使用純 Java RGBA8 PNG 解碼器。
- **像素位元組順序**：
  - `26.3`（`NativeImage.setPixel`）、`1.12.2`、`1.7.10`（`DynamicTexture.getTextureData()`）使用 **`ARGB`（`canvas.pixels`）**。
  - `1.16.5`、`1.20.1`、`1.21.1`（`NativeImage.setPixelRGBA`）必須使用 **`ABGR`（`canvas.toAbgrPixels()`）**。
- **C2S 封包安全與防刷獎**：所有 `SyncTableState` 接收端必須驗證 `AstralWorldState.isValidEncoded`（長度 `<= 4096`）、區塊已載入、玩家距離平方 `<= 64.0`，於伺服器主執行緒執行，並經 `AstralWorldBridge.evaluateSyncReward` 實施每玩家＋每桌冷卻與單調有界增量防刷（冷卻內不得快進 `clearedNodes`/`trialStars`）。
- **伺服器隔離**：非 client 類別不得引用 `net.minecraft.client.*` 或 `org.lwjgl.*`（`1.7.10` 的 `@SideOnly(Side.CLIENT)` `IIconRegister` 覆寫為唯一例外），亦不得呼叫 `1.12.2` `Biome.getBiomeName()` 或 `1.7.10` `BiomeGenBase.getFloatRainfall()`。
- **公開邊界**：不得提交 Mojang／載入器 JAR、密鑰、內部服務名稱或任何 `.zip`／`.mcfunction`。`package.json` 必須保持零相依。
- **誠實核驗**：區分雲端 `xvfb-run` 實機啟動截圖目標（`fabric-26.3`、`forge-1.12.2`）與僅編譯／位元組碼驗證目標。
- 文件用正體中文，程式碼註解用英文。
