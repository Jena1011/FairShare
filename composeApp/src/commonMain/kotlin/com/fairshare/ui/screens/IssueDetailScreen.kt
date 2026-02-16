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
import com.fairshare.data.AuthManager
import com.fairshare.shared.model.CreateProposalRequest
import com.fairshare.shared.model.IssueDto
import com.fairshare.shared.model.ProposalDto
import kotlinx.coroutines.launch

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
    var showCreateDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun reloadProposals() {
        scope.launch {
            try { proposals = ApiClient.getProposals(issueId) } catch (_: Exception) {}
        }
    }

    LaunchedEffect(issueId) {
        try {
            issue = ApiClient.getIssue(issueId)
            proposals = ApiClient.getProposals(issueId)
        } catch (_: Exception) {}
        loading = false
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text(issue?.title ?: "議題詳情") },
                navigationIcon = { TextButton(onClick = onBack) { Text("返回") } })
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    if (AuthManager.isLoggedIn()) {
                        showCreateDialog = true
                    } else {
                        scope.launch { snackbarHostState.showSnackbar("請先登入才能建立提案") }
                    }
                }
            ) {
                Text("+")
            }
        },
    ) { padding ->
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

    if (showCreateDialog) {
        CreateProposalDialog(
            onDismiss = { showCreateDialog = false },
            onCreated = {
                showCreateDialog = false
                reloadProposals()
            },
            issueId = issueId,
        )
    }
}

@Composable
private fun CreateProposalDialog(
    onDismiss: () -> Unit,
    onCreated: () -> Unit,
    issueId: String,
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var deadlineInput by remember { mutableStateOf("") }
    var submitting by remember { mutableStateOf(false) }
    var dialogError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    val deadlineRegex = remember { Regex("""^\d{4}-\d{2}-\d{2}(T\d{2}:\d{2})?$""") }
    val isDeadlineValid = deadlineInput.isBlank() || deadlineRegex.matches(deadlineInput)
    val canSubmit = title.isNotBlank() && description.isNotBlank() && deadlineInput.isNotBlank()
        && isDeadlineValid && !submitting

    AlertDialog(
        onDismissRequest = { if (!submitting) onDismiss() },
        title = { Text("建立新提案") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("標題") },
                    singleLine = true,
                    enabled = !submitting,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("描述") },
                    minLines = 3,
                    maxLines = 5,
                    enabled = !submitting,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = deadlineInput,
                    onValueChange = { deadlineInput = it },
                    label = { Text("截止時間") },
                    placeholder = { Text("yyyy-MM-dd 或 yyyy-MM-ddTHH:mm") },
                    singleLine = true,
                    enabled = !submitting,
                    isError = deadlineInput.isNotBlank() && !isDeadlineValid,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (deadlineInput.isNotBlank() && !isDeadlineValid) {
                    Text(
                        "格式錯誤，請輸入 yyyy-MM-dd 或 yyyy-MM-ddTHH:mm",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                if (dialogError != null) {
                    Text(
                        dialogError!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    submitting = true
                    dialogError = null
                    val raw = if (deadlineInput.contains("T")) deadlineInput else "${deadlineInput}T23:59:00"
                    val withSeconds = if (raw.matches(Regex(""".+T\d{2}:\d{2}$"""))) "${raw}:00" else raw
                    val deadline = if (withSeconds.endsWith("Z")) withSeconds else "${withSeconds}Z"
                    scope.launch {
                        try {
                            ApiClient.createProposal(issueId, CreateProposalRequest(title, description, deadline))
                            onCreated()
                        } catch (e: Exception) {
                            dialogError = e.message ?: "建立失敗"
                            submitting = false
                        }
                    }
                },
                enabled = canSubmit,
            ) {
                if (submitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text("建立")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !submitting) {
                Text("取消")
            }
        },
    )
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
