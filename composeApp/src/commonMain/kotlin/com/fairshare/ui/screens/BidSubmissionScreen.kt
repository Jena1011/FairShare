package com.fairshare.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.fairshare.data.ApiClient
import com.fairshare.shared.model.ContractorDto
import com.fairshare.shared.model.ContractorType
import com.fairshare.shared.model.CreateBidRequest
import com.fairshare.shared.model.ProposalDto
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BidSubmissionScreen(
    proposalId: String,
    onBack: () -> Unit,
    onSuccess: () -> Unit,
) {
    var proposal by remember { mutableStateOf<ProposalDto?>(null) }
    var contractors by remember { mutableStateOf<List<ContractorDto>>(emptyList()) }
    var selectedContractor by remember { mutableStateOf<ContractorDto?>(null) }
    var description by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var submitting by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var dropdownExpanded by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(proposalId) {
        try {
            proposal = ApiClient.getProposal(proposalId)
            contractors = ApiClient.getMyContractors()
        } catch (_: Exception) {}
        loading = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("提交投標") },
                navigationIcon = { TextButton(onClick = onBack) { Text("返回") } },
            )
        },
    ) { padding ->
        if (loading) {
            Box(Modifier.fillMaxSize().padding(padding)) {
                CircularProgressIndicator(Modifier.align(Alignment.Center))
            }
        } else if (contractors.isEmpty()) {
            Column(
                Modifier.fillMaxSize().padding(padding).padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text("尚未登記接案身份", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Text("請先至個人檔案登記接案身份後再投標")
            }
        } else {
            Column(
                Modifier.fillMaxSize().padding(padding).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                proposal?.totalRaised?.let { raised ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text("募資金額: ${formatAmount(raised)}", style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }

                // Contractor selector
                Text("選擇接案身份", style = MaterialTheme.typography.labelLarge)
                ExposedDropdownMenuBox(
                    expanded = dropdownExpanded,
                    onExpandedChange = { dropdownExpanded = it },
                ) {
                    OutlinedTextField(
                        value = selectedContractor?.let {
                            val typeLabel = if (it.type == ContractorType.INDIVIDUAL) "個人" else "團隊"
                            "${it.displayName} ($typeLabel)"
                        } ?: "",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("接案身份") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
                    )
                    ExposedDropdownMenu(
                        expanded = dropdownExpanded,
                        onDismissRequest = { dropdownExpanded = false },
                    ) {
                        contractors.forEach { contractor ->
                            val typeLabel = if (contractor.type == ContractorType.INDIVIDUAL) "個人" else "團隊"
                            DropdownMenuItem(
                                text = { Text("${contractor.displayName} ($typeLabel)") },
                                onClick = {
                                    selectedContractor = contractor
                                    dropdownExpanded = false
                                },
                            )
                        }
                    }
                }

                // Description
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("投標說明") },
                    minLines = 3,
                    maxLines = 5,
                    enabled = !submitting,
                    modifier = Modifier.fillMaxWidth(),
                )

                // Amount
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { c -> c.isDigit() } },
                    label = { Text("投標金額 (分)") },
                    singleLine = true,
                    enabled = !submitting,
                    modifier = Modifier.fillMaxWidth(),
                )

                if (error != null) {
                    Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }

                Button(
                    onClick = {
                        submitting = true
                        error = null
                        scope.launch {
                            try {
                                ApiClient.createBid(
                                    proposalId,
                                    CreateBidRequest(
                                        contractorId = selectedContractor!!.id,
                                        amount = amountText.toLong(),
                                        description = description,
                                    ),
                                )
                                onSuccess()
                            } catch (e: Exception) {
                                error = e.message ?: "提交失敗"
                            }
                            submitting = false
                        }
                    },
                    enabled = selectedContractor != null && description.isNotBlank() && amountText.isNotBlank() && !submitting,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (submitting) {
                        CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Text("提交投標")
                    }
                }
            }
        }
    }
}
