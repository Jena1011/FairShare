## Why

募資成功的方案目前缺乏「執行環節」。需要讓提案人在建立方案時選擇執行方式（平台執行或公開招標），並在募資結算後自動進入對應的下一階段。這是接案機制（Bidding System）的基礎——後續的 Contractor、Bid、Vote 功能都依賴此擴展。

## What Changes

- 新增 `ExecutionType` enum（`PLATFORM_MANAGED` / `OPEN_BID`）
- 擴展 `ProposalStatus` enum：重命名 `SUCCESS` → `FUNDED`、`FAILED` → `FUNDING_FAILED`，新增 `BIDDING`、`EXECUTING`、`COMPLETED`、`CANCELLED` 狀態
- 新增 `ContractorType`、`ContractorDto`、`BidDto`、`BidVoteDto` 等 shared DTOs（為後續 change 預備）
- 新增 API request/response DTOs（`CreateContractorRequest`、`CreateBidRequest`、`VoteBidRequest` 等）
- **BREAKING** 重命名 `deadline` → `fundingDeadline`（DTO、DB、API、UI 全面更新）
- 擴展 `CreateProposalRequest` 和 `ProposalDto` 加入 `executionType`、`biddingDeadline`、`votingDeadline`
- 擴展 Proposals DB 表新增三個欄位，並新增 Contractors、Bids、BidVotes 表
- 擴展 `ProposalRepository` 支援新欄位的讀寫和查詢
- 擴展 `ProposalRoutes` 建立方案時接受新參數並驗證
- 修改 `SettlementService` 結算後根據 executionType 轉入 `BIDDING` 或 `EXECUTING`
- 修改建立方案 Dialog，新增執行方式選擇和招標/投票截止日輸入
- 方案卡片顯示執行方式標籤

## Capabilities

### New Capabilities
- `proposal-execution-type`: 方案支援選擇執行方式（平台執行/公開招標），包含新狀態流轉、DB schema 擴展、建立方案 UI 變更

### Modified Capabilities
- `create-proposal-dialog`: 建立方案表單新增 executionType 選擇器和條件性 deadline 欄位

## Impact

- `shared/` — 新增 enums、DTOs、request types；修改 ProposalDto 和 CreateProposalRequest
- `server/db/Tables.kt` — 擴展 Proposals 表，新增 Contractors/Bids/BidVotes 表
- `server/db/DatabaseFactory.kt` — 註冊新表
- `server/repository/ProposalRepository.kt` — 新欄位映射和新查詢方法
- `server/routes/ProposalRoutes.kt` — 建立方案時解析和驗證新參數
- `server/service/SettlementService.kt` — 結算後狀態轉換邏輯
- `composeApp/ui/screens/IssueDetailScreen.kt` — CreateProposalDialog UI 擴展
