package com.fairshare.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.fairshare.data.ApiClient
import com.fairshare.data.AuthManager
import com.fairshare.shared.model.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BidListScreen(
    proposalId: String,
    onBack: () -> Unit,
    onSubmitBid: () -> Unit,
) {
    var proposal by remember { mutableStateOf<ProposalDto?>(null) }
    var bids by remember { mutableStateOf<List<BidDto>>(emptyList()) }
    var myVote by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }
    var pollTick by remember { mutableStateOf(0) }
    var actionInProgress by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val currentUserId = AuthManager.currentUser.value?.id

    fun reload() {
        scope.launch {
            try {
                proposal = ApiClient.getProposal(proposalId)
                val loadedBids = ApiClient.getBids(proposalId)
                bids = loadedBids.sortedByDescending { it.voteCount }
            } catch (_: Exception) {}
        }
    }

    LaunchedEffect(proposalId) {
        while (isActive) {
            try {
                proposal = ApiClient.getProposal(proposalId)
                val loadedBids = ApiClient.getBids(proposalId)
                bids = loadedBids.sortedByDescending { it.voteCount }
            } catch (_: Exception) {}
            loading = false
            pollTick++
            delay(30_000)
        }
    }

    val now = run { pollTick; Clock.System.now() }

    val isBiddingOpen = proposal?.let { p ->
        p.status == ProposalStatus.BIDDING && (p.biddingDeadline?.let {
            try { now < Instant.parse(it) } catch (_: Exception) { true }
        } ?: true)
    } ?: false

    val isVotingOpen = proposal?.let { p ->
        p.status == ProposalStatus.BIDDING && (p.votingDeadline?.let {
            try { now < Instant.parse(it) } catch (_: Exception) { true }
        } ?: true)
    } ?: false

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("投標列表") },
                navigationIcon = { TextButton(onClick = onBack) { Text("返回") } },
                actions = {
                    if (isBiddingOpen) {
                        TextButton(onClick = onSubmitBid) { Text("提交投標") }
                    }
                },
            )
        },
    ) { padding ->
        if (loading) {
            Box(Modifier.fillMaxSize().padding(padding)) {
                CircularProgressIndicator(Modifier.align(Alignment.Center))
            }
        } else if (bids.isEmpty()) {
            Column(
                Modifier.fillMaxSize().padding(padding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text("尚無投標", style = MaterialTheme.typography.titleMedium)
                if (isBiddingOpen) {
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = onSubmitBid) { Text("提交投標") }
                }
            }
        } else {
            LazyColumn(
                Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (error != null) {
                    item {
                        Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }

                items(bids) { bid ->
                    BidCard(
                        bid = bid,
                        isProposer = proposal?.creatorId == currentUserId,
                        proposalStatus = proposal?.status,
                        isVotingOpen = isVotingOpen,
                        isVoted = myVote == bid.id,
                        actionInProgress = actionInProgress,
                        onVote = {
                            actionInProgress = true
                            error = null
                            scope.launch {
                                try {
                                    ApiClient.voteBid(proposalId, VoteBidRequest(bidId = bid.id))
                                    myVote = bid.id
                                    reload()
                                } catch (e: Exception) {
                                    error = e.message ?: "投票失敗"
                                }
                                actionInProgress = false
                            }
                        },
                        onSelect = {
                            actionInProgress = true
                            error = null
                            scope.launch {
                                try {
                                    ApiClient.selectBid(proposalId, SelectBidRequest(bidId = bid.id))
                                    reload()
                                } catch (e: Exception) {
                                    error = e.message ?: "選擇失敗"
                                }
                                actionInProgress = false
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun BidCard(
    bid: BidDto,
    isProposer: Boolean,
    proposalStatus: ProposalStatus?,
    isVotingOpen: Boolean,
    isVoted: Boolean,
    actionInProgress: Boolean,
    onVote: () -> Unit,
    onSelect: () -> Unit,
) {
    val typeLabel = when (bid.contractorType) {
        "INDIVIDUAL" -> "個人"
        "TEAM" -> "團隊"
        else -> bid.contractorType ?: ""
    }
    val statusLabel = when (bid.status) {
        BidStatus.SELECTED -> "已選中"
        BidStatus.REJECTED -> "已拒絕"
        BidStatus.WITHDRAWN -> "已撤回"
        BidStatus.PENDING -> ""
    }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(bid.contractorDisplayName ?: "未知", style = MaterialTheme.typography.titleSmall)
                    if (typeLabel.isNotBlank()) {
                        AssistChip(onClick = {}, label = { Text(typeLabel) })
                    }
                }
                if (statusLabel.isNotBlank()) {
                    AssistChip(onClick = {}, label = { Text(statusLabel) })
                }
            }

            Spacer(Modifier.height(8.dp))
            Text(bid.description, style = MaterialTheme.typography.bodyMedium, maxLines = 3)

            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("金額: ${formatAmount(bid.amount)}", style = MaterialTheme.typography.bodyMedium)
                Text("${bid.voteCount} 票", style = MaterialTheme.typography.bodyMedium)
            }

            if (proposalStatus == ProposalStatus.BIDDING && bid.status == BidStatus.PENDING) {
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (isVotingOpen) {
                        OutlinedButton(
                            onClick = onVote,
                            enabled = !actionInProgress,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(if (isVoted) "已投票" else "投票")
                        }
                    }

                    if (isProposer) {
                        Button(
                            onClick = onSelect,
                            enabled = !actionInProgress,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("選擇此投標")
                        }
                    }
                }
            }
        }
    }
}
