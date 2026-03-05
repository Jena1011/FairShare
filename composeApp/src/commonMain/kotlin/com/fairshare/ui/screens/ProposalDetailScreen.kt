package com.fairshare.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.fairshare.data.ApiClient
import com.fairshare.shared.model.ProposalDto
import com.fairshare.shared.model.ProposalStatus
import com.fairshare.shared.model.ProposalStatusDto
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

@Composable
fun ProposalDetailScreen(
    proposalId: String,
    onBack: () -> Unit,
    onPledgeClick: () -> Unit,
    onResultClick: () -> Unit,
    onBidListClick: () -> Unit = {},
) {
    var proposal by remember { mutableStateOf<ProposalDto?>(null) }
    var status by remember { mutableStateOf<ProposalStatusDto?>(null) }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(proposalId) {
        while (isActive) {
            try {
                proposal = ApiClient.getProposal(proposalId)
                status = ApiClient.getProposalStatus(proposalId)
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
                    Text(p.description, style = MaterialTheme.typography.bodyLarge)
                    Spacer(Modifier.height(16.dp))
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
                    when (p.status) {
                        ProposalStatus.FUNDING -> Button(onClick = onPledgeClick, Modifier.fillMaxWidth()) { Text("我要支持") }
                        ProposalStatus.BIDDING -> Button(onClick = onBidListClick, Modifier.fillMaxWidth()) { Text("查看投標") }
                        else -> Button(onClick = onResultClick, Modifier.fillMaxWidth()) { Text("查看結算結果") }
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
