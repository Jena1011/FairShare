## Context

ProfileScreen 的「我支持的方案」區塊目前顯示截斷的 `proposalId`，因為 `PledgeDto` 不含方案標題。資料來源是 `GET /users/me/pledges`，server 端的 `PledgeRepository.findByUser()` 只查 Pledges table。

## Goals / Non-Goals

**Goals:**
- Pledge 方塊顯示方案標題
- 最小化變更範圍

**Non-Goals:**
- 不改變其他使用 PledgeDto 的 endpoint 行為（新增欄位為 nullable，向下相容）
- 不重新設計 pledge 卡片的整體 UI

## Decisions

### D1: PledgeDto 新增 `proposalTitle: String?` nullable 欄位

在 shared model 加欄位，預設 `null`。只有 `findByUser` 路徑填入值，其他現有的 pledge 查詢（`findByProposal`、`findByUserAndProposal`、`create`）不受影響，回傳 `null` 即可。

替代方案：前端另打一支 API 查 proposal title → 增加網路請求數，不值得。

### D2: Server 端用 Exposed join 查詢

`PledgeRepository.findByUser()` 改為 `Pledges innerJoin Proposals`，select 時一併取出 `Proposals.title`。只改這一個 method，影響範圍最小。

## Risks / Trade-offs

- PledgeDto 新增 nullable 欄位，序列化向下相容（`null` 時 JSON 不輸出該欄位，前端已有的程式碼不受影響）。
