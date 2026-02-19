# FairShare — 接案機制（Bidding System）設計文件

**日期**：2026-02-18
**狀態**：已核准
**更新**：2026-02-19（同步實作後的命名變更）

---

## 1. 背景與動機

FairShare 現有流程為：市民提出議題 → 提出方案 → 出資（Pledge）→ 結算。但募資成功後的「執行環節」是空白的——沒有機制確保方案被有效執行。

### 問題

- 一般公益專案依靠志願者自願執行，品質常不被要求
- 政府處理公共事務形同獨佔市場：民眾先付錢（繳稅），政府執行，無論品質民眾都得接受

### 解決方案

建立接案機制，讓募資成功的方案透過合理的商業機制，由專業人士規劃和執行。

---

## 2. 執行方式（executionType）

提案人在**建立方案時**決定執行方式，此選擇對所有人可見（含出資者）。

| 值 | 說明 | 適用場景 |
|---|---|---|
| `PLATFORM_MANAGED` | 平台管理方直接執行任務 | 任務明確、簡單的提案 |
| `OPEN_BID` | 公開招標，出資者投票選承接人 | 需要專業規劃的複雜提案 |

設計考量：不提供「提案人自行執行」選項，以避免提案者圖利自己。

---

## 3. 資料模型

### 3.1 Proposal 擴展

**新增欄位：**

| 欄位 | 類型 | 說明 |
|------|------|------|
| executionType | Enum | `PLATFORM_MANAGED` / `OPEN_BID`，建立時決定 |
| biddingDeadline | Timestamp? | 投標截止時間（僅 OPEN_BID，必須晚於 fundingDeadline） |
| votingDeadline | Timestamp? | 投票截止時間（僅 OPEN_BID，必須晚於 biddingDeadline） |

**Proposal.status 擴展：**

```
FUNDING → FUNDED → BIDDING → EXECUTING → COMPLETED
                 ↘ (PLATFORM_MANAGED) → EXECUTING → COMPLETED
         → FUNDING_FAILED
         → CANCELLED
```

注意：`FUNDED` 是瞬態——結算成功後立即轉為 `BIDDING`（OPEN_BID）或 `EXECUTING`（PLATFORM_MANAGED），不會停留在 `FUNDED`。

| 狀態 | 說明 |
|------|------|
| FUNDING | 募資中 |
| FUNDED | 募資成功（瞬態，立即轉為下一狀態） |
| FUNDING_FAILED | 募資失敗 |
| BIDDING | 開放投標中（僅 OPEN_BID） |
| EXECUTING | 執行中 |
| COMPLETED | 已完成驗收 |
| CANCELLED | 已取消（無人投標等情境） |

### 3.2 Contractor（接案者）— 新實體

| 欄位 | 類型 | 說明 |
|------|------|------|
| id | UUID | 主鍵 |
| userId | UUID | 擁有者帳號（FK → User） |
| type | Enum | `INDIVIDUAL`（個人）/ `TEAM`（團隊） |
| displayName | String | 接案者名稱（個人名或團隊名稱） |
| description | String | 自我介紹、專業背景、過往經歷 |
| createdAt | Timestamp | 登記時間 |

**關係與限制：**

- User 1:N Contractor（一人可登記多個接案身份，如個人 + 團隊）
- 只有已登記 Contractor 的用戶才能投標

### 3.3 Bid（投標）— 新實體

| 欄位 | 類型 | 說明 |
|------|------|------|
| id | UUID | 主鍵 |
| proposalId | UUID | 所屬方案（FK → Proposal） |
| contractorId | UUID | 投標者（FK → Contractor） |
| amount | Long | 報價（分為單位，≤ Proposal.totalRaised） |
| description | String | 執行計畫說明 |
| status | Enum | `PENDING` / `SELECTED` / `REJECTED` / `WITHDRAWN` |
| createdAt | Timestamp | 建立時間 |

**限制：**

- 同一 Contractor 對同一 Proposal 只能提交一個 Bid
- 只有 `status = BIDDING` 的 Proposal 才接受 Bid
- `price` 必須 ≤ `Proposal.totalRaised`
- 提案人（Proposal.creatorId）不能對自己的方案投標
- 招標截止前可更新 Bid（覆蓋原內容）

### 3.4 BidVote（投票）— 新實體

| 欄位 | 類型 | 說明 |
|------|------|------|
| id | UUID | 主鍵 |
| bidId | UUID | 投給哪個 Bid（FK → Bid） |
| userId | UUID | 投票者（FK → User） |
| createdAt | Timestamp | 投票時間 |

**限制：**

- 投票者必須是該 Proposal 的出資者（有 Pledge）
- 每位出資者對同一 Proposal 只能投一票（投給其中一個 Bid）
- MVP 採一人一票，不依出資金額加權
- 投票截止前可改票（刪除舊票再投新票）

---

## 4. 流程

### 4.1 OPEN_BID 時間軸

```
建立方案時設定 → fundingDeadline（募資截止）→ biddingDeadline（投標截止）→ votingDeadline（投票截止）

[--- 募資期 ---][------- 招標期 -------][------ 投票期 ------]
                 (接案者提交 Bid)          (出資者投票)
                 (不再接受新 Bid 後)        (計票、決定中標者)
```

### 4.2 PLATFORM_MANAGED 流程

```
建立方案(executionType=PLATFORM_MANAGED)
  → FUNDING → 募資結算 → FUNDED → 直接進入 EXECUTING（平台執行）→ COMPLETED
                       → FUNDING_FAILED（結束）
```

### 4.3 OPEN_BID 流程

```
建立方案(executionType=OPEN_BID, biddingDeadline, votingDeadline)
  → FUNDING → 募資結算 → FUNDED → BIDDING → 投票截止 → 計票 → EXECUTING → COMPLETED
                       → FUNDING_FAILED（結束）
```

### 4.4 投標截止後計票

- 得票最高者中標 → Bid.status = SELECTED，其餘 REJECTED → Proposal 進入 EXECUTING
- 平手 → 提案人從平手者中選擇

### 4.5 MVP 驗收

執行者提交成果 → 提案人確認完成 → COMPLETED → 撥款

---

## 5. 邊界情境

| 情境 | 處理方式 |
|------|----------|
| 無人投標 | 提案人可選擇：延長投標期 / 轉為 PLATFORM_MANAGED（平台可拒絕）/ 取消 |
| 投票平手 | 提案人從平手者中選擇 |
| 無人投票 | 視同無人投標，提案人可延長或轉 PLATFORM_MANAGED（平台可拒絕）/ 取消 |
| 出資者改票 | 投票截止前可改票 |
| 接案者修改 Bid | 招標截止前可更新 |
| 提案取消 | 募資金額退回出資者（MVP 無實際金流，僅標記狀態） |

---

## 6. API

### 6.1 Contractor API（新增）

| 方法 | 路徑 | 說明 |
|------|------|------|
| POST | /contractors | 登記為接案者 |
| GET | /contractors/me | 我的接案者身份列表 |
| PUT | /contractors/{id} | 更新接案者資訊 |
| GET | /contractors/{id} | 查看接案者公開資訊 |

### 6.2 Bid API（新增）

| 方法 | 路徑 | 說明 |
|------|------|------|
| GET | /proposals/{id}/bids | 該方案的所有投標列表 |
| POST | /proposals/{id}/bids | 提交投標（計畫 + 報價） |
| PUT | /bids/{id} | 更新投標（招標截止前） |

### 6.3 Vote API（新增）

| 方法 | 路徑 | 說明 |
|------|------|------|
| POST | /bids/{id}/vote | 對某個 Bid 投票 |

### 6.4 Proposal API（修改）

| 方法 | 路徑 | 說明 |
|------|------|------|
| POST | /issues/{id}/proposals | 建立方案（新增 executionType, biddingDeadline, votingDeadline） |
| POST | /proposals/{id}/select-bid | 平手時提案人選擇中標者 |
| POST | /proposals/{id}/complete | 標記完成（驗收） |

---

## 7. 前端畫面

### 7.1 修改的畫面

- **建立方案頁**：新增 executionType 選擇器、biddingDeadline / votingDeadline 輸入框（OPEN_BID 時顯示）
- **方案詳情頁**：顯示 executionType 標籤（「平台執行」/「公開招標」）；BIDDING 狀態時顯示投標列表和投票按鈕
- **方案卡片**：加上小標籤顯示執行方式

### 7.2 新增的畫面

- **登記接案者頁面**：填寫類型（個人/團隊）、名稱、簡介
- **投標頁**：接案者填寫執行計畫和報價，選擇以哪個接案身份投標
- **投標列表 / 投票頁**：出資者瀏覽所有 Bid，查看計畫、報價和接案者資訊，投票選擇

---

## 8. 排程擴展

現有排程器每分鐘掃描到期 Proposal。擴展處理：

1. **募資結算後自動轉狀態**：OPEN_BID → BIDDING；PLATFORM_MANAGED → EXECUTING（已實作）
2. **投標截止**：狀態從 BIDDING 進入投票期（不接受新 Bid，但 Proposal.status 仍為 BIDDING）
3. **投票截止自動計票**：掃描到期的 BIDDING 方案，計票，得票最高者中標

---

## 9. 不在 MVP 範圍（未來迭代）

- 里程碑分期付款
- 出資者投票驗收（MVP 用提案人確認）
- 接案者評價 / 信譽系統
- 爭議仲裁機制
- 投票加權（依出資金額）
- 團隊類型 Contractor 的成員管理
- 接案者資格認證
