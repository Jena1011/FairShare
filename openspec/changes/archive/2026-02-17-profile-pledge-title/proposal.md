## Why

「我支持的方案」區塊中，每個方案方塊目前只顯示截斷的 proposalId、預算上限、個人上限。使用者無法從 ID 辨識這是哪個方案，需要顯示方案標題才有意義。

## What Changes

- PledgeDto 新增 `proposalTitle` 欄位
- Server 回傳 pledge 資料時一併查詢並附上方案標題
- ProfileScreen 的方案方塊以標題取代 ID 顯示

## Capabilities

### New Capabilities

（無）

### Modified Capabilities

- `profile-my-content`: 我支持的方案區塊新增顯示方案標題

## Impact

- `shared/model/Pledge.kt` — PledgeDto 新增欄位
- `server/` — pledge 查詢或序列化邏輯需 join proposal 取得 title
- `composeApp/ProfileScreen.kt` — 顯示標題取代 ID
