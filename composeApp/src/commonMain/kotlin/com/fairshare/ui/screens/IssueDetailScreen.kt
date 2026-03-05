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
import com.fairshare.shared.model.ExecutionType
import com.fairshare.shared.model.IssueDto
import com.fairshare.shared.model.ProposalDto
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant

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
        while (isActive) {
            try {
                issue = ApiClient.getIssue(issueId)
                proposals = ApiClient.getProposals(issueId)
            } catch (_: Exception) {}
            loading = false
            delay(30_000)
        }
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
    var executionType by remember { mutableStateOf(ExecutionType.PLATFORM_MANAGED) }
    var biddingDeadlineInput by remember { mutableStateOf("") }
    var votingDeadlineInput by remember { mutableStateOf("") }
    var submitting by remember { mutableStateOf(false) }
    var dialogError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    val deadlineRegex = remember { Regex("""^\d{4}-\d{2}-\d{2}(T\d{2}:\d{2})?$""") }
    val isDeadlineValid = deadlineInput.isBlank() || deadlineRegex.matches(deadlineInput)
    val isBiddingDeadlineValid = biddingDeadlineInput.isBlank() || deadlineRegex.matches(biddingDeadlineInput)
    val isVotingDeadlineValid = votingDeadlineInput.isBlank() || deadlineRegex.matches(votingDeadlineInput)

    val isOpenBid = executionType == ExecutionType.OPEN_BID
    val canSubmit = title.isNotBlank() && description.isNotBlank() && deadlineInput.isNotBlank()
        && isDeadlineValid && !submitting
        && (!isOpenBid || (biddingDeadlineInput.isNotBlank() && isBiddingDeadlineValid
        && votingDeadlineInput.isNotBlank() && isVotingDeadlineValid))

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
                    label = { Text("募資截止時間") },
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

                // Execution type selection
                Text("執行方式", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = executionType == ExecutionType.PLATFORM_MANAGED,
                            onClick = { executionType = ExecutionType.PLATFORM_MANAGED },
                            enabled = !submitting,
                        )
                        Text("平台執行")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = executionType == ExecutionType.OPEN_BID,
                            onClick = { executionType = ExecutionType.OPEN_BID },
                            enabled = !submitting,
                        )
                        Text("公開招標")
                    }
                }

                // Conditional deadline fields for OPEN_BID
                if (isOpenBid) {
                    OutlinedTextField(
                        value = biddingDeadlineInput,
                        onValueChange = { biddingDeadlineInput = it },
                        label = { Text("招標截止時間") },
                        placeholder = { Text("yyyy-MM-dd 或 yyyy-MM-ddTHH:mm") },
                        singleLine = true,
                        enabled = !submitting,
                        isError = biddingDeadlineInput.isNotBlank() && !isBiddingDeadlineValid,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = votingDeadlineInput,
                        onValueChange = { votingDeadlineInput = it },
                        label = { Text("投票截止時間") },
                        placeholder = { Text("yyyy-MM-dd 或 yyyy-MM-ddTHH:mm") },
                        singleLine = true,
                        enabled = !submitting,
                        isError = votingDeadlineInput.isNotBlank() && !isVotingDeadlineValid,
                        modifier = Modifier.fillMaxWidth(),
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
                    fun toInstantStr(input: String): String {
                        val raw = if (input.contains("T")) input else "${input}T23:59:00"
                        val withSeconds = if (raw.matches(Regex(""".+T\d{2}:\d{2}$"""))) "${raw}:00" else raw
                        // Treat user input as local time, convert to UTC
                        return LocalDateTime.parse(withSeconds)
                            .toInstant(TimeZone.currentSystemDefault())
                            .toString()
                    }
                    val fundingDeadline = toInstantStr(deadlineInput)
                    val biddingDeadline = if (isOpenBid) toInstantStr(biddingDeadlineInput) else null
                    val votingDeadline = if (isOpenBid) toInstantStr(votingDeadlineInput) else null
                    scope.launch {
                        try {
                            ApiClient.createProposal(issueId, CreateProposalRequest(
                                title = title,
                                description = description,
                                fundingDeadline = fundingDeadline,
                                executionType = executionType,
                                biddingDeadline = biddingDeadline,
                                votingDeadline = votingDeadline,
                            ))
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
    val executionLabel = when (proposal.executionType) {
        ExecutionType.PLATFORM_MANAGED -> "平台執行"
        ExecutionType.OPEN_BID -> "公開招標"
    }
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Column(Modifier.padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(proposal.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                AssistChip(onClick = {}, label = { Text(proposal.status.name) })
            }
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(onClick = {}, label = { Text(executionLabel) })
                Text("支持者: ${proposal.supporterCount} | 期限: ${proposal.fundingDeadline.take(10)}",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.align(Alignment.CenterVertically))
            }
        }
    }
}
