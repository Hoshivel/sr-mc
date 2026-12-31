# 發佈與上架清單（`sr-mc` v2.0.0）

## 發行產物（`dist/`）

每次推上 `v*` 標籤時，`.github/workflows/release.yml` 會以 4 個並行 Job 建置、驗證並發佈以下 **9 支 Java Mod JAR** 及校驗檔：

1. `sr-mc-2.0.0-mc26.3-fabric.jar`（Java 25）
2. `sr-mc-2.0.0-mc26.3-neoforge.jar`（Java 25）
3. `sr-mc-2.0.0-mc1.21.1-fabric.jar`（Java 21）
4. `sr-mc-2.0.0-mc1.21.1-neoforge.jar`（Java 21）
5. `sr-mc-2.0.0-mc1.20.1-fabric.jar`（Java 17）
6. `sr-mc-2.0.0-mc1.20.1-forge.jar`（Java 17）
7. `sr-mc-2.0.0-mc1.16.5-forge.jar`（Java 8）
8. `sr-mc-2.0.0-mc1.12.2-forge.jar`（Java 8）
9. `sr-mc-2.0.0-mc1.7.10-forge.jar`（Java 8）
10. `SHA256SUMS.txt`、`manifest.json`

## 建議上架平臺

- **GitHub Releases**：由 `release.yml` 自動建置並附帶完整校驗檔。
- **Modrinth**：上傳上述 9 支 JAR，依各自 `game_versions` 與 `loaders`（`fabric`／`neoforge`／`forge`）標註，授權填寫 `Apache-2.0`，圖示使用 `assets/master/pack.png`，並附上 `sr-mc v2.0.0` 實機截圖。
- **CurseForge**：依版本／載入器分類上傳同一批 9 支 JAR。
- **MC 百科（MCMOD）**：補充中文四語說明、合成表與 `1.7.10` / `1.12.2` / `1.16.5` 低版本相容說明，導流至官方網站與免登入網頁試玩版。

## 上架前檢查

- 確認 `npm run verify-jars` 與 `npm test` 全數通過。
- 確認 `fabric-26.3` 與 `forge-1.12.2` 已具雲端實機截圖，其餘 7 支目標在公開貼文誠實標註為「已完成編譯與位元組碼檢核，歡迎實機回報」。
