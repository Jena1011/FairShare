## 1. Server Repositories

- [x] 1.1 Create `BidRepository` with `findByProposal()` (JOIN Contractors for displayName/type), `findById()`, `findByContractorAndProposal()`, `create()`, `update()`, `updateStatus()`, `rejectAllExcept()`
- [x] 1.2 Create `BidVoteRepository` with `findByVoterAndProposal()`, `create()`, `deleteByVoterAndProposal()`
- [x] 1.3 Verify `./gradlew :server:build -x test` passes

## 2. Server Service

- [x] 2.1 Create `BiddingService` with `submitBid()`, `updateBid()`, `vote()`, `selectBid()`, `tallyVotes()`, `completeProposal()`, `cancelProposal()`
- [x] 2.2 Verify `./gradlew :server:build -x test` passes

## 3. Server Routes and Wiring

- [x] 3.1 Create `BidRoutes.kt` with GET/POST /proposals/{id}/bids, PUT /bids/{id}, POST /proposals/{id}/vote, POST /proposals/{id}/select-bid, POST /proposals/{id}/complete, POST /proposals/{id}/cancel
- [x] 3.2 Wire `BidRepository`, `BidVoteRepository`, `BiddingService` in `Application.kt`; register `bidRoutes()` in `configureRouting()`
- [x] 3.3 Extend `SettlementScheduler`: accept `BiddingService`, process expired voting deadlines with `tallyVotes()`
- [x] 3.4 Verify `./gradlew :server:build -x test` passes

## 4. Client API and Screens

- [x] 4.1 Add `getBids()`, `createBid()`, `updateBid()`, `voteBid()`, `selectBid()`, `completeProposal()`, `cancelProposal()` to `ApiClient`
- [x] 4.2 Add `Screen.BidSubmission(proposalId)` and `Screen.BidList(proposalId)` to navigation (`Main.kt`)
- [x] 4.3 Create `BidSubmissionScreen`: contractor selector dropdown, description field, amount field (with totalRaised reference), submit
- [x] 4.4 Create `BidListScreen`: bid cards (contractor info + description + amount + voteCount), vote button, tie-breaking select button for proposer
- [x] 4.5 Verify `./gradlew :composeApp:build -x test` passes

## 5. Verify

- [x] 5.1 Full build: `./gradlew build`
- [x] 5.2 Manual test: submit bid, vote, tally, tie-breaking flow
