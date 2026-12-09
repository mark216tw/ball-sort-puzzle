# 彩球拼圖（Ball Sort Puzzle）

一款以 **Kotlin + Jetpack Compose + Material 3** 打造的純離線彩球分類益智 Android 遊戲。

- 應用程式 ID：`com.example.ballsort`
- 目前版本：`1.0.0-prerelease`（測試發行）
- 授權：MIT License

> 本專案目前發佈的是 **Pre-release 測試版本**，用於驗證功能與安裝流程，並非正式上架版本。

## 專案簡介

「彩球拼圖」是一款規則簡單、耐玩度高的分類益智遊戲。玩家透過點選試管拿起頂端彩球，再點選另一支試管放下，將同色球集中到同一支試管中；每支試管容量為 4 顆球，集滿 4 顆同色球即完成該管，所有顏色都分類完成即可過關。

遊戲全程離線運作，不含廣告、不連網、不收集個人資料，並以 Material 3 設計語言提供淺色／深色／跟隨系統與動態配色等外觀選項。

## 主要功能

- **核心益智玩法**：直覺的選球／落球操作、三段式彈起手感、跨試管拋物線飛行動畫、無效操作抖動提示與過關彩帶特效。
- **特殊關卡**
  - **神秘關（每 5 關）**：底層球為 `?` 隱藏狀態，移開上方球後才會揭曉顏色。
  - **挑戰關（每 10 關）**：更高的顏色數與更緊湊的盤面配置。
  - **每日挑戰**：依日期固定 Seed 生成當日專屬盤面，離線追蹤完成紀錄與連勝天數。
- **關卡選擇與自動續玩**：關卡以每 10 關一章分段；可回頭重玩已解鎖關卡並查看最佳步數與三星評價。一般關卡與每日挑戰皆支援盤面進度自動儲存與續玩。
- **成就與首次教學**：內建 10 項成就與三步驟首次遊玩教學。
- **輔助工具**：完整步驟撤銷（Undo，含隱藏球狀態還原）、重開（Restart）、啟發式提示（Hint）、死局主動救援提示、每關限一次加一支緩衝空管（+1 Tube）。
- **音效與觸覺回饋**：內建以程式即時合成並透過 `SoundPool` 播放的 6 種音效，以及可調整的震動回饋，不依賴外部音檔。
- **外觀主題與視覺友善**：4 種球體風格（經典光澤／糖果條紋／幾何寶石／星空星球）與 3 種試管造型（經典玻璃／霓虹光框／復古木座），依通關進度解鎖；支援色盲友善編號模式與無障礙語意朗讀。
- **Material 3 設定與關於**：支援 Material You 動態配色、淺色／深色／跟隨系統模式、DataStore 進度與統計儲存、About 版本／第三方授權／隱私說明；提供繁體中文與英文介面。

## 下載與安裝

1. 前往本專案的 **Releases** 頁面。
2. 下載 `app-prerelease.apk`（Pre-release 測試版本）。
3. 在 Android 裝置上允許「安裝未知來源應用程式」後安裝。

> 此 APK 為「啟用 R8 壓縮、使用 Debug 金鑰簽署」的測試發行版本，僅供測試，不建議作為正式發佈或長期使用。

## 技術基線

| 項目 | 版本 |
| --- | --- |
| 語言 | Kotlin 2.1.20 |
| UI | Jetpack Compose + Material 3（Compose BOM 2025.05.00） |
| compileSdk / targetSdk | 36 |
| minSdk | 26（Android 8.0） |
| Java / JVM Target | 17 |
| 建置 | Gradle 8.13 + Android Gradle Plugin 8.10.0 + Version Catalog |
| 資料儲存 | DataStore Preferences（本機） |

## 專案結構

```
app/src/main/java/com/example/ballsort/
├── MainActivity.kt                # 進入點，建立 ViewModel 與導覽
├── data/                          # 資料層
│   ├── UserPreferencesRepository.kt
│   └── BoardStateCodec.kt
├── domain/                        # 領域層（純 Kotlin，可單元測試）
│   ├── engine/
│   │   ├── GameEngine.kt          # 移動、批次移動、撤銷、勝負與死局判定
│   │   ├── LevelGenerator.kt      # 固定 Seed 關卡生成與星等計算
│   │   └── HintSolver.kt          # 有界最佳優先提示求解與可解性驗證
│   └── model/                     # 球、試管、關卡、皮膚、成就等模型
├── ui/                            # 介面層
│   ├── game/                      # 遊戲畫面、ViewModel、UI 狀態與元件
│   ├── levels/                    # 關卡選擇
│   ├── skins/                     # 外觀皮膚
│   ├── achievements/              # 成就
│   ├── settings/                  # 設定
│   ├── about/                     # 關於
│   ├── navigation/                # NavHost 導覽
│   └── theme/                     # Material 3 主題、色彩、字型
└── util/                          # 音效與觸覺回饋
app/src/main/res/                  # 字串、主題、啟動圖示
app/src/test/                      # 單元測試
gradle/libs.versions.toml          # 版本目錄
```

## 建置與測試

需要 Android SDK（`ANDROID_HOME` 或 `local.properties`）與 JDK 17 以上。

```powershell
# 執行單元測試
.\gradlew.bat test

# 建置 Debug APK（日常開發）
.\gradlew.bat assembleDebug

# 建置測試發行版 APK（R8 壓縮 + Debug 金鑰簽署，版本 1.0.0-prerelease）
.\gradlew.bat assemblePrerelease
```

輸出位置：

- Debug：`app/build/outputs/apk/debug/app-debug.apk`
- 測試發行：`app/build/outputs/apk/prerelease/app-prerelease.apk`

`prerelease` build type 會啟用 R8 程式碼壓縮與資源縮減，並以 Debug 金鑰簽署，僅供測試；正式上架請使用 `release` build type 與正式簽章金鑰。

## 版本策略

版本號採用語意化版本（`主.次.修`）。`prerelease` 建置會自動附加 `-prerelease` 後綴。本次公開測試發行以 base version `1.0.0` 產生 `1.0.0-prerelease`。

## 文件索引

- [使用指南](docs/USER_GUIDE.md)
- [系統架構與技術文件](docs/ARCHITECTURE.md)
- [系統設計文件](docs/SYSTEM_DESIGN.md)
- [測試指南](docs/TESTING.md)
- [隱私權政策](docs/PRIVACY.md)
- [開發紀錄](docs/DEV_LOG.md)
- [變更紀錄](CHANGELOG.md)
- [版本發行說明](RELEASE_NOTES.md)

## 授權

本專案採用 [MIT License](LICENSE) 授權。

第三方開源元件（Jetpack Compose、AndroidX、Kotlin 等）依其原始授權條款提供。

## 作者

- mark216tw &lt;mark216tw@gmail.com&gt;
