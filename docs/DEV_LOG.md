# 開發紀錄

最新紀錄放最上面。每次開發工作都要更新，不要事後補寫。

---

## 2026-12-09 - v1.0.0-prerelease（versionCode 7，測試發行）

### 目標
建立／更新完整專案文件、以 MIT License 公開至 GitHub，並產出可安裝測試的 Pre-release APK。

### 變更
- `app/build.gradle.kts`：
  - base `versionName` 設為 `1.0.0`、`versionCode` 設為 `7`。
  - `prerelease` build type 維持 R8 程式碼與資源壓縮、使用 Debug 金鑰簽署，版本顯示為 `1.0.0-prerelease`。
- 文件：
  - 根目錄：新增 `LICENSE`（MIT）、`CONTRIBUTING.md`，更新 `README.md`、`CHANGELOG.md`、`RELEASE_NOTES.md`。
  - `docs/`：新增 `USER_GUIDE.md`、`ARCHITECTURE.md`、`SYSTEM_DESIGN.md`、`TESTING.md`、`PRIVACY.md`，更新 `DEV_LOG.md`。
- Git 與發佈：
  - 初始化 Git，作者 `mark216tw <mark216tw@gmail.com>`。
  - 建立 GitHub 公開檔案庫並推送。
  - 建立 Pre-release `v1.0.0-prerelease`，附上 `app-prerelease.apk`。

### 問題與解法
- AGP `BuildType` DSL 無 `versionName` 屬性 → 改由 `defaultConfig.versionName` 設為 `1.0.0`，再以 `-prerelease` 後綴產生 `1.0.0-prerelease`。
- R8 壓縮後需確認簽章與版本 → 以 `apksigner verify --print-certs` 驗證為 Android Debug 憑證，APK 由約 18.6MB 降至約 1.9MB，`versionName` 確認為 `1.0.0-prerelease`。

### 待辦／已知限制
- 尚未實機驗證所有螢幕尺寸與預測返回動畫。
- 本次為 Pre-release 測試版本，非正式上架；正式版需改用正式簽章金鑰。

## 2026-12-09 - v1.3.0（versionCode 6）

### 目標
依前一輪檢視建議，改善效能、可解性、無障礙、每日挑戰正確性，並加入成就、星等、章節、首次教學、英文語系與預測返回。

### 變更
- `GameViewModel.kt`：關卡生成移至 `Dispatchers.Default`，加入 `loadJob`/`loadRevision` 避免舊載入覆蓋新狀態。
- `LevelGenerator.kt`：所有顏色數關卡皆驗證可解性；新增 `targetMoveCount` 與 `starRating`。
- `HintSolver.kt`：提示搜尋預設節點提升至 4000、深度提升至 30。
- `BallView.kt`、`TubeView.kt`：新增球色/試管內容朗讀與狀態語意；空間允許時確保 48dp 觸控寬度。
- `UserPreferencesRepository.kt`：新增 `hasSeenTutorial`、`setTutorialSeen`；連續天數改以最後完成日期計算有效值；每日重玩不再累加統計。
- `BoardStateCodec.kt`：新增容量、重複 ID、索引、日期驗證；歷史紀錄上限 400 筆並避免切斷批次群組。
- `Achievement.kt`、`AchievementsScreen.kt`：新增 10 項成就與成就頁。
- `LevelSelectScreen.kt`：每 10 關一章，並顯示星等。
- `GameScreen.kt`：加入首次教學對話框、過關星等、徽章改為不可點擊。
- `AboutScreen.kt`：新增第三方開源元件授權清單。
- `res/values-en/strings.xml`：新增英文語系。
- `AndroidManifest.xml`：啟用預測返回。
- 版本升至 `versionCode = 6`、`versionName = "1.3.0"`。

### 問題與解法
- 8 色以上關卡驗證會增加生成時間 → 生成移至背景並依顏色數調整求解器預算；單元測試仍可通過。
- 小螢幕強制 48dp 觸控會擠壓版面 → 僅在列寬足夠時啟用最小觸控寬度，避免關卡溢出。
- 每日連勝顯示過期值 → 於讀取偏好時依 `lastDailyCompletedDate` 計算有效連勝。

### 待辦
- 尚未實機驗證預測返回動畫與小螢幕（320dp）版面。

## 2026-12-09 - v1.2.2（versionCode 5）

### 目標
將應用程式顯示名稱由「彩球分類」改為「彩球拼圖」。

### 變更
- `res/values/strings.xml`：`app_name` 改為「彩球拼圖」。
- `README.md`：專案標題同步更名。
- `app/build.gradle.kts`、`CHANGELOG.md`、`RELEASE_NOTES.md`：升至 `versionCode = 5`、`versionName = "1.2.2"`。

### 問題與解法
- 無。

### 待辦
- 無。

## 2026-12-07 - v1.2.1（versionCode 4）

### 目標
改善橘色球與紅色球在視覺上過於接近、不易辨識的問題。

### 變更
- `ui/theme/Color.kt`：
  - 將 `BallRed` 由偏亮珊瑚紅（`0xFFEF4444`）調整為濃郁深純紅（`0xFFD31928`）。
  - 將 `BallOrange` 由偏深紅橘（`0xFFF97316`）調整為明亮鮮橘（`0xFFFF9500`），將兩者色相差由 25° 擴大至 40°、相對亮度差擴大至約 2.7 倍，同時與黃色、粉色、棕色保持清晰區隔。
  - 更新 `BallColor.symbolTextColor()`，讓色盲模式在亮橘色球上改用深色文字（`BallSymbolDark`）以提升對比度。
- `app/build.gradle.kts`、`CHANGELOG.md`、`RELEASE_NOTES.md`：升至 `versionCode = 4`、`versionName = "1.2.1"`。

### 問題與解法
- 原色盤 `BallRed`（L=60%）與 `BallOrange`（H=25°, L=53%）在加上球體高光與陰影邊框後明度與色相皆過於接近 → 採「深紅 + 亮橘」雙向拉開色相與亮度，兼顧深淺色背景與色盲編號模式可讀性。

### 待辦／已知限制
- 建議於實機深色／淺色模式下目視確認紅、橘、黃、棕四色並排時的實際顯色效果。

## 2026-12-07 - v1.2.0（versionCode 3）

### 目標
執行全方位優化：修正提示求解器與執行緒安全／主題同步問題、升級操作手感與每日挑戰續玩、最佳化自適應排版與繪圖快取，並補齊回歸單元測試。

### 變更
- 引擎與音效修正：
  - `domain/engine/HintSolver.kt`：修正 `generateUsefulMoves` 中 `usedEmptyTarget` 置於外層迴圈導致漏搜其他來源試管移入空試管的 Bug，並新增 `isSolvable` 可解性驗證。
  - `domain/engine/LevelGenerator.kt`：低中色數關卡（≤ 7 色）加入快速可解性驗證與 `hasUsefulMove` 檢查。
  - `domain/model/GameModels.kt`、`domain/engine/GameEngine.kt`：新增 `MoveRecord.groupId`、`applyMoveBatch`（連續同色球一次搬移，遇隱藏神秘球自動停止）與 `undoLastAction`（整批還原）。
  - `util/SoundManager.kt`：`soundIds` 改為 `ConcurrentHashMap`，並於 `release()` 取消協程 scope。
- 持久化與設定：
  - `data/BoardStateCodec.kt`、`data/UserPreferencesRepository.kt`：支援每日挑戰盤面快照續玩（綁定日期，過關或跨日自動清除）、新增 `autoMultiMove` 偏好開關，並將每日連勝邏輯抽為可測試純函式 `calculateNextDailyStreak`。
  - `ui/settings/SettingsScreen.kt`、`ui/navigation/AppNavigation.kt`、`res/values/strings.xml`：新增「連續同色一次搬移」開關與重開確認／返回退出文案。
- 體驗、主題與效能：
  - `ui/game/GameViewModel.kt`、`ui/game/GameUiState.kt`：加入 Hint 過期版本與 Job 取消防護、每日挑戰續玩、順手改選試管、多球同移隱藏支援。
  - `ui/game/GameScreen.kt`：過關彈窗等待最後一顆球落地後延遲 320ms 顯示、重開關卡二次確認、經典模式返回鍵防護（先取消選取，否則雙擊離開）、TopAppBar 每日挑戰未完成紅點徽章（`BadgedBox`）、以 `BoxWithConstraints` 依實際視窗寬高動態計算 `ballSize`。
  - `ui/theme/Theme.kt`、`ui/game/components/TubeView.kt`、`BallView.kt`：新增 `LocalIsDarkTheme` 與 Edge-to-Edge 狀態列／導覽列圖示深淺色同步，並將試管與球體繪製改用 `drawWithCache` 快取 `Path` 與 `Brush`。
- 測試與版本：
  - `app/build.gradle.kts`：升至 `versionCode = 3`、`versionName = "1.2.0"`。
  - `GameEngineTest.kt`、`LevelGeneratorAndHintTest.kt`、`BoardStateCodecTest.kt`：新增批次搬移／還原、神秘球中途停止、`HintSolver` 空試管回歸、關卡可解性、每日盤面編解碼與舊版格式相容性、每日連勝計算單元測試。

### 問題與解法
- Windows 沙盒環境讀取全域 `.gradle/gradle.properties` 權限受限 → 改以完整環境執行 `.\gradlew.bat test assembleDebug`，全數單元測試與 Debug APK 建置一次通過。

### 待辦／已知限制
- 尚未於實機或模擬器進行互動操作、各螢幕比例排版與音效音量實測。

## 2026-12-07 - v1.1.0（versionCode 2）

### 目標
執行體驗升級與耐玩度擴充：加入跨試管拋物線移動動畫、死局主動提示、退出後盤面進度續玩、關卡選擇頁（含每關最佳步數）與每日挑戰模式（含連勝紀錄）。

### 變更
- 引擎與模型：`domain/model/GameModels.kt`（新增 `GameMode`、`LevelType.DAILY`、`SavedBoardState`）、`domain/engine/GameEngine.kt`（補齊 `findUsefulMoves` 與 `isDeadlocked`）、`domain/engine/LevelGenerator.kt`（新增固定日期 Seed 的 `generateDaily`）。
- 持久化層：`data/BoardStateCodec.kt`（純文字盤面快照、最佳步數 Map 與每日完成日期集合編解碼器）、`data/UserPreferencesRepository.kt`（儲存進行中盤面、每關最佳步數與每日連勝紀錄）。
- 動畫與遊戲體驗：`ui/game/GameUiState.kt`、`ui/game/GameViewModel.kt`、`ui/game/components/TubeView.kt`、`ui/game/GameScreen.kt`（加入二次貝茲曲線跨試管飛行動畫 `FlyingBallOverlay`、主動式死局恢復卡片、每日挑戰模式 TopAppBar 與過關彈窗）。
- 關卡選擇與導覽：`ui/levels/LevelSelectScreen.kt`（頂部今日每日挑戰卡片 + 3 欄已解鎖關卡網格與最佳步數標示）、`ui/navigation/AppNavigation.kt`、`ui/settings/SettingsScreen.kt`（顯示每日挑戰連勝統計）、`ui/theme/Color.kt`、`res/values/strings.xml`。
- 單元測試與版本：`app/build.gradle.kts`（升至 `versionCode = 2`、`versionName = "1.1.0"`）、`BoardStateCodecTest.kt`、`GameEngineTest.kt`、`LevelGeneratorAndHintTest.kt`。

### 問題與解法
- 跨試管飛行動畫若直接延後更新盤面狀態，容易在快速連點時產生狀態競態 → 改為立即更新邏輯盤面，並以 `TubeView` 的 `hiddenBallId` 暫時隱藏目標球，同時由棋盤頂層 `FlyingBallOverlay` 依真實座標完成拋物線飛行與落管彈跳，既流暢又防競態。
- 避免引入額外 JSON 依賴 → 自建輕量純文字 `BoardStateCodec` 並補齊 round-trip 與毀損字串單元測試。

### 待辦／已知限制
- 尚未於實機或模擬器進行互動操作、飛行動畫流暢度與音效實測。
- 目前每日挑戰僅儲存完成日期與連勝天數，暫不保留未完成每日挑戰的盤面快照（一般模式已支援完整續玩）。

## 2026-12-07 - v1.0.0（versionCode 1）

### 目標
從零建立「彩球分類（Ball Sort）」Android 專案（`com.example.ballsort`），將核心益智玩法、特殊關卡（神秘問號球／挑戰關）、程式合成 `SoundPool` 音效、震動回饋、主題皮膚與 Material 3 設定／About 頁面一次到位。

### 變更
- 專案建置與規範：`settings.gradle.kts`、`build.gradle.kts`、`gradle/libs.versions.toml`、`app/build.gradle.kts`（`compileSdk` / `targetSdk` 36、`minSdk` 26、`debug`/`prerelease`/`release` buildTypes）、`AGENTS.md` 專案補充、`README.md`、`CHANGELOG.md`、`RELEASE_NOTES.md`。
- 領域邏輯與單元測試：
  - `domain/model/BallColor.kt`、`GameModels.kt`、`SkinModels.kt`
  - `domain/engine/GameEngine.kt`、`LevelGenerator.kt`、`HintSolver.kt`
  - `app/src/test/.../GameEngineTest.kt`、`LevelGeneratorAndHintTest.kt`
- 資料與回饋層：`data/UserPreferencesRepository.kt`（DataStore Preferences）、`util/SoundManager.kt`（即時合成 6 種 WAV 短音效並以 `SoundPool` 播放）、`util/HapticsHelper.kt`。
- UI 與導覽：
  - `ui/theme/Color.kt`、`Theme.kt`、`Type.kt`（Material 3 dynamicColor + 淺色／深色／跟隨系統）
  - `ui/game/GameViewModel.kt`、`GameUiState.kt`、`GameScreen.kt`、`BallView.kt`、`TubeView.kt`、`CelebrationOverlay.kt`
  - `ui/skins/SkinsScreen.kt`、`ui/settings/SettingsScreen.kt`、`ui/about/AboutScreen.kt`、`ui/navigation/AppNavigation.kt`、`MainActivity.kt`

### 問題與解法
- 首次產生 Gradle Wrapper 與建置時，受限於系統 `.gradle` 目錄讀取權限 → 改以完整環境執行 `gradle wrapper`、`.\gradlew.bat test` 與 `.\gradlew.bat assembleDebug`，最終單元測試與 Debug APK 建置皆成功通過。

### 待辦／已知限制
- 尚未於實機或模擬器進行互動操作與音效實測（建議安裝 `app-debug.apk` 後驗證各尺寸螢幕排版與觸覺回饋）。
- 目前為純離線單機版，不含雲端進度同步。
