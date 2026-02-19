## Context

FairShare 現有流程為 FUNDING → SUCCESS / FAILED 兩種終態。募資成功後無後續機制。此 change 擴展 Proposal 生命週期，為後續接案機制（Contractor、Bid、Vote）建立基礎。

現有程式碼：
- `ProposalStatus` enum 只有 `FUNDING`、`SUCCESS`、`FAILED`
- `SettlementService` 結算後只設 SUCCESS 或 FAILED
- `CreateProposalRequest` 只有 title、description、deadline
- DB Proposals 表無 executionType 相關欄位

## Goals / Non-Goals

**Goals:**
- 讓提案人建立方案時選擇執行方式（PLATFORM_MANAGED / OPEN_BID）
- 擴展 ProposalStatus 支援完整生命週期（BIDDING、EXECUTING、COMPLETED、CANCELLED）
- 結算後自動根據 executionType 轉入正確狀態
- 預先建立所有 DB 表和 shared DTOs，避免後續 change 做 schema migration
- 建立方案 UI 支援新欄位輸入和驗證

**Non-Goals:**
- 不實作 Contractor 註冊/管理功能（後續 change）
- 不實作投標/投票/計票流程（後續 change）
- 不實作 BidListScreen、BidSubmissionScreen 等前端畫面（後續 change）
- 不修改 ProposalDetailScreen 的狀態顯示（後續 change）

## Decisions

### Decision 1: 一次建立所有 DB 表（Contractors、Bids、BidVotes）

雖然本 change 只用到 Proposals 擴展欄位，但一次建好所有表：
- 避免後續 change 需要處理 schema migration
- Exposed ORM 的 `SchemaUtils.create()` 會自動跳過已存在的表
- 表建立不影響現有功能

替代方案：只建 Proposals 新欄位 → 後續 change 各自建表。捨棄原因：增加 migration 複雜度。

### Decision 2: 預先建立所有 shared DTOs

同理，一次建立 ContractorDto、BidDto、BidVoteDto 等：
- shared module 的 DTO 不影響運行時行為
- 使用 default 值確保向下相容（如 `executionType = PLATFORM_MANAGED`）
- 後續 change 可直接使用，不需再修改 shared

### Decision 3: 重命名 SUCCESS → FUNDED、FAILED → FUNDING_FAILED

原命名在新增 COMPLETED/CANCELLED 後語意不清：「SUCCESS 成功什麼？」「FAILED 失敗什麼？」。改為 FUNDED / FUNDING_FAILED，每個狀態可獨立理解。

### Decision 4: FUNDED 作為瞬態

結算成功後不停留在 FUNDED，直接轉入：
- PLATFORM_MANAGED → EXECUTING
- OPEN_BID → BIDDING

這簡化了狀態機，FUNDED 僅在設計文件中作為邏輯概念存在。

替代方案：先設 FUNDED 再由排程器轉換 → 增加不必要的中間態和排程複雜度。

### Decision 5: 重命名 deadline → fundingDeadline

新增 biddingDeadline、votingDeadline 後，原有 `deadline` 語意不明。統一命名為 `fundingDeadline`，三個 deadline 自解釋：

```
fundingDeadline < biddingDeadline < votingDeadline
```

BREAKING 變更，影響 shared DTO、DB 欄位、server 全層、composeApp 全層。因 MVP 早期，DB 可重建，成本可控。

### Decision 6: OPEN_BID 時間驗證

建立方案時驗證：`deadline < biddingDeadline < votingDeadline`。驗證放在 Route 層（ProposalRoutes），不在 Repository 層，保持 Repository 單純的 CRUD 職責。

## Risks / Trade-offs

- **預建表的風險**：後續設計若改變 Bid/BidVote 結構，需 drop 並重建表 → 因為是 MVP 開發階段，`SchemaUtils.create()` 不處理 ALTER，可手動重建 DB。可接受。
- **DTO default 值**：`executionType = PLATFORM_MANAGED` 作為 default → 既有方案不受影響，但 client 需注意舊方案不會有 biddingDeadline/votingDeadline。
