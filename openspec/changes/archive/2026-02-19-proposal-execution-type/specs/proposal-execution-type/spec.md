## ADDED Requirements

### Requirement: Proposal has an execution type
Each Proposal SHALL have an `executionType` field set at creation time, determining how the proposal will be executed after funding succeeds.

#### Scenario: Default execution type
- **WHEN** a proposal is created without specifying executionType
- **THEN** the executionType SHALL default to `PLATFORM_MANAGED`

#### Scenario: Explicit OPEN_BID selection
- **WHEN** a proposal is created with executionType `OPEN_BID`
- **THEN** the proposal SHALL require `biddingDeadline` and `votingDeadline` fields, and `fundingDeadline` (renamed from `deadline`)

### Requirement: OPEN_BID deadline validation
For OPEN_BID proposals, the system SHALL enforce chronological ordering of deadlines.

#### Scenario: Valid deadline ordering
- **WHEN** a proposal is created with executionType `OPEN_BID` and `fundingDeadline < biddingDeadline < votingDeadline`
- **THEN** the proposal SHALL be created successfully

#### Scenario: biddingDeadline not after deadline
- **WHEN** a proposal is created with executionType `OPEN_BID` and `biddingDeadline <= fundingDeadline`
- **THEN** the system SHALL reject the request with an error

#### Scenario: votingDeadline not after biddingDeadline
- **WHEN** a proposal is created with executionType `OPEN_BID` and `votingDeadline <= biddingDeadline`
- **THEN** the system SHALL reject the request with an error

#### Scenario: Missing deadlines for OPEN_BID
- **WHEN** a proposal is created with executionType `OPEN_BID` without biddingDeadline or votingDeadline
- **THEN** the system SHALL reject the request with an error

### Requirement: Extended proposal status lifecycle
ProposalStatus SHALL include the following values: `FUNDING`, `FUNDED`, `FUNDING_FAILED`, `BIDDING`, `EXECUTING`, `COMPLETED`, `CANCELLED`.

#### Scenario: PLATFORM_MANAGED funding succeeds
- **WHEN** a PLATFORM_MANAGED proposal's funding settlement succeeds
- **THEN** the proposal status SHALL transition directly to `EXECUTING`

#### Scenario: OPEN_BID funding succeeds
- **WHEN** an OPEN_BID proposal's funding settlement succeeds
- **THEN** the proposal status SHALL transition directly to `BIDDING`

#### Scenario: Funding fails
- **WHEN** a proposal's funding settlement fails (totalRaised below threshold)
- **THEN** the proposal status SHALL transition to `FUNDING_FAILED`

### Requirement: Proposal card displays execution type
Proposal cards SHALL display the execution type as a visible label.

#### Scenario: PLATFORM_MANAGED proposal card
- **WHEN** a proposal card is rendered for a PLATFORM_MANAGED proposal
- **THEN** the card SHALL display a "平台執行" label

#### Scenario: OPEN_BID proposal card
- **WHEN** a proposal card is rendered for an OPEN_BID proposal
- **THEN** the card SHALL display a "公開招標" label

### Requirement: Database schema supports bidding system
The database SHALL include tables for Contractors, Bids, and BidVotes in addition to the extended Proposals table.

#### Scenario: Server starts with new schema
- **WHEN** the server starts
- **THEN** the Proposals table SHALL have `funding_deadline` (renamed from `deadline`), `execution_type`, `bidding_deadline`, and `voting_deadline` columns
- **AND** the Contractors, Bids, and BidVotes tables SHALL be created

### Requirement: Shared DTOs for bidding system
The shared module SHALL provide DTOs for Contractor, Bid, BidVote, and related request/response types.

#### Scenario: ProposalDto includes new fields
- **WHEN** a ProposalDto is serialized
- **THEN** it SHALL include `executionType`, `biddingDeadline`, and `votingDeadline` fields
- **AND** `executionType` SHALL default to `PLATFORM_MANAGED` for backward compatibility
