# 測試指南

本文件說明「彩球拼圖」的測試方式、涵蓋範圍與手動驗證清單。

## 1. 環境需求

- JDK 17 以上
- Android SDK（設定 `ANDROID_HOME`，或於根目錄建立 `local.properties` 指向 SDK）
- 首次建置需可連線下載 Gradle 與相依套件

## 2. 執行指令

```powershell
# 單元測試
.\gradlew.bat test

# 只跑 debug 變體單元測試
.\gradlew.bat testDebugUnitTest

# 建置 Debug APK 以手動驗證
.\gradlew.bat assembleDebug

# 建置測試發行版（R8 + Debug 金鑰）
.\gradlew.bat assemblePrerelease
```

測試報告輸出於 `app/build/reports/tests/`。

## 3. 單元測試涵蓋範圍

測試位於 `app/src/test/java/com/example/ballsort/`，皆為純 JVM 測試（JUnit 4）。

### 3.1 `GameEngineTest`

- `canMove` 允許移至空管或同色頂球，拒絕異色、已滿或無效索引。
- 移動並撤銷時正確處理神秘球揭曉與還原。
- 僅在所有試管為空或已完成時判定過關。
- 加空管會附加新的空試管。
- 無效移動回傳 `null`。
- 死局偵測：無有效步時判定死局。
- 批次移動會搬移頂端連續同色球，撤銷時整批還原。
- 批次移動遇到揭曉隱藏神秘球時停止。

### 3.2 `LevelGeneratorAndHintTest`

- 第 1–30 關生成結果有效、具決定性（同 Seed 可重現）且無預先完成管。
- 特殊關卡類型（神秘、挑戰）判定正確。
- 提示求解器能在殘局找到致勝步、在生成關卡找到合法步。
- 提示求解器會考慮「非第一支來源試管移入空管」。
- 每日挑戰同一日期可重現、不同日期不同。
- 目標步數與星等能產生 3/2/1 星門檻。
- 早期關卡可解性驗證。

### 3.3 `BoardStateCodecTest`

- 盤面快照（含隱藏球與歷史）編解碼 round-trip。
- 毀損資料回傳 `null`。
- 最佳步數與日期集合編解碼 round-trip。
- 每日模式與 `groupId` 支援。
- 舊版四欄位標頭向後相容。
- 每日連勝計算（連續、重玩、中斷）。
- 連勝有效性（保留進行中、過期歸零）。
- 語意錯誤資料（重複 ID、超量、非法索引等）被拒絕。
- 歷史裁切保留上限並丟棄開頭不完整批次。

### 3.4 `AchievementTest`

- 各成就於預期門檻解鎖。
- 未達門檻時保持鎖定。

## 4. 手動驗證清單

在實機或模擬器安裝 `app-debug.apk`（或 `app-prerelease.apk`）後，建議檢查：

### 4.1 核心玩法

- [ ] 點選／放下彩球、空管與同色規則正確。
- [ ] 無效操作有抖動、音效與震動。
- [ ] 連續同色一次搬移可於設定開關。
- [ ] 撤銷能整批還原並正確還原神秘球。
- [ ] 重開有二次確認。
- [ ] +1 空管每關僅一次。
- [ ] 提示能標示來源與目標；無解時顯示提示訊息。
- [ ] 死局時顯示救援卡片。

### 4.2 關卡與進度

- [ ] 神秘關隱藏球移開後揭曉。
- [ ] 挑戰關難度提升。
- [ ] 每日挑戰同日盤面一致、跨日不同。
- [ ] 關閉 App 後重開可續玩一般關與每日挑戰。
- [ ] 關卡選擇顯示章節、鎖頭、最佳步數與星等。
- [ ] 過關後解鎖下一關與新外觀。

### 4.3 外觀與設定

- [ ] 淺色／深色／跟隨系統切換正常，狀態列圖示同步。
- [ ] Android 12+ 動態配色可切換。
- [ ] 色盲模式顯示編號且對比清晰。
- [ ] 音效與震動開關即時生效。
- [ ] 重置進度有二次確認並清除統計。

### 4.4 無障礙與相容性

- [ ] 螢幕閱讀器可朗讀試管內容與狀態。
- [ ] 可點擊元素具備內容描述。
- [ ] 小螢幕（約 320dp 寬）版面不溢出。
- [ ] Android 13+ 預測返回手勢正常。
- [ ] 英文語系顯示正常。

## 5. 建置驗證重點

發行 `app-prerelease.apk` 前可確認：

- `BuildConfig.VERSION_NAME` 為 `1.0.0-prerelease`。
- APK 已通過 R8 壓縮（檔案明顯小於 debug）。
- 簽章為 Android Debug 憑證（`CN=Android Debug`）。
- `app/build/outputs/apk/prerelease/app-prerelease.apk` 存在。

可用 Android SDK 的 `apksigner` 驗證簽章：

```powershell
& "$env:ANDROID_HOME\build-tools\36.0.0\apksigner.bat" verify --print-certs `
  app\build\outputs\apk\prerelease\app-prerelease.apk
```

## 6. 已知未涵蓋項目

- 尚未加入 Compose 儀器化（instrumentation）UI 測試。
- 音效與震動需於實機驗證。
- 尚未自動化測試各螢幕尺寸與深淺色外觀。
