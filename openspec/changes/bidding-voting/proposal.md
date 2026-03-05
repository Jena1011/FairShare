# Bidding & Voting System

## Problem
After a proposal enters BIDDING status (OPEN_BID type), there is no mechanism for contractors to submit bids, for pledgers to vote on bids, or for the system to automatically tally votes when the voting deadline expires.

## Proposed Solution
Implement the full bidding and voting flow:
- Server: BidRepository + BidVoteRepository + BiddingService + BidRoutes + SettlementScheduler voting deadline handling
- Client: ApiClient bid/vote methods + BidSubmissionScreen + BidListScreen (with voting)
- Wire everything into Application.kt

## Scope
- BidRepository (CRUD + query by proposal/contractor)
- BidVoteRepository (create, delete, find by voter+proposal)
- BiddingService: submitBid, updateBid, vote, selectBid (tie-breaking), tallyVotes, completeProposal, cancelProposal
- BidRoutes: GET/POST /proposals/{id}/bids, PUT /bids/{id}, POST /proposals/{id}/vote, POST /proposals/{id}/select-bid, POST /proposals/{id}/complete, POST /proposals/{id}/cancel
- SettlementScheduler: detect expired voting deadlines and auto-tally
- ApiClient: getBids, createBid, updateBid, voteBid, selectBid, completeProposal, cancelProposal
- BidSubmissionScreen: contractor selector + plan + price form
- BidListScreen: bid cards with vote buttons + tie-breaking UI

## Dependencies
- Requires `contractor-management` change to be implemented first (ContractorRepository must exist)

## Out of Scope
- ProposalDetailScreen UI updates (separate change: proposal-lifecycle-ui)
- Vote weighting by pledge amount (future iteration)
