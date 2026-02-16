## Context

IssueDetailScreen 目前只顯示議題描述與方案列表，缺少建立提案的 UI 入口。IssueListScreen 已有成熟的 FAB + Dialog 模式（CreateIssueDialog），可直接複用相同模式。

後端 `POST /issues/{issueId}/proposals` 和 `ApiClient.createProposal(issueId, CreateProposalRequest)` 已實作完成，前端只需補上 UI。

`CreateProposalRequest` 欄位：`title: String`, `description: String`, `deadline: String`（ISO 8601 格式）。

## Goals / Non-Goals

**Goals:**
- 在 IssueDetailScreen 提供建立提案的入口（FAB + Dialog）
- 與 IssueListScreen 的 CreateIssueDialog 保持一致的 UX 模式
- 提交成功後自動重新載入方案列表

**Non-Goals:**
- 不實作日期選擇器元件（使用文字輸入，格式如 `2026-03-15`）
- 不修改後端 API 或共享模組
- 不處理提案編輯或刪除功能

## Decisions

### Decision 1: 複用 IssueListScreen 的 FAB + Dialog 模式

直接在 IssueDetailScreen 加入 `Scaffold` 的 `floatingActionButton` 和 `AlertDialog`，與 CreateIssueDialog 的互動模式一致（登入檢查 → 開啟 Dialog → 表單驗證 → API 提交 → 關閉並重新載入）。

**替代方案**：導航到獨立的 CreateProposalScreen。但這需要新增 Screen sealed class variant 和 navigation 邏輯，且對於三個欄位的表單來說過重。

### Decision 2: Deadline 使用文字輸入

Compose Multiplatform Desktop 目前沒有原生的 DateTimePicker 元件。使用 OutlinedTextField 搭配 placeholder 提示格式（`yyyy-MM-ddTHH:mm`），並在提交前驗證格式。

**替代方案**：引入第三方日期選擇器。但增加依賴成本，且 MVP 階段文字輸入已足夠。

### Decision 3: IssueDetailScreen 改用 Scaffold 包裝

目前 IssueDetailScreen 已使用 Scaffold（含 TopAppBar），只需新增 `floatingActionButton` 和 `snackbarHost` 參數即可，不需要重構結構。

## Risks / Trade-offs

- **Deadline 格式錯誤**：用戶可能輸入無效格式 → 前端驗證 + 後端也有驗證，雙重保護
- **時區問題**：文字輸入不含時區資訊 → 附加 `T23:59:00` 預設時間，後端以 UTC 處理
