## Why

IssueDetailScreen 目前只顯示議題描述和方案列表，缺少建立新提案的入口。用戶無法完成「建立議題 → 建立提案 → 出資」的核心流程，手動測試在這一步卡住。後端 API (`POST /issues/{issueId}/proposals`) 和 `ApiClient.createProposal()` 都已實作完成，只缺前端 UI。

## What Changes

- 在 `IssueDetailScreen` 新增 FAB 按鈕，登入後可點擊開啟建立提案對話框
- 新增 `CreateProposalDialog`，包含標題、描述、截止時間三個輸入欄位
- 對話框提交後呼叫 `ApiClient.createProposal()`，成功後重新載入方案列表
- 未登入時點擊 FAB 顯示提示訊息（與 IssueListScreen 行為一致）

## Capabilities

### New Capabilities
- `create-proposal-dialog`: IssueDetailScreen 上建立新提案的 FAB 按鈕與對話框，包含表單驗證、API 提交、錯誤處理

### Modified Capabilities

（無，不影響現有 spec 的需求）

## Impact

- **前端**：僅修改 `composeApp/.../screens/IssueDetailScreen.kt`，新增 FAB、Dialog、重新載入邏輯
- **後端**：無變更，API 已就緒
- **共享模組**：無變更，`CreateProposalRequest` DTO 已存在
- **模式參考**：`IssueListScreen.kt` 的 `CreateIssueDialog` + FAB 模式可直接複用
