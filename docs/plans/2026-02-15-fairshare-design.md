# FairShare — 公共專案提案與募資平台設計文件

**日期**：2026-02-15
**狀態**：已核准

---

## 1. 專案概述

FairShare 是一個結合群眾募資（Crowdfunding）與賽局理論公共財負擔模式的平台。任何市民都可以在平台上提出公共議題、為議題提出解決方案、並以「個人預算偏好」的方式參與募資。平台會在募資期限到期後，透過逐層分攤演算法計算每人的實際支出，確保不違反任何人設定的上限。

### 核心理念

- 每個人對方案的合理預算有不同看法
- 每個人願意負擔的金額也不同
- 透過機制設計，讓最終的分攤結果尊重每個人的兩個約束條件
- 以 IQR 平均值作為成敗基準，避免極端值影響

---

## 2. 目標用戶

一般市民。任何人都可以：
- 提出公共議題
- 為議題提出解決方案
- 為方案設定預算上限與個人負擔上限

---

## 3. 資料模型

### User（用戶）
| 欄位 | 類型 | 說明 |
|------|------|------|
| id | UUID | 主鍵 |
| name | String | 暱稱 |
| email | String | Email |
| avatarUrl | String? | 頭像 URL |
| provider | String | 登入提供者（google / line） |
| providerId | String | 第三方 ID |
| createdAt | Timestamp | 建立時間 |

### Issue（公共議題）
| 欄位 | 類型 | 說明 |
|------|------|------|
| id | UUID | 主鍵 |
| title | String | 標題 |
| description | String | 描述 |
| tags | List\<String\> | 分類標籤 |
| creatorId | UUID | 建立者（FK → User） |
| createdAt | Timestamp | 建立時間 |

### Proposal（解決方案）
| 欄位 | 類型 | 說明 |
|------|------|------|
| id | UUID | 主鍵 |
| issueId | UUID | 所屬議題（FK → Issue） |
| title | String | 方案標題 |
| description | String | 方案說明 |
| deadline | Timestamp | 募資期限 |
| creatorId | UUID | 提案人（FK → User） |
| status | Enum | FUNDING / SUCCESS / FAILED |
| totalRaised | Long? | 結算後的募得金額（分為單位） |
| createdAt | Timestamp | 建立時間 |

### Pledge（出資承諾）
| 欄位 | 類型 | 說明 |
|------|------|------|
| id | UUID | 主鍵 |
| proposalId | UUID | 所屬方案（FK → Proposal） |
| userId | UUID | 支持者（FK → User） |
| budgetCap | Long | 該用戶認為的方案總預算上限（分為單位） |
| personalCap | Long | 該用戶個人負擔上限（分為單位） |
| actualAmount | Long? | 結算後的實際支出（分為單位） |
| createdAt | Timestamp | 建立時間 |

### 關係
- User 1:N Issue
- User 1:N Proposal
- Issue 1:N Proposal
- User 1:N Pledge
- Proposal 1:N Pledge
- 同一 User 對同一 Proposal 只能有一筆 Pledge

---

## 4. 核心結算演算法

### 輸入
某 Proposal 到期時的所有 Pledge 列表。

### 逐層分攤流程

1. 將所有 Pledge 依 `budgetCap` 由小到大排序
2. 初始化：`totalRaised = 0`，所有人 `paid = 0`，`activeList = 全部 Pledge`
3. 逐層處理（每層以下一個 budgetCap 為目標）：
   a. `gap = 當前層 budgetCap - totalRaised`
   b. `perPerson = gap / activeList.size`
   c. 找出 activeList 中 `remainingCap = personalCap - paid` 最小者
   d. 若 `minRemainingCap < perPerson`：
      - 所有 active 成員本輪各付 `minRemainingCap`
      - 移除已達上限者（remainingCap == 0）
      - 更新 `totalRaised` 和 `paid`
      - 回到步驟 c 繼續處理本層
   e. 若 `minRemainingCap >= perPerson`：
      - 所有 active 成員本輪各付 `perPerson`
      - 更新 `totalRaised` 和 `paid`
      - 進入下一層
4. 重複直到所有層處理完畢或 activeList 為空

### 範例

3 位支持者：
- 甲：budgetCap=30萬, personalCap=8萬
- 乙：budgetCap=60萬, personalCap=15萬
- 丙：budgetCap=90萬, personalCap=25萬

**第一層（30萬）**：gap=30萬, 3人, perPerson=10萬。甲的 remainingCap=8萬 < 10萬 → 全員付8萬。totalRaised=24萬。甲出局。

**第二層（60萬）**：gap=36萬, 2人, perPerson=18萬。乙的 remainingCap=7萬 < 18萬 → 全員付7萬。totalRaised=38萬。乙出局。

**第三層（90萬）**：gap=52萬, 1人, perPerson=52萬。丙的 remainingCap=10萬 < 52萬 → 丙付10萬。totalRaised=48萬。

**最終**：甲=8萬, 乙=15萬, 丙=25萬, 總募得=48萬。

### 成敗判定

計算所有 Pledge 的 budgetCap 的 IQR 平均值：
1. 將所有 budgetCap 排序
2. 計算 Q1（第25百分位）和 Q3（第75百分位）
3. 取 Q1 ≤ budgetCap ≤ Q3 的值求平均 → `threshold`
4. 若 `totalRaised >= threshold` → 成功（Proposal.status = SUCCESS）
5. 若 `totalRaised < threshold` → 失敗（Proposal.status = FAILED，所有 actualAmount 歸零）

---

## 5. 技術架構

### 技術棧
- **前端**：Compose Multiplatform (CMP) — Android / iOS / Desktop
- **後端**：Ktor (Kotlin) + Exposed ORM
- **資料庫**：PostgreSQL
- **認證**：OAuth 2.0（Google / LINE）→ JWT Token
- **共享模組**：Kotlin Multiplatform shared module（DTO 定義）

### 架構圖

```
CMP Client (Android/iOS/Desktop)
    ↓ HTTPS / REST
Ktor API Server
    ├── Auth Module (OAuth + JWT)
    ├── Issue Module (CRUD)
    ├── Proposal Module (CRUD + Settlement)
    ├── Pledge Module (CRUD)
    └── Scheduler (Coroutine-based, 每分鐘掃描到期方案)
    ↓ Exposed ORM
PostgreSQL
```

### 核心 API

| 方法 | 路徑 | 說明 |
|------|------|------|
| POST | /auth/login | 第三方 OAuth 登入 |
| GET | /issues | 議題列表（分頁、篩選） |
| POST | /issues | 建立議題 |
| GET | /issues/{id} | 議題詳情 |
| GET | /issues/{id}/proposals | 該議題下的方案列表 |
| POST | /issues/{id}/proposals | 建立方案 |
| GET | /proposals/{id} | 方案詳情（含統計） |
| POST | /proposals/{id}/pledges | 對方案出資 |
| PUT | /proposals/{id}/pledges/{pledgeId} | 修改出資設定 |
| GET | /proposals/{id}/status | 方案狀態與預估結算 |
| POST | /proposals/{id}/settle | 觸發結算（系統排程或手動） |
| GET | /users/me | 個人資訊 |
| GET | /users/me/issues | 我提的議題 |
| GET | /users/me/proposals | 我提的方案 |
| GET | /users/me/pledges | 我支持的方案 |

### 金流（預留介面）

MVP 階段不接實際金流，但定義 `PaymentService` 介面：
```kotlin
interface PaymentService {
    suspend fun charge(userId: UUID, amount: Long): PaymentResult
    suspend fun refund(userId: UUID, amount: Long): PaymentResult
}
```
MVP 實作 `MockPaymentService`，未來替換為實際金流（如綠界、藍新）。

---

## 6. 前端畫面

### 6.1 首頁 / 議題列表
- 議題卡片：標題、標籤、方案數、總支持人數
- 搜尋欄 + 分類篩選
- FAB 按鈕：建立新議題

### 6.2 議題詳情
- 議題描述
- 方案列表卡片：方案標題、提案人、期限倒數、支持人數、預估募資區間
- 按鈕：提出新方案

### 6.3 方案詳情
- 方案完整說明
- 統計面板：支持人數、budgetCap 分布直方圖、預估募資總額
- 「我要支持」按鈕

### 6.4 支持 / 出資頁
- budgetCap 輸入（我認為的合理總預算）
- personalCap 輸入（我個人最多出多少）
- 即時預估：「以目前 N 位支持者計算，你的預估實際支出約 $XXX」
- 確認按鈕

### 6.5 個人頁
- 我的議題、我的方案、我支持的方案
- 各方案狀態標籤（募資中 / 成功 / 失敗）

### 6.6 結算結果頁
- 成功 / 失敗狀態
- 募得總金額 vs. IQR 平均基準
- 每人實際支出明細（僅自己可見完整金額）

---

## 7. MVP 範圍

### 包含
- 第三方登入（Google）
- 議題 CRUD
- 方案 CRUD
- 出資承諾 CRUD
- 結算演算法
- 自動排程結算
- 基本前端 6 個畫面

### 不包含（未來迭代）
- LINE 登入
- 實際金流整合
- 通知系統（推播、Email）
- 評論 / 討論功能
- 方案進度追蹤（募資成功後）
- 管理後台
