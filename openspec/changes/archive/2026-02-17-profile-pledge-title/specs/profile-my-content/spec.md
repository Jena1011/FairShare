## ADDED Requirements

### Requirement: Display proposal title in pledge cards
ProfileScreen 的「我支持的方案」區塊中，每個 pledge 方塊 SHALL 顯示該方案的標題（proposal title）。

#### Scenario: Pledge card displays proposal title
- **WHEN** user opens ProfileScreen and has pledged proposals
- **THEN** each pledge card displays the proposal title as the primary identifier, along with budget cap, personal cap, and actual amount (if settled)

#### Scenario: Proposal title replaces raw ID
- **WHEN** pledge card is rendered
- **THEN** the proposal title is shown instead of the truncated proposalId
