## Context

IssueListScreen 已有 FAB 按鈕，但 onClick 為空。後端 `POST /issues` API 和前端 `ApiClient.createIssue()` 都已就緒。只需在 UI 層實作 Dialog 串接既有 API。

## Goals / Non-Goals

**Goals:**
- 實作可用的 Create Issue Dialog，串接既有 API
- 處理表單驗證、loading 狀態、錯誤回饋

**Non-Goals:**
- 不做 rich text editor（MVP 用純文字）
- 不做 tag autocomplete 或 chip input（MVP 用逗號分隔）
- 不做圖片上傳

## Decisions

### Decision 1: 使用 AlertDialog composable

在 IssueListScreen 內使用 Material 3 `AlertDialog`，而非獨立畫面或 bottom sheet。原因：
- 建立議題是輕量操作（3 個欄位）
- AlertDialog 不需要修改 navigation 架構
- 與現有程式碼模式一致（其他 screen 也是自包含的 composable）

### Decision 2: 表單狀態管理

在 IssueListScreen 內用 `remember` 管理 dialog 狀態（showDialog、title、description、tags、submitting、error）。不額外抽出 ViewModel——對此範圍而言不必要。

### Decision 3: 未登入處理

使用 `SnackbarHost` 在 Scaffold 中顯示提示，而非彈出另一個 Dialog。簡潔且不打斷流程。
