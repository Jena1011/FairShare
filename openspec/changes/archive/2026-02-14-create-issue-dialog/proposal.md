## Why

IssueListScreen 的 FAB 按鈕目前是空實作（`/* TODO: create issue dialog */`）。使用者無法從前端建立新議題，必須透過 API 手動操作。這限制了平台的基本可用性——任何人都應該能提出公共議題（設計文件 §2）。

## What Changes

- 在 IssueListScreen 中實作「建立議題」Dialog
- 使用者點擊 FAB → 彈出 Dialog → 輸入 title、description、tags → 呼叫 API → 重新載入列表
- 未登入時顯示提示訊息

## Capabilities

### New Capabilities
- `create-issue-dialog`: 使用者可從議題列表畫面直接建立新議題，包含表單驗證、API 呼叫、錯誤處理

### Modified Capabilities
<!-- No existing spec-level behavior changes -->

## Impact

- `composeApp/src/commonMain/kotlin/com/fairshare/ui/screens/IssueListScreen.kt`: 新增 CreateIssueDialog composable 和 FAB 互動邏輯
