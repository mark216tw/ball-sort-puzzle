# 系統架構與技術文件

本文件說明「彩球拼圖（Ball Sort Puzzle）」的整體架構、分層職責、核心演算法、資料流、執行緒模型與建置設定，供後續維護與擴充參考。

## 1. 技術總覽

| 面向 | 選用技術 |
| --- | --- |
| 語言 | Kotlin 2.1.20 |
| UI 框架 | Jetpack Compose + Material 3 |
| 狀態管理 | `ViewModel` + `StateFlow`（單向資料流） |
| 導覽 | Navigation Compose |
| 本機儲存 | DataStore Preferences |
| 非同步 | Kotlin Coroutines / Flow |
| 建置 | Gradle 8.13、AGP 8.10.0、Version Catalog |
| 簽章/壓縮 | `minifyEnabled`（R8）＋ 資源縮減；`prerelease` 使用 Debug 金鑰 |

`compileSdk` / `targetSdk` = 36，`minSdk` = 26，JVM Target = 17。

## 2. 分層架構

專案採簡化的三層架構，領域層以純 Kotlin 實作，方便單元測試；UI 層維持無狀態，所有遊戲狀態集中於 `GameViewModel`。

```mermaid
graph TD
    UI["UI 層 (ui/)<br/>Compose Screens & Components"] --> VM["GameViewModel<br/>StateFlow<GameUiState>"]
    VM --> DOMAIN["領域層 (domain/)<br/>Engine / Generator / Solver / Models"]
    VM --> DATA["資料層 (data/)<br/>UserPreferencesRepository / BoardStateCodec"]
    VM --> UTIL["工具層 (util/)<br/>SoundManager / HapticsHelper"]
    DATA --> DS["DataStore Preferences<br/>(本機檔案)"]
    UI -. 事件 (Lambda) .-> VM
    VM -. 狀態 (StateFlow) .-> UI
```

### 2.1 職責劃分

- **UI 層**：僅負責繪製與收集使用者輸入，透過 callback 將事件往上丟給 `GameViewModel`，本身不持有遊戲規則。
- **ViewModel**：協調領域層與資料層，維護 `GameUiState`，處理載入、移動、撤銷、提示、持久化與音效觸覺觸發。
- **領域層**：不依賴 Android SDK 的純商業邏輯（移動規則、關卡生成、求解、成就判定）。
- **資料層**：封裝 DataStore 讀寫與盤面快照編解碼。
- **工具層**：Android 相依的音效與震動回饋。

## 3. 模組與檔案職責

### 3.1 進入點與導覽

- `MainActivity.kt`：啟用 edge-to-edge，建立 `GameViewModel` 並掛載 `BallSortApp`。
- `ui/navigation/AppNavigation.kt`：以 `NavHost` 定義 `game`、`levels`、`skins`、`settings`、`achievements`、`about` 六個目的地，並將 `GameUiState` 與 ViewModel 事件分派給各畫面。

### 3.2 領域模型 `domain/model`

- `GameModels.kt`：`Ball`、`Tube`、`MoveRecord`、`LevelConfig`、`SavedBoardState`、`GameMode`、`LevelType`；常數 `TUBE_CAPACITY = 4`。
- `BallColor.kt`：12 種顏色與色盲模式的編號符號。
- `SkinModels.kt`：`ThemeMode`、`BallSkin`、`TubeSkin` 與解鎖條件。
- `Achievement.kt`：`Achievement` 列舉、`AchievementProgress` 與解鎖判定。

### 3.3 領域引擎 `domain/engine`

- `GameEngine.kt`：移動合法性、單顆／批次移動、撤銷、加空管、勝負判定、有效步與死局判定。
- `LevelGenerator.kt`：依關卡與日期（固定 Seed）生成盤面、關卡類型與顏色數推算、目標步數與星等。
- `HintSolver.kt`：有界最佳優先搜尋（best-first search）找出可行下一步，並提供 `isSolvable` 可解性驗證。

### 3.4 資料層 `data`

- `UserPreferencesRepository.kt`：以 DataStore Preferences 儲存進度、統計、設定、皮膚、最佳步數、每日紀錄與進行中盤面。
- `BoardStateCodec.kt`：自訂輕量純文字格式，負責盤面快照、最佳步數與日期集合的編解碼與驗證。

### 3.5 UI 層 `ui`

- `game/GameViewModel.kt`、`GameUiState.kt`：遊戲狀態與事件處理核心。
- `game/GameScreen.kt`：主遊戲畫面、過關對話框、首次教學、死局救援卡與過場動畫。
- `game/components/BallView.kt`、`TubeView.kt`、`CelebrationOverlay.kt`：球體、試管與過關彩帶繪製。
- `levels/LevelSelectScreen.kt`：每日挑戰卡與章節式關卡網格。
- `skins/SkinsScreen.kt`：外觀即時預覽與切換。
- `achievements/AchievementsScreen.kt`：成就列表。
- `settings/SettingsScreen.kt`：顯示、回饋、統計、重置、成就與關於入口。
- `about/AboutScreen.kt`：版本、授權、第三方元件與隱私說明。
- `theme/`：Material 3 色彩、字型與主題（含 dynamic color 與深淺色同步）。

### 3.6 工具層 `util`

- `SoundManager.kt`：以程式即時合成 6 種短音效為 WAV，快取於 `cacheDir`，透過 `SoundPool` 播放。
- `HapticsHelper.kt`：封裝 `Vibrator` / `VibratorManager`，提供輕觸、成功與錯誤三種震動。

## 4. 單向資料流與狀態管理

```mermaid
sequenceDiagram
    participant User as 使用者
    participant Screen as GameScreen
    participant VM as GameViewModel
    participant Engine as GameEngine
    participant Repo as UserPreferencesRepository

    User->>Screen: 點選試管
    Screen->>VM: onTubeClicked(index)
    VM->>Engine: applyMoveBatch(...)
    Engine-->>VM: 新盤面 + MoveRecord 清單
    VM-->>Screen: StateFlow<GameUiState> 更新
    VM->>Repo: 非同步持久化盤面
    Screen-->>User: 重新繪製 + 飛行動畫
```

- UI 狀態集中於 `GameUiState`，包含盤面、選取、飛行動畫、步數、提示、死局、勝負、解鎖與偏好設定。
- 事件以方法呼叫（`onTubeClicked`、`undo`、`requestHint` 等）進入 ViewModel，避免 UI 直接修改資料。
- 偏好設定以 `preferencesFlow` 持續收集，同步音效/震動開關與主題。

## 5. 核心演算法

### 5.1 移動與批次移動

`GameEngine.canMove` 驗證來源／目標索引、來源頂球是否已揭曉、目標是否已滿、目標為空或頂球同色。

`applyMoveBatch` 先執行一次基本移動；若啟用「連續同色一次搬移」，會在同色且已揭曉、目標未滿時持續搬移，直到遇到不同色或**揭曉隱藏球**為止（遇隱藏球即停止，避免一次揭露多層）。

### 5.2 撤銷

每筆 `MoveRecord` 記錄來源、目標、被移動的球、可能被揭曉的球 ID 與 `groupId`。批次移動共用同一 `groupId`，`undoLastAction` 會一次還原同群組的所有動作，並把曾被揭曉的球還原為隱藏。

### 5.3 關卡生成

- 關卡類型：每 10 關為挑戰關；其餘每 5 關為神秘關；否則一般關。
- 顏色數：依關卡遞增，挑戰關再加一色，上限為 12 色。
- 固定 Seed：一般關使用 `levelNumber * 31337 + 17`，每日挑戰使用 `epochDay * 97531 + 42007`，確保同一關卡可重現。
- 可解性：生成後排除預先完成的試管，並以 `HintSolver.isSolvable`（依顏色數調整節點預算）驗證；若多次嘗試仍失敗，採用可用的備援盤面。

### 5.4 提示求解

`HintSolver.findHint` 採最佳優先搜尋：

- 以 `evaluate` 為啟發式分數（完成管、空管、底部連續同色、相鄰同色加分；未揭曉球扣分）。
- 以 `canonicalKey` 去除試管順序差異並快取已訪問狀態。
- 預設節點上限 4,000、深度上限 30；超出預算時回退到當下評分最高的可行步。
- `isSolvable` 提供較小預算的快速可解性檢查，供關卡生成使用。

### 5.5 盤面持久化格式

`BoardStateCodec` 採三段式純文字格式（以換行分隔）：

```
v1|level|moveCount|extraTubeAdded|dailyDate
tubeId:capacity:ballId.colorOrdinal.revealed,...;...
from,to,ballId,colorOrdinal,revealed,revealedId,groupId;...
```

解碼時會驗證版本、容量範圍、重複 ID、索引、顏色序號與日期格式，並將歷史步數限制在 400 筆；若裁切落在批次群組中間，會整組丟棄以避免只還原部分批次。

## 6. 執行緒與協程

- 關卡生成與提示求解在 `Dispatchers.Default` 執行，避免阻塞主執行緒。
- 載入以 `loadJob` / `loadRevision` 防止舊的非同步結果覆蓋新狀態。
- 提示請求以 `boardRevision` 與 `hintJob` 取消機制避免套用過期建議。
- DataStore 寫入全部透過 `viewModelScope.launch` 非同步處理。
- `SoundManager` 以 `Dispatchers.IO` 合成音效，並在 `release()` 取消協程與釋放 `SoundPool`。

## 7. 本機儲存

使用 DataStore Preferences（檔名 `ball_sort_prefs`），保存：

- 進度：目前關卡、最高關卡、累計過關次數、累計步數。
- 設定：主題模式、動態配色、音效、震動、色盲模式、連續同色搬移、教學是否看過。
- 外觀：球體與試管皮膚。
- 統計：每關最佳步數、每日完成日期、每日連勝、最佳連勝、最後完成日期。
- 盤面快照：一般模式與每日模式各自的進行中盤面（含隱藏狀態、步數、撤銷歷史、加管狀態）。

## 8. 主題與無障礙

- `BallSortTheme` 依 `ThemeMode` 與系統設定選擇配色，Android 12 以上支援 dynamic color。
- 以 `LocalIsDarkTheme` 同步 edge-to-edge 狀態列／導覽列圖示深淺色。
- 球體與試管提供語意描述（顏色、內容、完成/選取狀態），並在空間允許時維持至少 48dp 觸控目標。
- 色盲模式以數字符號輔助辨識，並依球色自動選擇高對比文字色。

## 9. 建置變體與簽章

`app/build.gradle.kts` 定義三種 build type：

| Build Type | 壓縮 | 簽章 | 版本名稱 | 用途 |
| --- | --- | --- | --- | --- |
| `debug` | 否 | Debug 金鑰 | `1.0.0-debug` | 日常開發 |
| `prerelease` | R8 + 資源縮減 | Debug 金鑰 | `1.0.0-prerelease` | 測試發行（本次公開版本） |
| `release` | R8 + 資源縮減 | 正式金鑰（未設定） | `1.0.0` | 正式上架 |

- `prerelease` 以 `initWith(release)` 繼承 R8 與資源縮減設定，再指定 Debug 簽章與 `-prerelease` 後綴。
- 產物：`app/build/outputs/apk/prerelease/app-prerelease.apk`。
- 建置指令：`.\gradlew.bat assemblePrerelease`。

## 10. 相依元件

主要相依（版本由 `gradle/libs.versions.toml` 管理）：

- `androidx.core:core-ktx`
- `androidx.lifecycle:lifecycle-runtime-ktx`、`lifecycle-runtime-compose`、`lifecycle-viewmodel-compose`
- `androidx.activity:activity-compose`
- `androidx.compose:compose-bom`、`ui`、`ui-graphics`、`material3`、`material-icons-extended`
- `androidx.datastore:datastore-preferences`
- `androidx.navigation:navigation-compose`
- `org.jetbrains.kotlinx:kotlinx-coroutines-android`
- 測試：`junit:junit`

## 11. 效能與穩定性考量

- 球體與試管繪製使用 `drawWithCache` 快取 `Path` 與 `Brush`。
- 關卡生成與提示於背景執行緒，並以版本號避免競態。
- 批次移動共用 `groupId`，撤銷時整批還原。
- `SoundManager` 以 `ConcurrentHashMap` 保存音效 ID，並安全釋放資源。
- 盤面快照有上限與格式驗證，避免毀損資料造成崩潰。
