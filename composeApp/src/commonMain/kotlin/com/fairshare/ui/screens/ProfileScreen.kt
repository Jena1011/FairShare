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
import com.fairshare.shared.model.PledgeDto

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(onBack: () -> Unit, onLogout: () -> Unit = {}) {
    var pledges by remember { mutableStateOf<List<PledgeDto>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        try { pledges = ApiClient.getMyPledges() } catch (_: Exception) {}
        loading = false
    }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text("個人頁面") },
            navigationIcon = { TextButton(onClick = onBack) { Text("返回") } },
            actions = {
                TextButton(onClick = {
                    AuthManager.logout()
                    onLogout()
                }) { Text("登出") }
            },
        )
    }) { padding ->
        if (loading) {
            Box(Modifier.fillMaxSize().padding(padding)) { CircularProgressIndicator(Modifier.align(Alignment.Center)) }
        } else {
            LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp)) {
                item {
                    AuthManager.currentUser.value?.let { user ->
                        Text(user.name, style = MaterialTheme.typography.headlineSmall)
                        Text(user.email, style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(16.dp))
                    }
                    Text("我支持的方案", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                }
                if (pledges.isEmpty()) {
                    item { Text("尚未支持任何方案") }
                }
                items(pledges) { pledge ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text("方案 ID: ${pledge.proposalId.take(8)}...")
                            Text("預算上限: ${formatAmount(pledge.budgetCap)}")
                            Text("個人上限: ${formatAmount(pledge.personalCap)}")
                            pledge.actualAmount?.let { Text("實際支出: ${formatAmount(it)}") }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}
