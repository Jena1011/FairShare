package com.fairshare.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.fairshare.data.ApiClient
import com.fairshare.shared.model.CreatePledgeRequest
import kotlinx.coroutines.launch

@Composable
fun PledgeScreen(proposalId: String, onBack: () -> Unit, onSuccess: () -> Unit) {
    var budgetCapText by remember { mutableStateOf("") }
    var personalCapText by remember { mutableStateOf("") }
    var submitting by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    Scaffold(topBar = {
        TopAppBar(title = { Text("設定出資") },
            navigationIcon = { TextButton(onClick = onBack) { Text("返回") } })
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            Text("我認為這個方案的合理總預算 (NT$)", style = MaterialTheme.typography.labelLarge)
            OutlinedTextField(value = budgetCapText, onValueChange = { budgetCapText = it },
                modifier = Modifier.fillMaxWidth(), placeholder = { Text("例: 500000") })
            Spacer(Modifier.height(16.dp))
            Text("我個人最多願意出 (NT$)", style = MaterialTheme.typography.labelLarge)
            OutlinedTextField(value = personalCapText, onValueChange = { personalCapText = it },
                modifier = Modifier.fillMaxWidth(), placeholder = { Text("例: 10000") })
            Spacer(Modifier.height(24.dp))
            error?.let { Text(it, color = MaterialTheme.colorScheme.error); Spacer(Modifier.height(8.dp)) }
            Button(onClick = {
                val budgetCap = budgetCapText.toLongOrNull()?.times(100)
                val personalCap = personalCapText.toLongOrNull()?.times(100)
                if (budgetCap == null || personalCap == null || budgetCap <= 0 || personalCap <= 0) {
                    error = "請輸入有效金額"; return@Button
                }
                if (personalCap > budgetCap) { error = "個人上限不能超過總預算"; return@Button }
                submitting = true; error = null
                scope.launch {
                    try {
                        ApiClient.createPledge(proposalId, CreatePledgeRequest(budgetCap, personalCap))
                        onSuccess()
                    } catch (e: Exception) { error = "提交失敗: ${e.message}"; submitting = false }
                }
            }, modifier = Modifier.fillMaxWidth(), enabled = !submitting) {
                Text(if (submitting) "提交中..." else "確認出資")
            }
        }
    }
}
