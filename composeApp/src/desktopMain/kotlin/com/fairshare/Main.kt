package com.fairshare

import androidx.compose.runtime.*
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import com.fairshare.ui.navigation.Screen
import com.fairshare.ui.screens.*
import com.fairshare.ui.theme.FairShareTheme

fun main() = application {
    Window(onCloseRequest = ::exitApplication, title = "FairShare") {
        FairShareTheme {
            var currentScreen by remember { mutableStateOf<Screen>(Screen.IssueList) }
            val navStack = remember { mutableStateListOf<Screen>() }

            fun navigateTo(screen: Screen) { navStack.add(currentScreen); currentScreen = screen }
            fun goBack() { if (navStack.isNotEmpty()) currentScreen = navStack.removeLast() }

            when (val screen = currentScreen) {
                is Screen.IssueList -> IssueListScreen(
                    onIssueClick = { navigateTo(Screen.IssueDetail(it)) },
                    onProfileClick = { navigateTo(Screen.Profile) },
                )
                is Screen.IssueDetail -> IssueDetailScreen(
                    issueId = screen.issueId, onBack = ::goBack,
                    onProposalClick = { navigateTo(Screen.ProposalDetail(it)) },
                )
                is Screen.ProposalDetail -> ProposalDetailScreen(
                    proposalId = screen.proposalId, onBack = ::goBack,
                    onPledgeClick = { navigateTo(Screen.Pledge(screen.proposalId)) },
                    onResultClick = { navigateTo(Screen.SettlementResult(screen.proposalId)) },
                    onBidListClick = { navigateTo(Screen.BidList(screen.proposalId)) },
                    onBidSubmissionClick = { navigateTo(Screen.BidSubmission(screen.proposalId)) },
                )
                is Screen.Pledge -> PledgeScreen(
                    proposalId = screen.proposalId, onBack = ::goBack,
                    onSuccess = ::goBack,
                )
                is Screen.Profile -> ProfileScreen(
                    onBack = ::goBack,
                    onLogout = { navStack.clear(); currentScreen = Screen.IssueList },
                    onContractorRegistration = { navigateTo(Screen.ContractorRegistration) },
                )
                is Screen.SettlementResult -> SettlementResultScreen(
                    proposalId = screen.proposalId, onBack = ::goBack,
                )
                is Screen.ContractorRegistration -> ContractorRegistrationScreen(
                    onBack = ::goBack,
                )
                is Screen.BidSubmission -> BidSubmissionScreen(
                    proposalId = screen.proposalId,
                    onBack = ::goBack,
                    onSuccess = ::goBack,
                )
                is Screen.BidList -> BidListScreen(
                    proposalId = screen.proposalId,
                    onBack = ::goBack,
                    onSubmitBid = { navigateTo(Screen.BidSubmission(screen.proposalId)) },
                )
            }
        }
    }
}
