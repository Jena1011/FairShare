# Proposal Lifecycle UI

## Problem
ProposalDetailScreen currently only handles FUNDING status. After implementing contractor management and bidding/voting, the screen needs to show appropriate UI for all proposal lifecycle states: FUNDING, BIDDING, EXECUTING, COMPLETED, CANCELLED, FUNDING_FAILED.

## Proposed Solution
Update ProposalDetailScreen with status-dependent UI sections and action buttons. Add navigation links to BidListScreen and BidSubmissionScreen. Run full integration test of the complete bidding flow.

## Scope
- ProposalDetailScreen: show executionType label, bidding/voting deadlines, status-dependent action buttons
- Status-specific UI:
  - FUNDING: "我要支持" (existing)
  - BIDDING: "查看投標" + "我要投標" buttons
  - EXECUTING: "執行中" status, "標記完成" for proposer
  - COMPLETED: "已完成" display
  - CANCELLED/FUNDING_FAILED: terminal status display
- Full integration testing of the complete flow

## Dependencies
- Requires `contractor-management` and `bidding-voting` changes to be implemented first

## Out of Scope
- Milestone-based payment tracking (future)
- Dispute resolution UI (future)
