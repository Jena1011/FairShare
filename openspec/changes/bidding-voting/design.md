# Bidding & Voting — Design

## Architecture Decisions

### Decision 1: BidRepository with JOIN
`findByProposal()` should JOIN with Contractors table to include contractor displayName/type in the response. Use a separate DTO or enrich BidDto with optional contractor fields.

### Decision 2: BiddingService Validation
All business rules enforced in BiddingService, not in routes:
- Only BIDDING proposals accept bids
- price/amount must be ≤ totalRaised
- Proposer cannot bid on own proposal
- Contractor must belong to the user
- One bid per contractor per proposal
- Only pledgers can vote
- One vote per user per proposal (can change vote)

### Decision 3: Vote Change Mechanism
When a user votes again, delete existing vote first, then create new one. This allows vote changing before voting deadline.

### Decision 4: Tally Logic
- Count votes per bid
- If clear winner (single highest): auto-select → SELECTED, others REJECTED, proposal → EXECUTING
- If tie or zero votes: leave in BIDDING, wait for proposer to manually select (select-bid endpoint)

### Decision 5: Scheduler Extension
Add to SettlementScheduler's polling loop:
1. After processing expired FUNDING proposals
2. Find BIDDING proposals where votingDeadline ≤ now
3. Call biddingService.tallyVotes() for each

### Decision 6: BidSubmissionScreen
- Load user's contractors from ApiClient.getMyContractors()
- If no contractors: show message + button to navigate to ContractorRegistration
- Dropdown to select contractor identity
- Form: description (multiline) + amount (number input, shows totalRaised as reference)

### Decision 7: BidListScreen
- List all bids for a proposal, sorted by voteCount DESC
- Each card: contractor displayName, type chip, description preview, amount, vote count
- "投票" button on each bid → calls voteBid()
- Highlight user's current vote
- If user is proposer and voting ended with tie: show "選擇此投標" button

## Data Flow
```
Contractor submits bid:
  BidSubmissionScreen → ApiClient.createBid() → POST /proposals/{id}/bids
    → BiddingService.submitBid() → BidRepository.create()

Pledger votes:
  BidListScreen → ApiClient.voteBid() → POST /proposals/{id}/vote
    → BiddingService.vote() → BidVoteRepository (delete old + create new)

Auto-tally on deadline:
  SettlementScheduler → proposalRepository.findExpiredBidding()
    → biddingService.tallyVotes() → update bid statuses + proposal status
```

## Existing Code References
- DB tables: Bids, BidVotes in Tables.kt (already exist)
- DTOs: BidDto, BidVoteDto in shared/model/ (already exist)
- Request DTOs: CreateBidRequest, UpdateBidRequest, VoteBidRequest, SelectBidRequest, BiddingResultDto (already exist)
- ProposalRepository.findExpiredBidding() already exists
