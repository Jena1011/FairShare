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

@Composable
fun SettlementResultScreen(proposalId: String, onBack: () -> Unit) {
    var proposal by remember { mutableStateOf<ProposalDto?>(null) }
    var status by remember { mutableStateOf<ProposalStatusDto?>(null) }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(proposalId) {
        try {
            proposal = ApiClient.getProposal(proposalId)
            status = ApiClient.getProposalStatus(proposalId)
        } catch (_: Exception) {}
        loading = false
    }

    Scaffold(topBar = {
        TopAppBar(title = { Text("結算結果") },
            navigationIcon = { TextButton(onClick = onBack) { Text("返回") } })
    }) { padding ->
        if (loading) {
            Box(Modifier.fillMaxSize().padding(padding)) { CircularProgressIndicator(Modifier.align(Alignment.Center)) }
        } else {
            Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                proposal?.let { p ->
                    val isSuccess = p.status != ProposalStatus.FUNDING_FAILED
                    Text(if (isSuccess) "募資成功" else "募資失敗",
                        style = MaterialTheme.typography.headlineLarge,
                        color = if (isSuccess) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                    Spacer(Modifier.height(16.dp))
                    Text(p.title, style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(24.dp))
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text("募資結果", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(8.dp))
                            p.totalRaised?.let { Text("募得金額: ${formatAmount(it)}") }
                            status?.let { s ->
                                Text("IQR 基準: ${formatAmount(s.iqrThreshold)}")
                                Text("支持人數: ${s.supporterCount}")
                            }
                        }
                    }
                }
            }
        }
    }
}
