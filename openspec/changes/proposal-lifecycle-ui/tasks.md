## 1. ProposalDetailScreen Updates

- [ ] 1.1 Add executionType label and bidding/voting deadline display to ProposalDetailScreen
- [ ] 1.2 Add status-dependent UI sections: FUNDING (existing), BIDDING (bid count + action buttons), EXECUTING (status card + complete button for proposer), COMPLETED (banner), FUNDING_FAILED/CANCELLED (terminal message)
- [ ] 1.3 Add "查看投標" button → navigate to BidListScreen; "我要投標" button → navigate to BidSubmissionScreen (only if user has contractor identity)
- [ ] 1.4 Add "標記完成" button for proposer when status is EXECUTING
- [ ] 1.5 Verify `./gradlew :composeApp:build -x test` passes

## 2. Integration Verification

- [ ] 2.1 Full build: `./gradlew build`
- [ ] 2.2 Full integration test: create OPEN_BID proposal → pledge → settle → BIDDING → submit bids → vote → tally → EXECUTING → complete
- [ ] 2.3 Verify PLATFORM_MANAGED flow still works: create → pledge → settle → EXECUTING → complete
