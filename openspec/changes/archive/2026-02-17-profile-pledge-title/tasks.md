## 1. Shared Model

- [x] 1.1 PledgeDto 新增 `proposalTitle: String? = null` 欄位

## 2. Server

- [x] 2.1 PledgeRepository.findByUser() 改為 join Proposals 取得 title，回傳含 proposalTitle 的 PledgeDto

## 3. Frontend

- [x] 3.1 ProfileScreen pledge 方塊以 proposalTitle 取代截斷的 proposalId 顯示
