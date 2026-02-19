## 1. Server Repositories

- [ ] 1.1 Create `BidRepository` with `findByProposal()` (JOIN Contractors for displayName/type), `findById()`, `findByContractorAndProposal()`, `create()`, `update()`, `updateStatus()`, `rejectAllExcept()`
- [ ] 1.2 Create `BidVoteRepository` with `findByVoterAndProposal()`, `create()`, `deleteByVoterAndProposal()`
- [ ] 1.3 Verify `./gradlew :server:build -x test` passes

## 2. Server Service

- [ ] 2.1 Create `BiddingService` with `submitBid()`, `updateBid()`, `vote()`, `selectBid()`, `tallyVotes()`, `completeProposal()`, `cancelProposal()`
- [ ] 2.2 Verify `./gradlew :server:build -x test` passes

## 3. Server Routes and Wiring

- [ ] 3.1 Create `BidRoutes.kt` with GET/POST /proposals/{id}/bids, PUT /bids/{id}, POST /proposals/{id}/vote, POST /proposals/{id}/select-bid, POST /proposals/{id}/complete, POST /proposals/{id}/cancel
- [ ] 3.2 Wire `BidRepository`, `BidVoteRepository`, `BiddingService` in `Application.kt`; register `bidRoutes()` in `configureRouting()`
- [ ] 3.3 Extend `SettlementScheduler`: accept `BiddingService`, process expired voting deadlines with `tallyVotes()`
- [ ] 3.4 Verify `./gradlew :server:build -x test` passes

## 4. Client API and Screens

- [ ] 4.1 Add `getBids()`, `createBid()`, `updateBid()`, `voteBid()`, `selectBid()`, `completeProposal()`, `cancelProposal()` to `ApiClient`
- [ ] 4.2 Add `Screen.BidSubmission(proposalId)` and `Screen.BidList(proposalId)` to navigation (`Main.kt`)
- [ ] 4.3 Create `BidSubmissionScreen`: contractor selector dropdown, description field, amount field (with totalRaised reference), submit
- [ ] 4.4 Create `BidListScreen`: bid cards (contractor info + description + amount + voteCount), vote button, tie-breaking select button for proposer
- [ ] 4.5 Verify `./gradlew :composeApp:build -x test` passes

## 5. Verify

- [ ] 5.1 Full build: `./gradlew build`
- [ ] 5.2 Manual test: submit bid, vote, tally, tie-breaking flow
