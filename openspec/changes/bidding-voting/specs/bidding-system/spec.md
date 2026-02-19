# bidding-system Specification

## Purpose
Enable contractors to submit bids on BIDDING proposals, pledgers to vote on bids, and the system to automatically tally votes and select winners when the voting deadline expires.

## Requirements

### Requirement: Submit bid
The server SHALL provide a `POST /proposals/{id}/bids` endpoint for contractors to submit bids.

#### Scenario: Successful bid submission
- **WHEN** authenticated user sends POST /proposals/{id}/bids with a valid contractorId, description, and amount
- **THEN** system creates a new bid with status PENDING linked to the proposal and contractor
- **AND** returns a BidDto with generated id, contractorId, proposalId, description, amount, status, voteCount, and createdAt

#### Scenario: Proposal not in BIDDING status
- **WHEN** user submits a bid for a proposal not in BIDDING status
- **THEN** system responds with 400 Bad Request

#### Scenario: Amount exceeds totalRaised
- **WHEN** user submits a bid with amount greater than the proposal's totalRaised
- **THEN** system responds with 400 Bad Request

#### Scenario: Contractor does not belong to user
- **WHEN** user submits a bid using a contractorId they do not own
- **THEN** system responds with 403 Forbidden

#### Scenario: Duplicate bid per contractor per proposal
- **WHEN** a contractor already has a bid on the proposal
- **THEN** system responds with 409 Conflict

### Requirement: Update bid
The server SHALL provide a `PUT /bids/{id}` endpoint for bid owners to update their bid.

#### Scenario: Owner updates bid
- **WHEN** authenticated user sends PUT /bids/{id} for a bid they own
- **THEN** system updates description and/or amount and returns the updated BidDto

#### Scenario: Bid not in PENDING status
- **WHEN** user attempts to update a bid that is not PENDING
- **THEN** system responds with 400 Bad Request

### Requirement: List bids for proposal
The server SHALL provide a `GET /proposals/{id}/bids` endpoint to list all bids for a proposal.

#### Scenario: Proposal has bids
- **WHEN** user sends GET /proposals/{id}/bids
- **THEN** system returns a list of BidDto including contractor displayName and type for each bid

#### Scenario: Proposal has no bids
- **WHEN** user sends GET /proposals/{id}/bids and no bids exist
- **THEN** system returns an empty list

### Requirement: Vote on bid
The server SHALL provide a `POST /proposals/{id}/vote` endpoint for pledgers to vote on a bid.

#### Scenario: Pledger casts vote
- **WHEN** authenticated user who has pledged on this proposal sends POST /proposals/{id}/vote with a bidId
- **THEN** system records the vote and increments the bid's voteCount

#### Scenario: Non-pledger attempts to vote
- **WHEN** user who has NOT pledged on this proposal attempts to vote
- **THEN** system responds with 403 Forbidden

#### Scenario: Change vote
- **WHEN** user who already voted sends a new vote with a different bidId
- **THEN** system removes the old vote (decrementing old bid's voteCount) and records the new vote

#### Scenario: Proposal not in BIDDING status
- **WHEN** user attempts to vote on a proposal not in BIDDING status
- **THEN** system responds with 400 Bad Request

### Requirement: Automatic vote tallying
The system SHALL automatically tally votes when a proposal's votingDeadline expires.

#### Scenario: Clear winner
- **WHEN** votingDeadline expires and one bid has the most votes
- **THEN** system sets the winning bid to SELECTED, all other bids to REJECTED, and proposal status to EXECUTING

#### Scenario: Tie or zero votes
- **WHEN** votingDeadline expires and there is a tie or no votes
- **THEN** system leaves the proposal in BIDDING status for the proposer to manually select

### Requirement: Manual bid selection
The server SHALL provide a `POST /proposals/{id}/select-bid` endpoint for proposers to manually select a bid (tie-breaking).

#### Scenario: Proposer selects bid
- **WHEN** proposal owner sends POST /proposals/{id}/select-bid with a bidId
- **THEN** system sets the selected bid to SELECTED, others to REJECTED, and proposal to EXECUTING

#### Scenario: Non-proposer attempts selection
- **WHEN** non-owner attempts to select a bid
- **THEN** system responds with 403 Forbidden

### Requirement: Complete proposal
The server SHALL provide a `POST /proposals/{id}/complete` endpoint for proposers to mark execution as complete.

#### Scenario: Proposer completes proposal
- **WHEN** proposal owner sends POST /proposals/{id}/complete for an EXECUTING proposal
- **THEN** system sets proposal status to COMPLETED

### Requirement: Cancel proposal
The server SHALL provide a `POST /proposals/{id}/cancel` endpoint for proposers to cancel a proposal.

#### Scenario: Proposer cancels proposal
- **WHEN** proposal owner sends POST /proposals/{id}/cancel for a BIDDING or EXECUTING proposal
- **THEN** system sets proposal status to CANCELLED and all PENDING/SELECTED bids to REJECTED

### Requirement: Bid submission screen
The client SHALL provide a BidSubmissionScreen for contractors to submit bids.

#### Scenario: User has contractors
- **WHEN** user opens BidSubmissionScreen and has registered contractors
- **THEN** system displays a dropdown to select contractor identity, description text area, amount input (with totalRaised shown as reference), and submit button

#### Scenario: User has no contractors
- **WHEN** user opens BidSubmissionScreen and has no registered contractors
- **THEN** system displays a message and button to navigate to ContractorRegistrationScreen

### Requirement: Bid list screen with voting
The client SHALL provide a BidListScreen displaying all bids for a proposal with voting capabilities.

#### Scenario: Bids displayed
- **WHEN** user opens BidListScreen
- **THEN** system displays bid cards sorted by voteCount descending, each showing contractor displayName, type chip, description, amount, and vote count

#### Scenario: Pledger votes
- **WHEN** a pledger clicks "投票" on a bid card
- **THEN** system calls the vote API and refreshes the bid list with updated vote counts

#### Scenario: Current vote highlighted
- **WHEN** user has already voted on a bid
- **THEN** that bid card is visually highlighted

#### Scenario: Tie-breaking for proposer
- **WHEN** voting ended with a tie and user is the proposer
- **THEN** system shows a "選擇此投標" button on each bid card for manual selection
