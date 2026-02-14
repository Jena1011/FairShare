## Context

後端已有 `POST /auth/login` 接受 OAuth 資料，但前端無 OAuth 整合。需要一個不依賴第三方服務的登入途徑。

## Goals / Non-Goals

**Goals:**
- 任何人輸入名稱即可登入，無需密碼或第三方服務
- 同一名稱重複登入時取得同一帳號
- 前端清楚顯示登入/未登入狀態

**Non-Goals:**
- 不做安全性驗證（這是實驗用途）
- 不做持久化 session（關閉 app 即登出）
- 不替換既有的 OAuth 流程，dev-login 是額外的 endpoint

## Decisions

### Decision 1: 使用 name 作為 deterministic ID

`providerId` 使用 `"dev-${name.lowercase()}"` 作為唯一識別。同一名稱（不分大小寫）會對應到同一帳號。Email 自動生成為 `"${name.lowercase()}@dev.fairshare"`。

### Decision 2: 新增獨立的 dev-login DTO

前端新增 `DevLoginRequest(name)` 而非重用 `OAuthLoginRequest`，保持語意清晰。因為只有一個欄位，直接定義在 ApiClient 旁邊即可，不需要放到 shared module。

### Decision 3: Top bar 整合

在 IssueListScreen 的 top bar actions 區域：
- 未登入 → 顯示「登入」按鈕，點擊彈出 Dialog
- 已登入 → 顯示使用者名稱 + 「個人」按鈕
