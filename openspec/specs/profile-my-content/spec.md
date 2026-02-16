# profile-my-content Specification

## Purpose
Display user's own created content (issues, proposals) alongside supported pledges on the ProfileScreen.

## Requirements

### Requirement: Display user's created issues
ProfileScreen SHALL display a "我提的議題" section listing all issues created by the current user.

#### Scenario: User has created issues
- **WHEN** user opens ProfileScreen and has created issues
- **THEN** system displays each issue with its title, tags, proposal count, and creation date

#### Scenario: User has no created issues
- **WHEN** user opens ProfileScreen and has not created any issues
- **THEN** system displays "尚未建立任何議題"

### Requirement: Display user's created proposals
ProfileScreen SHALL display a "我提的解決方案" section listing all proposals created by the current user.

#### Scenario: User has created proposals
- **WHEN** user opens ProfileScreen and has created proposals
- **THEN** system displays each proposal with its title, status, supporter count, and creation date

#### Scenario: User has no created proposals
- **WHEN** user opens ProfileScreen and has not created any proposals
- **THEN** system displays "尚未建立任何解決方案"

### Requirement: Parallel data loading
ProfileScreen SHALL fetch issues, proposals, and pledges concurrently on screen load.

#### Scenario: Data loading in progress
- **WHEN** ProfileScreen is loading data
- **THEN** system displays a loading indicator until all three datasets are ready

#### Scenario: Partial API failure
- **WHEN** one of the API calls fails
- **THEN** the failed section displays an empty list and the other sections display normally

### Requirement: Section ordering
ProfileScreen SHALL display sections in the order: user info → 我提的議題 → 我提的解決方案 → 我支持的方案.

#### Scenario: All sections populated
- **WHEN** user has issues, proposals, and pledges
- **THEN** sections appear in order: issues first, proposals second, pledges third

### Requirement: Display proposal title in pledge cards
ProfileScreen 的「我支持的方案」區塊中，每個 pledge 方塊 SHALL 顯示該方案的標題（proposal title）。

#### Scenario: Pledge card displays proposal title
- **WHEN** user opens ProfileScreen and has pledged proposals
- **THEN** each pledge card displays the proposal title as the primary identifier, along with budget cap, personal cap, and actual amount (if settled)

#### Scenario: Proposal title replaces raw ID
- **WHEN** pledge card is rendered
- **THEN** the proposal title is shown instead of the truncated proposalId
