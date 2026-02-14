# FairShare — 公共專案提案與募資平台

![Build Status](https://img.shields.io/badge/status-MVP-brightgreen)
![Kotlin](https://img.shields.io/badge/Kotlin-2.0%2B-7F52FF)
![License](https://img.shields.io/badge/license-MIT-blue)

## 專案簡介

**FairShare** 是一個結合群眾募資與賽局理論的公共專案提案與募資平台。任何市民都可以在平台上提出公共議題、為議題提出解決方案，並透過一套創新的「逐層分攤演算法」進行公平的成本分擔。

### 核心理念

傳統募資平台通常要求每位支持者設定固定金額，這可能導致：
- 有人願意多出，卻受限於自己的預期上限
- 有人因預期不符而退出

FairShare 改變了這一點。每位支持者只需要設定兩個約束：
1. **預算上限 (budgetCap)**：「我認為這個方案的合理總預算」
2. **個人上限 (personalCap)**：「我個人最多願意出多少」

平台會在募資期限到期後，透過逐層分攤演算法計算每人的實際支出，**確保不違反任何人的兩個約束**。

### 成敗標準

方案的募資成敗由 **IQR 平均值** 決定：
- 計算所有支持者預算上限的四分位間距 (Interquartile Range)
- 以 Q1 ≤ budgetCap ≤ Q3 範圍內的平均值作為「合理預算基準」
- 若最終募得金額 ≥ 基準值 → 成功 ✓
- 若最終募得金額 < 基準值 → 失敗 ✗（所有出資歸零）

## 技術棧

| 層次 | 技術 | 說明 |
|------|------|------|
| **共享模組** | Kotlin Multiplatform (KMP) | DTO 定義 + 結算演算法（JVM） |
| **後端** | Ktor 3.x | REST API 伺服器 |
| **ORM** | Exposed | PostgreSQL 資料庫存取 |
| **資料庫** | PostgreSQL 12+ | 主要資料存儲 |
| **前端** | Compose Multiplatform | Desktop、Android、iOS UI（現階段支援 Desktop） |
| **認證** | JWT + OAuth 2.0 | Google 登入 |
| **構建工具** | Gradle 8.6 + 版本目錄 | 依賴管理和版本控制 |

## 專案結構

```
FairShare/
├── shared/                          # KMP 共享模組
│   ├── src/commonMain/kotlin/
│   │   ├── com/fairshare/shared/model/     # DTO 定義
│   │   │   ├── User.kt
│   │   │   ├── Issue.kt
│   │   │   ├── Proposal.kt
│   │   │   └── Pledge.kt
│   │   └── com/fairshare/shared/settlement/
│   │       └── SettlementEngine.kt         # 核心演算法
│   └── src/commonTest/kotlin/
│       └── ...                             # 演算法單元測試
│
├── server/                          # Ktor 後端
│   ├── src/main/kotlin/
│   │   ├── com/fairshare/db/        # 資料庫層
│   │   │   ├── Tables.kt
│   │   │   └── DatabaseFactory.kt
│   │   ├── com/fairshare/repository/# 資料存取層
│   │   ├── com/fairshare/service/   # 業務邏輯層
│   │   │   ├── SettlementService.kt
│   │   │   └── PaymentService.kt
│   │   ├── com/fairshare/routes/    # API 路由
│   │   ├── com/fairshare/plugins/   # Ktor 套件
│   │   ├── com/fairshare/scheduler/ # 背景排程
│   │   └── Application.kt           # 主程式
│   ├── src/main/resources/
│   │   ├── application.conf         # Ktor 設定
│   │   └── logback.xml              # 日誌設定
│   └── src/test/kotlin/
│       └── IntegrationTest.kt       # 整合測試
│
├── composeApp/                      # Compose Multiplatform 前端
│   ├── src/commonMain/kotlin/
│   │   ├── com/fairshare/ui/screens/       # 6 大畫面
│   │   ├── com/fairshare/ui/navigation/    # 導航
│   │   ├── com/fairshare/ui/theme/         # Material 3 主題
│   │   ├── com/fairshare/data/ApiClient.kt # API 客戶端
│   │   └── com/fairshare/data/AuthManager.kt
│   └── src/desktopMain/kotlin/
│       └── com/fairshare/Main.kt           # Desktop 入口
│
├── docs/
│   └── plans/                       # 設計文件和實現計畫
│       ├── 2026-02-15-fairshare-design.md
│       └── 2026-02-15-fairshare-implementation.md
│
├── gradle/
│   └── libs.versions.toml           # Gradle 版本目錄（依賴管理）
│
├── build.gradle.kts                 # Root 構建指令碼
├── settings.gradle.kts              # Gradle 設定
└── README.md                        # 本文件
```

## 快速開始

### 前置需求

- **JDK 17+** (建議 JDK 21)
- **PostgreSQL 12+**（本機或 Docker）
- **Gradle 8.6**（已包含 gradle wrapper）

> **注意**：由於沙箱環境限制，`gradle-wrapper.jar` 已遺失。
> 首次執行前，請執行：
> ```bash
> gradle wrapper --gradle-version=8.6
> ```

### 環境變數設定

在執行伺服器前，設定以下環境變數：

```bash
# PostgreSQL 連線
export DATABASE_URL="jdbc:postgresql://localhost:5432/fairshare"
export DATABASE_USER="postgres"
export DATABASE_PASSWORD="yourpassword"

# JWT 簽密鑰（生產環境請使用強密碼）
export JWT_SECRET="your-secret-key-min-32-chars-long"
```

#### 快速啟動 PostgreSQL（使用 Docker）

```bash
docker run --name fairshare-db \
  -e POSTGRES_DB=fairshare \
  -e POSTGRES_USER=postgres \
  -e POSTGRES_PASSWORD=postgres \
  -p 5432:5432 \
  -d postgres:15-alpine
```

### 執行後端伺服器

```bash
./gradlew :server:run
```

伺服器將在 `http://localhost:8080` 啟動。

預期輸出：
```
[INFO] Ktor Application running on 0.0.0.0:8080
[INFO] Settlement scheduler started
```

### 執行 Desktop 前端

在另一個終端機：

```bash
./gradlew :composeApp:run
```

Desktop 應用程式窗口將彈出。

### 執行測試

```bash
# 執行所有測試
./gradlew test

# 只執行共享模組的演算法測試
./gradlew :shared:test

# 只執行後端整合測試
./gradlew :server:test
```

### 構建完整專案

```bash
./gradlew build
```

## API 概覽

### 認證

#### POST `/auth/login`
使用 OAuth 登入或註冊。

**請求體**：
```json
{
  "provider": "google",
  "providerId": "google-user-id",
  "name": "Alice",
  "email": "alice@example.com",
  "avatarUrl": "https://example.com/avatar.jpg"
}
```

**回應**：
```json
{
  "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "userId": "550e8400-e29b-41d4-a716-446655440000"
}
```

後續所有需要認證的請求，在 `Authorization` header 中帶入 JWT token：
```
Authorization: Bearer <token>
```

### 議題 (Issues)

#### GET `/issues`
取得所有議題列表（分頁）。

查詢參數：
- `offset` (預設: 0)
- `limit` (預設: 20)

#### GET `/issues/{id}`
取得單一議題詳情。

#### POST `/issues` ⚠️ 需認證
建立新議題。

**請求體**：
```json
{
  "title": "改善公園綠化",
  "description": "在社區內種植 100 棵樹木...",
  "tags": ["環境", "綠化", "社區"]
}
```

### 方案 (Proposals)

#### GET `/issues/{issueId}/proposals`
取得某議題下的所有方案。

#### POST `/issues/{issueId}/proposals` ⚠️ 需認證
為議題建立新方案。

**請求體**：
```json
{
  "title": "專業綠化公司施工方案",
  "description": "由綠化專家團隊完成...",
  "deadline": "2026-03-15T23:59:59Z"
}
```

#### GET `/proposals/{id}`
取得方案詳情。

#### POST `/proposals/{id}/settle` ⚠️ 需認證
手動觸發結算（通常由排程自動執行）。

#### GET `/proposals/{proposalId}/status`
取得方案的即時狀態與預估結算資訊。

**回應**：
```json
{
  "proposalId": "550e8400-e29b-41d4-a716-446655440001",
  "status": "FUNDING",
  "supporterCount": 15,
  "estimatedTotal": 480000000,
  "iqrThreshold": 600000000
}
```

### 出資承諾 (Pledges)

#### POST `/proposals/{proposalId}/pledges` ⚠️ 需認證
為方案建立出資承諾。

**請求體**：
```json
{
  "budgetCap": 600000000,
  "personalCap": 150000000
}
```

(金額單位為「分」，例如 600000000 = 600 萬)

#### PUT `/proposals/{proposalId}/pledges/{pledgeId}` ⚠️ 需認證
修改已有的出資承諾。

**請求體**：
```json
{
  "budgetCap": 700000000,
  "personalCap": 180000000
}
```

### 個人資訊

#### GET `/users/me` ⚠️ 需認證
取得個人資料。

#### GET `/users/me/issues` ⚠️ 需認證
取得自己提出的所有議題。

#### GET `/users/me/proposals` ⚠️ 需認證
取得自己提出的所有方案。

#### GET `/users/me/pledges` ⚠️ 需認證
取得自己支持的所有方案。

## 結算演算法詳解

### 演算法流程

FairShare 採用「逐層分攤」機制，核心思想是尊重每個人的兩個約束條件。

#### 輸入
某方案到期時的所有出資承諾 (Pledge) 列表。

#### 步驟

1. **排序**：將所有承諾按 `budgetCap` 從小到大排序

2. **初始化**：
   - `totalRaised = 0`（已募集總額）
   - 所有人 `paid = 0`（已支出額）
   - `activeList = 全部 Pledge`（未達 personalCap 上限的人）

3. **逐層處理**（每層以下一個不同的 budgetCap 為目標）：
   - 計算本層目標：`gap = 當前層 budgetCap - totalRaised`
   - 平均分配：`perPerson = gap / activeList.size`
   - 尋找約束：找出 `activeList` 中 `remainingCap = personalCap - paid` 最小者

   - **若 `minRemainingCap < perPerson`**：
     - 所有 active 成員本輪各付 `minRemainingCap`
     - 移除已達上限者
     - 更新 `totalRaised` 和 `paid`
     - 回到步驟開頭，處理本層剩餘 gap

   - **若 `minRemainingCap >= perPerson`**：
     - 所有 active 成員本輪各付 `perPerson`
     - 更新 `totalRaised` 和 `paid`
     - 進入下一層

4. **重複**直到所有層處理完畢或無人可付

### 演算法範例

#### 場景：3 位支持者，提案需費用

| 支持者 | budgetCap | personalCap |
|--------|-----------|-------------|
| 甲     | 30 萬     | 8 萬        |
| 乙     | 60 萬     | 15 萬       |
| 丙     | 90 萬     | 25 萬       |

#### 執行過程

**第一層（目標 30 萬）**
- `gap = 30 - 0 = 30` 萬
- `perPerson = 30 / 3 = 10` 萬
- 甲的 `remainingCap = 8 - 0 = 8` 萬 < 10 萬 ✓ 受限
- 全員付 8 萬 → `totalRaised = 24` 萬，甲出局

**第二層（目標 60 萬）**
- 剩餘成員：乙、丙
- `gap = 60 - 24 = 36` 萬
- `perPerson = 36 / 2 = 18` 萬
- 乙的 `remainingCap = 15 - 8 = 7` 萬 < 18 萬 ✓ 受限
- 全員付 7 萬 → `totalRaised = 38` 萬，乙出局

**第三層（目標 90 萬）**
- 剩餘成員：丙
- `gap = 90 - 38 = 52` 萬
- `perPerson = 52 / 1 = 52` 萬
- 丙的 `remainingCap = 25 - 15 = 10` 萬 < 52 萬 ✓ 受限
- 丙付 10 萬 → `totalRaised = 48` 萬，丙出局

**最終結果**
- 甲支出：8 萬 ✓
- 乙支出：15 萬 ✓
- 丙支出：25 萬 ✓
- 總募集：48 萬

#### 成敗判定

IQR 平均值計算：
1. budgetCap 排序：[30, 60, 90] 萬
2. Q1 (25 百分位) = 30 萬，Q3 (75 百分位) = 90 萬
3. IQR 內的值：[30, 60, 90] 萬，平均 = **60 萬**
4. 結果：48 萬 < 60 萬 → **失敗** ✗（所有出資歸零）

如果最終募集達到 60 萬以上，則判定為 **成功** ✓

## 資料模型

### User（用戶）

| 欄位 | 類型 | 說明 |
|------|------|------|
| `id` | UUID | 主鍵 |
| `name` | String | 用戶暱稱 |
| `email` | String | Email 地址 |
| `avatarUrl` | String? | 頭像 URL |
| `provider` | String | OAuth 提供者（google、line 等） |
| `providerId` | String | 第三方平台的用戶 ID |
| `createdAt` | Timestamp | 帳號建立時間 |

### Issue（公共議題）

| 欄位 | 類型 | 說明 |
|------|------|------|
| `id` | UUID | 主鍵 |
| `title` | String | 議題標題 |
| `description` | String | 詳細描述 |
| `tags` | List<String> | 分類標籤（JSON 格式存儲） |
| `creatorId` | UUID | 提案人（FK → User） |
| `createdAt` | Timestamp | 建立時間 |

### Proposal（解決方案）

| 欄位 | 類型 | 說明 |
|------|------|------|
| `id` | UUID | 主鍵 |
| `issueId` | UUID | 所屬議題（FK → Issue） |
| `title` | String | 方案標題 |
| `description` | String | 方案說明 |
| `deadline` | Timestamp | 募資期限 |
| `creatorId` | UUID | 提案人（FK → User） |
| `status` | Enum | FUNDING / SUCCESS / FAILED |
| `totalRaised` | Long? | 結算後的募得金額（分為單位） |
| `createdAt` | Timestamp | 建立時間 |

### Pledge（出資承諾）

| 欄位 | 類型 | 說明 |
|------|------|------|
| `id` | UUID | 主鍵 |
| `proposalId` | UUID | 所屬方案（FK → Proposal） |
| `userId` | UUID | 支持者（FK → User） |
| `budgetCap` | Long | 用戶認為的合理總預算（分為單位） |
| `personalCap` | Long | 用戶個人負擔上限（分為單位） |
| `actualAmount` | Long? | 結算後的實際支出（分為單位） |
| `createdAt` | Timestamp | 建立時間 |

### 關係

- User 1:N Issue（一個用戶可建立多個議題）
- User 1:N Proposal（一個用戶可提出多個方案）
- Issue 1:N Proposal（一個議題可有多個方案）
- User 1:N Pledge（一個用戶可支持多個方案）
- Proposal 1:N Pledge（一個方案可有多位支持者）
- **唯一性約束**：同一用戶對同一方案只能有一筆 Pledge

## 前端畫面

### 1. 首頁 / 議題列表 (IssueListScreen)
- 議題卡片：標題、標籤、方案數、總支持人數
- 搜尋欄 + 分類篩選
- FAB 按鈕：建立新議題（需認證）
- 分頁載入

### 2. 議題詳情 (IssueDetailScreen)
- 完整議題描述
- 該議題下的所有方案卡片
  - 方案標題、提案人、期限倒數
  - 支持人數、預估募資區間
- 「提出新方案」按鈕（需認證）

### 3. 方案詳情 (ProposalDetailScreen)
- 方案完整說明
- 統計面板
  - 支持人數
  - budgetCap 分布直方圖（視覺化）
  - 預估募資總額 vs IQR 基準
- 成功 / 失敗機率指示
- 「我要支持」按鈕

### 4. 支持 / 出資 (PledgeScreen)
- budgetCap 輸入：「我認為這個方案合理的總預算」
- personalCap 輸入：「我個人最多願意出多少」
- 即時預估：「以目前 N 位支持者計算，你的預估實際支出約 $XXX」
- 確認/修改按鈕

### 5. 個人資料頁 (ProfileScreen)
- 用戶基本資訊（頭像、名稱、Email）
- 我的議題列表
- 我的方案列表
- 我支持的方案列表
  - 各方案狀態標籤：募資中 / 成功 / 失敗

### 6. 結算結果 (SettlementResultScreen)
- 成功 / 失敗大標題
- 募得總金額 vs IQR 平均基準（視覺化對比）
- 支持者名單與實際支出
- 返回或分享結果

## 背景排程

### SettlementScheduler

伺服器啟動後，會自動開啟一個背景排程執行緒，每分鐘掃描一次：

1. 查找所有已到期但未結算的方案
2. 對每個到期方案執行結算
3. 記錄結算結果和異常

結算將自動於以下時機執行：
- 方案 deadline 時間到達
- 使用者手動觸發 `POST /proposals/{id}/settle`

## 金流與支付（MVP 預留介面）

### MockPaymentService

當前 MVP 階段不接實際金流，但定義了 `PaymentService` 介面供未來擴展：

```kotlin
interface PaymentService {
    suspend fun charge(userId: UUID, amount: Long): PaymentResult
    suspend fun refund(userId: UUID, amount: Long): PaymentResult
}
```

目前使用 `MockPaymentService` 實現，所有支付操作會直接返回成功。

未來可替換為實際金流服務（如綠界、藍新等）。

## MVP 範圍

### 包含的功能 ✓
- Google OAuth 認證（JWT 簽證）
- 議題 CRUD
- 方案 CRUD
- 出資承諾 CRUD（同一用戶對同一方案只能有一筆）
- 逐層分攤結算演算法
- IQR 平均值成敗判定
- 自動排程結算
- 6 大 UI 畫面（Desktop）
- 完整 API 測試

### 未來迭代 🔮
- LINE OAuth 認證
- 實際金流整合（綠界、藍新）
- 推播 / Email 通知系統
- 方案評論與討論功能
- 方案進度追蹤（募資成功後）
- 管理後台與報表
- 行動應用（Android / iOS）
- 多語言支持

## 開發工作流

### 建議的本機開發環境設定

1. **克隆倉庫**
   ```bash
   git clone <repo-url>
   cd FairShare
   ```

2. **恢復 Gradle Wrapper**
   ```bash
   gradle wrapper --gradle-version=8.6
   ```

3. **啟動 PostgreSQL**
   ```bash
   docker run --name fairshare-db \
     -e POSTGRES_DB=fairshare \
     -e POSTGRES_USER=postgres \
     -e POSTGRES_PASSWORD=postgres \
     -p 5432:5432 \
     -d postgres:15-alpine
   ```

4. **設定環境變數**
   ```bash
   export DATABASE_URL="jdbc:postgresql://localhost:5432/fairshare"
   export DATABASE_USER="postgres"
   export DATABASE_PASSWORD="postgres"
   export JWT_SECRET="dev-secret-key-for-testing"
   ```

5. **執行測試驗證**
   ```bash
   ./gradlew test
   ```

6. **啟動後端伺服器**
   ```bash
   ./gradlew :server:run
   ```

7. **啟動前端（另一個終端）**
   ```bash
   ./gradlew :composeApp:run
   ```

### IDE 推薦

- **IntelliJ IDEA Ultimate** 或 **Community Edition**
  - 內建完整 Kotlin Multiplatform 支持
  - Gradle 整合
  - 內建 Compose 預覽

或

- **VS Code** + Kotlin 語言伺服器擴展

## 故障排除

### 1. `gradle-wrapper.jar` 遺失

**症狀**：`./gradlew` 命令失敗，提示找不到 JAR

**解決**：
```bash
gradle wrapper --gradle-version=8.6
```

### 2. PostgreSQL 連線失敗

**症狀**：`org.postgresql.util.PSQLException: Connection refused`

**檢查清單**：
- PostgreSQL 伺服器是否執行中？`psql -U postgres`
- 環境變數是否正確設定？`echo $DATABASE_URL`
- 防火牆是否允許 5432 埠？

### 3. JWT Token 驗證失敗

**症狀**：API 請求返回 401 Unauthorized

**檢查**：
- 是否在請求 header 中加入 token？
  ```
  Authorization: Bearer <token>
  ```
- token 是否過期？（有效期 24 小時）
- JWT_SECRET 環境變數是否一致？

### 4. 前端無法連接後端

**症狀**：Desktop 應用顯示連線失敗

**檢查**：
- 後端伺服器是否在 `http://localhost:8080` 執行？
- 防火牆是否允許 8080 埠？
- 瀏覽器開發者工具 (Network tab) 看是否有跨域問題？

## 貢獻指南

### 提交 Pull Request

1. 建立特性分支
   ```bash
   git checkout -b feature/your-feature-name
   ```

2. 實現功能並編寫測試
   ```bash
   ./gradlew test
   ```

3. 提交並推送
   ```bash
   git commit -m "feat: add your feature description"
   git push origin feature/your-feature-name
   ```

4. 在 GitHub 上開啟 Pull Request

### 程式碼風格

- 遵循 [Kotlin 官方風格指南](https://kotlinlang.org/docs/coding-conventions.html)
- 使用 IDE 的格式化功能（IntelliJ: Ctrl+Alt+L / Cmd+Alt+L）
- 提交前執行 `./gradlew build` 確保無誤

## 許可證

MIT License — 詳見 [LICENSE](LICENSE) 檔案。

## 聯絡與支持

- **問題回報**：請在 GitHub Issues 中提出
- **功能建議**：歡迎在 Discussions 或 Issues 中討論
- **郵件**：fairshare@example.com

---

**最後更新**：2026 年 2 月 15 日

**版本**：0.1.0 (MVP)

祝你使用愉快！🚀
