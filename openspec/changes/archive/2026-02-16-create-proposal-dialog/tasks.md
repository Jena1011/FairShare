## 1. IssueDetailScreen 結構調整

- [x] 1.1 將 proposals 載入邏輯提取為 `reloadProposals()` 函數，支援建立後重新載入
- [x] 1.2 新增 `snackbarHostState` 和 `showCreateDialog` 狀態變數
- [x] 1.3 在 Scaffold 加入 `snackbarHost` 和 `floatingActionButton`（FAB 顯示「+」，點擊時檢查登入狀態）

## 2. CreateProposalDialog 實作

- [x] 2.1 建立 `CreateProposalDialog` composable，包含 title、description、deadline 三個 OutlinedTextField
- [x] 2.2 實作表單驗證：title 和 description 非空才啟用提交按鈕；deadline 格式驗證（`yyyy-MM-dd` 或 `yyyy-MM-ddTHH:mm`）
- [x] 2.3 實作 deadline 格式補全：若用戶只輸入日期，自動附加 `T23:59:00Z`
- [x] 2.4 實作提交邏輯：呼叫 `ApiClient.createProposal(issueId, CreateProposalRequest)`，成功後關閉 Dialog 並呼叫 `reloadProposals()`
- [x] 2.5 實作 loading 和 error 狀態：提交中禁用所有欄位和按鈕並顯示 spinner；失敗時顯示錯誤訊息

## 3. 驗證

- [x] 3.1 手動測試：登入 → 進入議題 → 點擊 FAB → 填寫表單 → 提交 → 確認方案列表更新
- [x] 3.2 手動測試：未登入時點擊 FAB → 確認顯示 snackbar 提示
