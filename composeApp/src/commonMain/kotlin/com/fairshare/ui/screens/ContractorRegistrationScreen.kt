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
import com.fairshare.shared.model.ContractorDto
import com.fairshare.shared.model.ContractorType
import com.fairshare.shared.model.CreateContractorRequest
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContractorRegistrationScreen(onBack: () -> Unit) {
    var contractors by remember { mutableStateOf<List<ContractorDto>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var displayName by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(ContractorType.INDIVIDUAL) }
    var submitting by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun reload() {
        scope.launch {
            try { contractors = ApiClient.getMyContractors() } catch (_: Exception) {}
        }
    }

    LaunchedEffect(Unit) {
        try { contractors = ApiClient.getMyContractors() } catch (_: Exception) {}
        loading = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("接案身份管理") },
                navigationIcon = { TextButton(onClick = onBack) { Text("返回") } },
            )
        },
    ) { padding ->
        if (loading) {
            Box(Modifier.fillMaxSize().padding(padding)) {
                CircularProgressIndicator(Modifier.align(Alignment.Center))
            }
        } else {
            LazyColumn(
                Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Existing contractors
                if (contractors.isNotEmpty()) {
                    item {
                        Text("我的接案身份", style = MaterialTheme.typography.titleMedium)
                    }
                    items(contractors) { contractor ->
                        ContractorCard(contractor)
                    }
                    item { Spacer(Modifier.height(8.dp)) }
                }

                // Registration form
                item {
                    Text("登記新身份", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                }
                item {
                    Text("類型", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = type == ContractorType.INDIVIDUAL,
                                onClick = { type = ContractorType.INDIVIDUAL },
                                enabled = !submitting,
                            )
                            Text("個人")
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = type == ContractorType.TEAM,
                                onClick = { type = ContractorType.TEAM },
                                enabled = !submitting,
                            )
                            Text("團隊")
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = { Text("名稱") },
                        singleLine = true,
                        enabled = !submitting,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                item {
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("簡介") },
                        minLines = 3,
                        maxLines = 5,
                        enabled = !submitting,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (error != null) {
                    item {
                        Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
                item {
                    Button(
                        onClick = {
                            submitting = true
                            error = null
                            scope.launch {
                                try {
                                    ApiClient.createContractor(
                                        CreateContractorRequest(
                                            displayName = displayName,
                                            type = type,
                                            description = description,
                                        )
                                    )
                                    displayName = ""
                                    description = ""
                                    type = ContractorType.INDIVIDUAL
                                    reload()
                                } catch (e: Exception) {
                                    error = e.message ?: "建立失敗"
                                }
                                submitting = false
                            }
                        },
                        enabled = displayName.isNotBlank() && !submitting,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (submitting) {
                            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Text("登記")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContractorCard(contractor: ContractorDto) {
    val typeLabel = when (contractor.type) {
        ContractorType.INDIVIDUAL -> "個人"
        ContractorType.TEAM -> "團隊"
    }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(contractor.displayName, style = MaterialTheme.typography.titleSmall)
                AssistChip(onClick = {}, label = { Text(typeLabel) })
            }
            if (contractor.description.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(contractor.description, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
