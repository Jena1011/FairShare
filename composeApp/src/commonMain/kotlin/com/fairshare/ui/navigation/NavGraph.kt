package com.fairshare.ui.navigation

sealed class Screen {
    data object IssueList : Screen()
    data class IssueDetail(val issueId: String) : Screen()
    data class ProposalDetail(val proposalId: String) : Screen()
    data class Pledge(val proposalId: String) : Screen()
    data object Profile : Screen()
    data class SettlementResult(val proposalId: String) : Screen()
    data object ContractorRegistration : Screen()
    data class BidSubmission(val proposalId: String) : Screen()
    data class BidList(val proposalId: String) : Screen()
}
