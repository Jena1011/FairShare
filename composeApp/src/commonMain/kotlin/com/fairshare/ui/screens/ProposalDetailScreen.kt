package com.fairshare.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.fairshare.data.ApiClient
import com.fairshare.data.AuthManager
import com.fairshare.shared.model.ContractorDto
import com.fairshare.shared.model.ExecutionType
import com.fairshare.shared.model.ProposalDto
import com.fairshare.shared.model.ProposalStatus
import com.fairshare.shared.model.ProposalStatusDto
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@Composable
fun ProposalDetailScreen(
    proposalId: String,
    onBack: () -> Unit,
    onPledgeClick: () -> Unit,
    onResultClick: () -> Unit,
    onBidListClick: () -> Unit = {},
    onBidSubmissionClick: () -> Unit = {},
) {
    var proposal by remember { mutableStateOf<ProposalDto?>(null) }
    var status by remember { mutableStateOf<ProposalStatusDto?>(null) }
    var contractors by remember { mutableStateOf<List<ContractorDto>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var completing by remember { mutableStateOf(false) }
    var completeError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(proposalId) {
        while (isActive) {
            try {
                proposal = ApiClient.getProposal(proposalId)
                status = ApiClient.getProposalStatus(proposalId)
                if (AuthManager.isLoggedIn()) {
                    contractors = try { ApiClient.getMyContractors() } catch (_: Exception) { emptyList() }
                }
            } catch (_: Exception) {}
            loading = false
            delay(30_000)
        }
    }

    Scaffold(topBar = {
        TopAppBar(title = { Text(proposal?.title ?: "方案詳情") },
            navigationIcon = { TextButton(onClick = onBack) { Text("返回") } })
    }) { padding ->
        if (loading) {
            Box(Modifier.fillMaxSize().padding(padding)) { CircularProgressIndicator(Modifier.align(Alignment.Center)) }
        } else {
            Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                proposal?.let { p ->
                    // Execution type label
                    val executionLabel = when (p.executionType) {
                        ExecutionType.OPEN_BID -> "公開招標"
                        ExecutionType.PLATFORM_MANAGED -> "自行執行"
                    }
                    Text(
                        executionLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.height(8.dp))

                    Text(p.description, style = MaterialTheme.typography.bodyLarge)
                    Spacer(Modifier.height(16.dp))

                    // Deadlines
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text("時程", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(8.dp))
                            Text("募資截止: ${p.fundingDeadline}")
                            if (p.biddingDeadline != null) {
                                Text("投標截止: ${p.biddingDeadline}")
                            }
                            if (p.votingDeadline != null) {
                                Text("投票截止: ${p.votingDeadline}")
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))

                    // Funding stats
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text("募資統計", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(8.dp))
                            status?.let { s ->
                                Text("支持者: ${s.supporterCount} 人")
                                Text("預估募資: ${formatAmount(s.estimatedTotal)}")
                                Text("IQR 基準: ${formatAmount(s.iqrThreshold)}")
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))

                    // Status-dependent UI
                    val currentUserId = AuthManager.currentUser.value?.id
                    val isProposer = currentUserId == p.creatorId

                    when (p.status) {
                        ProposalStatus.FUNDING -> {
                            Button(onClick = onPledgeClick, Modifier.fillMaxWidth()) { Text("我要支持") }
                        }
                        ProposalStatus.FUNDED -> {
                            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                                Column(Modifier.padding(16.dp)) {
                                    Text("已達標，等待進入下一階段", style = MaterialTheme.typography.bodyLarge)
                                }
                            }
                        }
                        ProposalStatus.BIDDING -> {
                            Button(onClick = onBidListClick, Modifier.fillMaxWidth()) { Text("查看投標") }
                            if (contractors.isNotEmpty()) {
                                Spacer(Modifier.height(8.dp))
                                OutlinedButton(onClick = onBidSubmissionClick, Modifier.fillMaxWidth()) { Text("我要投標") }
                            }
                        }
                        ProposalStatus.EXECUTING -> {
                            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                                Column(Modifier.padding(16.dp)) {
                                    Text("執行中", style = MaterialTheme.typography.titleMedium)
                                }
                            }
                            if (isProposer) {
                                Spacer(Modifier.height(8.dp))
                                Button(
                                    onClick = {
                                        completing = true
                                        completeError = null
                                        scope.launch {
                                            try {
                                                ApiClient.completeProposal(proposalId)
                                                proposal = ApiClient.getProposal(proposalId)
                                            } catch (e: Exception) {
                                                completeError = e.message ?: "標記完成失敗"
                                            }
                                            completing = false
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    enabled = !completing,
                                ) { Text(if (completing) "處理中..." else "標記完成") }
                                completeError?.let {
                                    Spacer(Modifier.height(4.dp))
                                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                        ProposalStatus.COMPLETED -> {
                            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
                                Column(Modifier.padding(16.dp)) {
                                    Text("已完成", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onTertiaryContainer)
                                }
                            }
                        }
                        ProposalStatus.FUNDING_FAILED -> {
                            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                                Column(Modifier.padding(16.dp)) {
                                    Text("募資未達標", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onErrorContainer)
                                }
                            }
                        }
                        ProposalStatus.CANCELLED -> {
                            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                                Column(Modifier.padding(16.dp)) {
                                    Text("已取消", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onErrorContainer)
                                }
                            }
                        }
                    }

                    // Show settlement result link for post-funding statuses
                    if (p.status in listOf(ProposalStatus.EXECUTING, ProposalStatus.COMPLETED)) {
                        Spacer(Modifier.height(8.dp))
                        TextButton(onClick = onResultClick, Modifier.fillMaxWidth()) { Text("查看結算結果") }
                    }
                }
            }
        }
    }
}

fun formatAmount(cents: Long): String {
    val yuan = cents / 100.0
    return "NT$ ${String.format("%,.0f", yuan)}"
}
