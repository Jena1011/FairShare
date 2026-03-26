# proposal-lifecycle-ui Specification

## Purpose
Update ProposalDetailScreen to display appropriate UI for all proposal lifecycle states, enabling navigation to bidding and voting screens and providing status-dependent action buttons.

## ADDED Requirements

### Requirement: Execution type display
ProposalDetailScreen SHALL display the proposal's executionType label.

#### Scenario: OPEN_BID proposal
- **WHEN** user views a proposal with executionType OPEN_BID
- **THEN** system displays "公開招標" label

#### Scenario: PLATFORM_MANAGED proposal
- **WHEN** user views a proposal with executionType PLATFORM_MANAGED
- **THEN** system displays "自行執行" label

### Requirement: FUNDED status UI
ProposalDetailScreen SHALL display a transitional message when proposal is in FUNDED status.

#### Scenario: FUNDED status
- **WHEN** user views a FUNDED proposal
- **THEN** system displays "已達標，等待進入下一階段" message

### Requirement: FUNDING status UI
ProposalDetailScreen SHALL display pledge-related UI when proposal is in FUNDING status.

#### Scenario: FUNDING status with deadline
- **WHEN** user views a FUNDING proposal
- **THEN** system displays the fundingDeadline and "我要支持" button (existing behavior)

### Requirement: BIDDING status UI
ProposalDetailScreen SHALL display bidding-related UI when proposal is in BIDDING status.

#### Scenario: BIDDING status for any user
- **WHEN** user views a BIDDING proposal
- **THEN** system displays biddingDeadline, votingDeadline, and a "查看投標" button navigating to BidListScreen

#### Scenario: BIDDING status for user with contractor
- **WHEN** user views a BIDDING proposal and has at least one registered contractor
- **THEN** system also displays a "我要投標" button navigating to BidSubmissionScreen

### Requirement: EXECUTING status UI
ProposalDetailScreen SHALL display execution status when proposal is in EXECUTING status.

#### Scenario: EXECUTING status for non-proposer
- **WHEN** non-proposer views an EXECUTING proposal
- **THEN** system displays "執行中" status indicator

#### Scenario: EXECUTING status for proposer
- **WHEN** proposer views their own EXECUTING proposal
- **THEN** system displays "執行中" status and a "標記完成" button that calls completeProposal()

### Requirement: Terminal status UI
ProposalDetailScreen SHALL display appropriate messages for terminal statuses.

#### Scenario: COMPLETED status
- **WHEN** user views a COMPLETED proposal
- **THEN** system displays "已完成" completion banner

#### Scenario: FUNDING_FAILED status
- **WHEN** user views a FUNDING_FAILED proposal
- **THEN** system displays "募資未達標" message

#### Scenario: CANCELLED status
- **WHEN** user views a CANCELLED proposal
- **THEN** system displays "已取消" message

### Requirement: Deadline display by status
ProposalDetailScreen SHALL show relevant deadlines based on the proposal's current status.

#### Scenario: FUNDING shows funding deadline
- **WHEN** proposal is in FUNDING status
- **THEN** system displays fundingDeadline

#### Scenario: BIDDING shows bidding and voting deadlines
- **WHEN** proposal is in BIDDING status
- **THEN** system displays biddingDeadline and votingDeadline

#### Scenario: Post-bidding shows deadlines as reference
- **WHEN** proposal is in EXECUTING, COMPLETED, or CANCELLED status
- **THEN** system displays original deadlines as read-only reference information
