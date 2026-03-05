# Proposal Lifecycle UI — Design

## Architecture Decisions

### Decision 1: Status-Dependent Sections in ProposalDetailScreen
Use a `when(proposal.status)` block to render different UI sections:
- FUNDING → existing pledge section
- BIDDING → bid list summary + action buttons
- EXECUTING → execution status card
- COMPLETED → completion banner
- FUNDING_FAILED / CANCELLED → terminal status message

### Decision 2: Action Buttons
| Status | User Role | Button | Action |
|--------|-----------|--------|--------|
| FUNDING | Any logged-in | "我要支持" | Navigate to PledgeScreen |
| BIDDING | Has contractor | "我要投標" | Navigate to BidSubmissionScreen |
| BIDDING | Any | "查看投標" | Navigate to BidListScreen |
| EXECUTING | Proposer | "標記完成" | Call completeProposal() |
| BIDDING (tie) | Proposer | "選擇中標者" | Navigate to BidListScreen (selection mode) |

### Decision 3: Deadline Display
Show relevant deadlines based on status:
- FUNDING: show fundingDeadline
- BIDDING: show biddingDeadline + votingDeadline
- EXECUTING+: show original deadlines as reference

### Decision 4: Minimal Navigation Changes
Only add Screen entries that don't exist yet. BidSubmission and BidList should already be added by bidding-voting change.

## Existing Code References
- ProposalDetailScreen: `composeApp/.../screens/ProposalDetailScreen.kt`
- Navigation: `composeApp/.../Main.kt` (Screen sealed class)
- ApiClient: completeProposal(), cancelProposal() should exist from bidding-voting change
