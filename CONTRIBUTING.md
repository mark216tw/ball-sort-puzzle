# 貢獻指南

感謝您對「彩球拼圖」的關注！本專案歡迎問題回報與改進建議。

## 回報問題

請於 GitHub Issues 提供：

- 重現步驟
- 預期結果與實際結果
- 裝置型號、Android 版本與 App 版本（`versionCode` / `versionName`）
- 必要的截圖或螢幕錄影

請勿在 Issues 中公開任何敏感資訊。

## 提交變更

1. 先建立 Issue 討論欲修改的內容。
2. 從 `main` 建立功能分支，例如 `feature/your-change`。
3. 遵循專案的程式碼風格：
   - Kotlin，4 空格縮排。
   - 類名 PascalCase、函式／變數 camelCase、常數 UPPER_SNAKE_CASE。
   - Compose 函式 PascalCase，可預覽者加 `@Preview`。
   - 文案放 `res/values/strings.xml`，預設繁體中文。
   - 顏色集中於 `ui/theme/Color.kt`，不寫死 `Color(0xFF...)`。
4. 完成後執行：
   ```powershell
   .\gradlew.bat test
   .\gradlew.bat assembleDebug
   ```
5. 更新 `docs/DEV_LOG.md`，並視需要更新 `CHANGELOG.md` 與 `RELEASE_NOTES.md`。
6. 送出 Pull Request，說明動機、變更內容與測試方式。

## 禁止事項

- 不要提交 `local.properties`、keystore、`.gradle/`、`build/`。
- 不要將 API Key、密碼或金鑰寫入原始碼或版本控制。
- 不要留下 `TODO` 當作完成功能，或保留測試假資料與除錯 Log。

## 授權

本專案採用 [MIT License](LICENSE)。提交貢獻即表示您同意以相同授權釋出您的貢獻。
