## 1. Shared DTOs and Enums

- [x] 1.1 Rename `ProposalStatus.SUCCESS` → `FUNDED`, `FAILED` → `FUNDING_FAILED`; add `BIDDING`, `EXECUTING`, `COMPLETED`, `CANCELLED`
- [x] 1.2 Create `ExecutionType` enum (`PLATFORM_MANAGED`, `OPEN_BID`)
- [x] 1.3 Create `ContractorType` enum, `ContractorDto`, `BidStatus` enum, `BidDto`, `BidVoteDto`
- [x] 1.4 Extend `ProposalDto`: rename `deadline` → `fundingDeadline`, add `executionType`, `biddingDeadline`, `votingDeadline`
- [x] 1.5 Extend `CreateProposalRequest`: rename `deadline` → `fundingDeadline`, add `executionType`, `biddingDeadline`, `votingDeadline`
- [x] 1.6 Add new request DTOs: `CreateContractorRequest`, `UpdateContractorRequest`, `CreateBidRequest`, `UpdateBidRequest`, `VoteBidRequest`, `SelectBidRequest`, `BiddingResultDto`
- [x] 1.7 Verify `./gradlew :shared:build` passes

## 2. Server DB Schema

- [ ] 2.1 Extend Proposals table: rename `deadline` → `funding_deadline`, add `execution_type`, `bidding_deadline`, `voting_deadline`
- [ ] 2.2 Add Contractors, Bids, BidVotes tables
- [ ] 2.3 Register new tables in `DatabaseFactory.kt`
- [ ] 2.4 Verify `./gradlew :server:build -x test` passes

## 3. Server Repository and Routes

- [ ] 3.1 Update `ProposalRepository`: rename deadline mapping, add new field mapping in `toProposalDto()` and `create()`
- [ ] 3.2 Add `findExpiredBidding()` and `findBiddingPastBiddingDeadline()` query methods to `ProposalRepository`
- [ ] 3.3 Update `ProposalRoutes` create-proposal handler: parse `executionType`, `fundingDeadline`, `biddingDeadline`, `votingDeadline` with OPEN_BID validation
- [ ] 3.4 Verify `./gradlew :server:build -x test` passes

## 4. Server Settlement Logic

- [ ] 4.1 Update `SettlementService`: rename deadline references, transition to `EXECUTING` (PLATFORM_MANAGED) or `BIDDING` (OPEN_BID) on success; use `FUNDING_FAILED` on failure
- [ ] 4.2 Update `SettlementScheduler`: rename deadline references (`fundingDeadline`)
- [ ] 4.3 Fix existing tests to use renamed status values (`FUNDED`, `FUNDING_FAILED`)
- [ ] 4.4 Verify `./gradlew :server:test` passes

## 5. Client Updates

- [ ] 5.1 Update `ApiClient`: rename `deadline` → `fundingDeadline` in all request/response handling
- [ ] 5.2 Update all screens referencing `deadline` → `fundingDeadline` (ProposalDetailScreen, PledgeScreen, SettlementResultScreen, etc.)
- [ ] 5.3 Update `CreateProposalDialog`: add executionType radio group, conditional biddingDeadline/votingDeadline inputs, validation
- [ ] 5.4 Add execution type label to proposal cards in IssueDetailScreen ("平台執行" / "公開招標")
- [ ] 5.5 Verify `./gradlew :composeApp:build -x test` passes

## 6. Verify

- [ ] 6.1 Full build: `./gradlew build`
- [ ] 6.2 Start server and client, verify creating PLATFORM_MANAGED and OPEN_BID proposals works
