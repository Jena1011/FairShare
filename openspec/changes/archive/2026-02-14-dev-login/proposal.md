## Why

目前登入流程依賴 OAuth（Google/LINE），但 MVP 實驗階段尚未接入第三方 OAuth，導致無法測試需要登入的功能（建立議題、出資等）。需要一個極簡的開發用登入方式，讓任何人輸入名稱即可登入。

## What Changes

- 後端新增 `POST /auth/dev-login` endpoint，只需提供名稱即可建立/取得用戶並回傳 JWT
- 前端新增登入 Dialog，讓使用者輸入名稱後呼叫 dev-login API
- 前端頂部欄位顯示登入狀態，提供登入/登出操作
- 前端 ApiClient 新增 devLogin 方法

## Capabilities

### New Capabilities
- `dev-login`: 實驗階段的簡易登入機制，輸入任意名稱即可登入

### Modified Capabilities

## Impact

- `server/src/main/kotlin/com/fairshare/routes/AuthRoutes.kt`: 新增 dev-login endpoint
- `composeApp/src/commonMain/kotlin/com/fairshare/data/ApiClient.kt`: 新增 devLogin 方法
- `composeApp/src/commonMain/kotlin/com/fairshare/ui/screens/IssueListScreen.kt`: 頂部欄位顯示登入狀態
