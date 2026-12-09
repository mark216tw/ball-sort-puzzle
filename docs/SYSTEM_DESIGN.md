# 系統設計文件

本文件從需求、使用情境、狀態機、資料模型與介面設計等角度，說明「彩球拼圖」的系統設計決策。實作細節請搭配 [系統架構與技術文件](ARCHITECTURE.md) 閱讀。

## 1. 設計目標與範圍

### 1.1 目標

- 提供單手可操作、節奏輕快的彩球分類益智體驗。
- 完全離線、無廣告、不收集個人資料。
- 以 Material 3 建立一致且可無障礙使用的介面。
- 核心邏輯可獨立單元測試，方便回歸驗證。

### 1.2 範圍

- 平台：Android 8.0（API 26）以上。
- 內容：一般關、神秘關、挑戰關、每日挑戰、成就、皮膚、設定與關於。
- 非範圍：雲端同步、帳號系統、廣告、社群分享、付費機制、連線功能。

## 2. 功能需求

| 編號 | 需求 | 對應實作 |
| --- | --- | --- |
| F1 | 基本彩球分類與過關判定 | `GameEngine` |
| F2 | 神秘隱藏球與揭曉 | `Ball.isRevealed`、`applyMove` |
| F3 | 挑戰關與每日挑戰 | `LevelGenerator` |
| F4 | 撤銷、重開、提示、+1 空管 | `GameViewModel`、`HintSolver` |
| F5 | 進度與盤面續玩 | `UserPreferencesRepository`、`BoardStateCodec` |
| F6 | 關卡選擇、星等與最佳步數 | `LevelSelectScreen` |
| F7 | 成就系統 | `Achievement`、`AchievementsScreen` |
| F8 | 外觀皮膚與解鎖 | `BallSkin`、`TubeSkin`、`SkinsScreen` |
| F9 | 主題、音效、震動、色盲模式 | `SettingsScreen`、`SoundManager`、`HapticsHelper` |
| F10 | 版本、授權與隱私 | `AboutScreen` |

## 3. 使用情境（Use Cases）

1. **進行一般關卡**：使用者載入目前關卡，透過點選試管移動彩球，直到所有顏色分類完成，系統記錄最佳步數並解鎖下一關。
2. **遭遇神秘球**：使用者移開上方球，系統揭曉底下隱藏球的顏色；撤銷時回到隱藏狀態。
3. **卡關求助**：使用者點選提示取得下一步；或使用撤銷、+1 空管、重開突破僵局。
4. **挑戰每日關卡**：使用者開始當日固定盤面，完成後累積連勝；中途離開可續玩。
5. **瀏覽與重玩**：使用者從關卡選擇頁挑選已解鎖關卡重玩，並查看星等。
6. **個人化設定**：使用者切換主題、動態配色、音效、震動、色盲模式與連續搬移。
7. **檢視成就與關於資訊**：使用者查看成就進度、版本與授權隱私。

## 4. 遊戲狀態機

```mermaid
stateDiagram-v2
    [*] --> Loading
    Loading --> Playing: 載入成功
    Loading --> Error: 載入失敗
    Error --> Loading: 重試
    Playing --> Playing: 移動 / 撤銷 / 加空管 / 提示
    Playing --> Stuck: 無有效步
    Stuck --> Playing: 撤銷 / 重開 / 加空管
    Playing --> Won: 所有顏色分類完成
    Won --> Playing: 下一關 / 再玩一次
    Won --> [*]: 離開
```

- **Loading**：顯示載入畫面；`LevelGenerator` 於背景執行。
- **Error**：顯示錯誤與重試。
- **Playing**：正常遊玩。
- **Stuck**：偵測到疑似死局，顯示救援卡片，但仍允許操作。
- **Won**：顯示過關對話框、星等、解鎖資訊與下一步。

## 5. 資料模型

```mermaid
classDiagram
    class Ball {
        +Int id
        +BallColor color
        +Boolean isRevealed
    }
    class Tube {
        +Int id
        +List~Ball~ balls
        +Int capacity
        +isEmpty()
        +isFull()
        +isSolved()
    }
    class MoveRecord {
        +Int fromIndex
        +Int toIndex
        +Ball movedBall
        +Int? revealedBallId
        +Int groupId
    }
    class LevelConfig {
        +Int levelNumber
        +LevelType levelType
        +Int colorCount
        +Int emptyTubeCount
        +List~Tube~ tubes
        +String? dailyDateIso
    }
    class SavedBoardState {
        +Int levelNumber
        +List~Tube~ tubes
        +Int moveCount
        +Boolean extraTubeAdded
        +List~MoveRecord~ moveHistory
        +String? dailyDateIso
    }
    class UserPreferences {
        +Int currentLevel
        +Int highestLevel
        +Map~Int,Int~ levelBestMoves
        +Set~String~ dailyCompletedDates
        +Int dailyStreak
        ...
    }
    LevelConfig "1" o-- "*" Tube
    Tube "1" o-- "*" Ball
    SavedBoardState "1" o-- "*" Tube
    SavedBoardState "1" o-- "*" MoveRecord
```

### 5.1 關卡與顏色

- `Tube.capacity` 預設 4，可隨存檔格式保留（上限 8 以相容舊資料）。
- `Tube.isSolved` 需同時滿足：容量已滿、所有球同色且皆已揭曉。
- `BallColor` 共 12 色，每色對應色盲編號符號。

### 5.2 關卡組態規則

| 關卡 | 類型 | 顏色數 |
| --- | --- | --- |
| 1 | 一般 | 3 |
| 2 | 一般 | 4 |
| 3–4 | 一般 | 5 |
| 5 | 神秘 | 5 |
| 6 | 一般 | 6 |
| 10 | 挑戰 | 基礎 + 1 |
| 10 以上 | 每 3 關遞增 | 上限 12 |

空管數固定為 2，另有每關一次的 +1 空管。

## 6. 互動與流程設計

### 6.1 移動流程

```mermaid
flowchart TD
    A[點選試管] --> B{已選取?}
    B -- 否 --> C{該管可拿球?}
    C -- 否 --> X[抖動 + 錯誤音]
    C -- 是 --> D[選取該管 + 拿起音]
    B -- 是 --> E{同一個管?}
    E -- 是 --> F[取消選取]
    E -- 否 --> G{可放入?}
    G -- 否 --> H{目標管可拿球?}
    H -- 是 --> I[改選目標管]
    H -- 否 --> X
    G -- 是 --> J[套用移動/批次移動]
    J --> K{所有顏色完成?}
    K -- 是 --> L[過關演出 + 記錄]
    K -- 否 --> M{死局?}
    M -- 是 --> N[顯示死局救援]
    M -- 否 --> O[持久化盤面]
```

### 6.2 每日挑戰流程

1. 依裝置日期計算 `epochDay`，週末使用 8 色、平日 7 色。
2. 以固定 Seed 生成盤面。
3. 優先載入同日期的未完成盤面快照續玩（除使用者選擇重玩）。
4. 完成後記錄完成日期、更新連勝與最佳連勝（重玩同一天不重複累加統計）。
5. 連勝有效性依「最後完成日期」計算，中斷後顯示為 0。

## 7. 介面設計

```mermaid
graph LR
    Game[遊戲畫面] --> Levels[關卡選擇]
    Game --> Skins[外觀與皮膚]
    Game --> Settings[設定]
    Settings --> Achievements[成就]
    Settings --> About[關於]
```

- **遊戲畫面**：TopAppBar（關卡標題/模式徽章）、試管網格、步數、輔助工具列、提示與死局卡、過關對話框。
- **關卡選擇**：每日挑戰卡 + 章節式 3 欄網格，顯示鎖頭、類型徽章、最佳步數與星等。
- **外觀與皮膚**：即時預覽 + 球體/試管解鎖清單。
- **設定**：分區卡片（顯示與外觀、音效與觸覺、遊戲紀錄與其他）。
- **關於**：版本名稱/代碼、授權、第三方元件、隱私說明。
- **成就**：10 項成就列表與解鎖狀態。

設計規範：間距為 4dp 倍數、圓角 12dp、僅使用 Material 3 元件、顏色集中於 `ui/theme/Color.kt`。

## 8. 錯誤處理與邊界情況

- **載入失敗**：顯示錯誤畫面與重試按鈕。
- **盤面毀損**：`BoardStateCodec.decodeBoardState` 驗證失敗時回傳 `null`，改以新關卡載入。
- **競態**：載入使用 `loadRevision`；提示使用 `boardRevision` 與 Job 取消。
- **批次撤銷**：以 `groupId` 整批還原，避免部分還原破壞盤面一致性。
- **音效資源**：`SoundPool` 以 `ConcurrentHashMap` 管理，`release()` 取消協程並釋放。
- **權限**：震動權限為一般權限；若 OEM 限制則忽略例外，不影響遊戲。

## 9. 無障礙與視覺友善

- 所有可點擊元件提供 `contentDescription`。
- 試管朗讀「第 N 支試管、內容、已選取/已完成/空管」。
- 彩球朗讀顏色與隱藏狀態；星等提供「獲得 N 顆星」描述。
- 色盲模式以數字輔助；橘、黃、萊姆、青等亮色球使用深色符號以提升對比。
- 空間允許時維持 48dp 觸控目標。

## 10. 測試策略

- 領域層以 JUnit 單元測試涵蓋：移動合法性、批次移動與撤銷、神秘球揭曉/還原、關卡可解性、提示求解、盤面編解碼 round-trip 與毀損容錯、每日連勝計算。
- ViewModel 行為透過純函式化設計降低對 Android 的依賴（連勝與星等計算抽為可測試邏輯）。
- 建議後續補充 Compose UI 測試與實機/模擬器驗證。

詳見 [測試指南](TESTING.md)。

## 11. 已知限制與未來方向

- 純離線單機，無雲端同步與跨裝置備份。
- 尚未實機驗證所有螢幕尺寸（含 320dp 小螢幕）與預測返回動畫。
- 尚未加入 Compose 儀器化 UI 測試。
- 可考慮：更多關卡變化、音效主題、成就擴充、無障礙焦點順序優化。
