package com.fairshare.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.fairshare.data.ApiClient
import com.fairshare.shared.model.IssueDto
import com.fairshare.shared.model.ProposalDto

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IssueDetailScreen(
    issueId: String,
    onBack: () -> Unit,
    onProposalClick: (String) -> Unit,
) {
    var issue by remember { mutableStateOf<IssueDto?>(null) }
    var proposals by remember { mutableStateOf<List<ProposalDto>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(issueId) {
        try {
            issue = ApiClient.getIssue(issueId)
            proposals = ApiClient.getProposals(issueId)
        } catch (_: Exception) {}
        loading = false
    }

    Scaffold(topBar = {
        TopAppBar(title = { Text(issue?.title ?: "議題詳情") },
            navigationIcon = { TextButton(onClick = onBack) { Text("返回") } })
    }) { padding ->
        if (loading) {
            Box(Modifier.fillMaxSize().padding(padding)) { CircularProgressIndicator(Modifier.align(Alignment.Center)) }
        } else {
            LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp)) {
                issue?.let { i ->
                    item {
                        Text(i.description, style = MaterialTheme.typography.bodyLarge)
                        Spacer(Modifier.height(16.dp))
                        Text("解決方案", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                    }
                }
                items(proposals) { proposal ->
                    ProposalCard(proposal, onClick = { onProposalClick(proposal.id) })
                    Spacer(Modifier.height(8.dp))
                }
                if (proposals.isEmpty()) {
                    item { Text("尚無解決方案", style = MaterialTheme.typography.bodyMedium) }
                }
            }
        }
    }
}

@Composable
private fun ProposalCard(proposal: ProposalDto, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Column(Modifier.padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(proposal.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                AssistChip(onClick = {}, label = { Text(proposal.status.name) })
            }
            Spacer(Modifier.height(4.dp))
            Text("支持者: ${proposal.supporterCount} | 期限: ${proposal.deadline.take(10)}",
                style = MaterialTheme.typography.bodySmall)
        }
    }
}
