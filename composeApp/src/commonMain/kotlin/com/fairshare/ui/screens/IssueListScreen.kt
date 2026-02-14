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
import com.fairshare.shared.model.CreateIssueRequest
import com.fairshare.shared.model.IssueDto
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IssueListScreen(
    onIssueClick: (String) -> Unit,
    onProfileClick: () -> Unit,
) {
    var issues by remember { mutableStateOf<List<IssueDto>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showLoginDialog by remember { mutableStateOf(false) }
    val isLoggedIn by remember { derivedStateOf { AuthManager.isLoggedIn() } }
    val currentUser by AuthManager.currentUser
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    fun reloadIssues() {
        scope.launch {
            loading = true
            try { issues = ApiClient.getIssues(); error = null }
            catch (e: Exception) { error = e.message }
            loading = false
        }
    }

    LaunchedEffect(Unit) {
        try { issues = ApiClient.getIssues(); loading = false }
        catch (e: Exception) { error = e.message; loading = false }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("FairShare") },
                actions = {
                    if (isLoggedIn) {
                        currentUser?.let { user ->
                            Text(
                                user.name,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(end = 4.dp),
                            )
                        }
                        TextButton(onClick = onProfileClick) { Text("個人") }
                    } else {
                        TextButton(onClick = { showLoginDialog = true }) { Text("登入") }
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    if (AuthManager.isLoggedIn()) {
                        showCreateDialog = true
                    } else {
                        scope.launch { snackbarHostState.showSnackbar("請先登入才能建立議題") }
                    }
                }
            ) {
                Text("+")
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                error != null -> Text("載入失敗: $error", Modifier.align(Alignment.Center))
                issues.isEmpty() -> Text("尚無議題", Modifier.align(Alignment.Center))
                else -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp)) {
                    items(issues) { issue ->
                        IssueCard(issue, onClick = { onIssueClick(issue.id) })
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateIssueDialog(
            onDismiss = { showCreateDialog = false },
            onCreated = {
                showCreateDialog = false
                reloadIssues()
            },
        )
    }

    if (showLoginDialog) {
        LoginDialog(
            onDismiss = { showLoginDialog = false },
            onLoggedIn = { showLoginDialog = false },
        )
    }
}

@Composable
private fun CreateIssueDialog(
    onDismiss: () -> Unit,
    onCreated: () -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var tagsInput by remember { mutableStateOf("") }
    var submitting by remember { mutableStateOf(false) }
    var dialogError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    val canSubmit = title.isNotBlank() && description.isNotBlank() && !submitting

    AlertDialog(
        onDismissRequest = { if (!submitting) onDismiss() },
        title = { Text("建立新議題") },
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
                    value = tagsInput,
                    onValueChange = { tagsInput = it },
                    label = { Text("標籤（逗號分隔）") },
                    singleLine = true,
                    enabled = !submitting,
                    modifier = Modifier.fillMaxWidth(),
                )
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
                    val tags = tagsInput
                        .split(",")
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                    scope.launch {
                        try {
                            ApiClient.createIssue(CreateIssueRequest(title, description, tags))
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
private fun LoginDialog(
    onDismiss: () -> Unit,
    onLoggedIn: () -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var submitting by remember { mutableStateOf(false) }
    var dialogError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = { if (!submitting) onDismiss() },
        title = { Text("登入") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("輸入名稱即可登入（實驗模式）", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("名稱") },
                    singleLine = true,
                    enabled = !submitting,
                    modifier = Modifier.fillMaxWidth(),
                )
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
                    scope.launch {
                        try {
                            ApiClient.devLogin(name)
                            onLoggedIn()
                        } catch (e: Exception) {
                            dialogError = e.message ?: "登入失敗"
                            submitting = false
                        }
                    }
                },
                enabled = name.isNotBlank() && !submitting,
            ) {
                if (submitting) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Text("登入")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !submitting) { Text("取消") }
        },
    )
}

@Composable
private fun IssueCard(issue: IssueDto, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Column(Modifier.padding(16.dp)) {
            Text(issue.title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(issue.description.take(100), style = MaterialTheme.typography.bodySmall, maxLines = 2)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("方案: ${issue.proposalCount}", style = MaterialTheme.typography.labelSmall)
                Text("支持者: ${issue.totalSupporters}", style = MaterialTheme.typography.labelSmall)
            }
            if (issue.tags.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text(issue.tags.joinToString(" "), style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}
