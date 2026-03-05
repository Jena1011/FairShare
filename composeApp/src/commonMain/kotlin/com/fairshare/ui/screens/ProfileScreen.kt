package com.fairshare.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fairshare.data.ApiClient
import com.fairshare.data.AuthManager
import com.fairshare.shared.model.ContractorDto
import com.fairshare.shared.model.ContractorType
import com.fairshare.shared.model.IssueDto
import com.fairshare.shared.model.PledgeDto
import com.fairshare.shared.model.ProposalDto
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(onBack: () -> Unit, onLogout: () -> Unit = {}, onContractorRegistration: () -> Unit = {}) {
    var issues by remember { mutableStateOf<List<IssueDto>>(emptyList()) }
    var proposals by remember { mutableStateOf<List<ProposalDto>>(emptyList()) }
    var pledges by remember { mutableStateOf<List<PledgeDto>>(emptyList()) }
    var contractors by remember { mutableStateOf<List<ContractorDto>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        val issuesDeferred = async { try { ApiClient.getMyIssues() } catch (_: Exception) { emptyList() } }
        val proposalsDeferred = async { try { ApiClient.getMyProposals() } catch (_: Exception) { emptyList() } }
        val pledgesDeferred = async { try { ApiClient.getMyPledges() } catch (_: Exception) { emptyList() } }
        val contractorsDeferred = async { try { ApiClient.getMyContractors() } catch (_: Exception) { emptyList() } }
        awaitAll(issuesDeferred, proposalsDeferred, pledgesDeferred, contractorsDeferred)
        issues = issuesDeferred.await()
        proposals = proposalsDeferred.await()
        pledges = pledgesDeferred.await()
        contractors = contractorsDeferred.await()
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
                // User info
                item {
                    AuthManager.currentUser.value?.let { user ->
                        Text(user.name, style = MaterialTheme.typography.headlineSmall)
                        Text(user.email, style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(12.dp))
                        HorizontalDivider()
                        Spacer(Modifier.height(16.dp))
                    }
                }

                // My Issues section
                item {
                    Text("我提的議題", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                }
                if (issues.isEmpty()) {
                    item { Text("尚未建立任何議題", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
                items(issues) { issue ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text(issue.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                            if (issue.tags.isNotEmpty()) {
                                Text("標籤: ${issue.tags.joinToString(", ")}", style = MaterialTheme.typography.bodyMedium)
                            }
                            Text("提案數: ${issue.proposalCount}", style = MaterialTheme.typography.bodyMedium)
                            Text("建立時間: ${issue.createdAt.take(10)}", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }

                // My Proposals section
                item {
                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider()
                    Spacer(Modifier.height(16.dp))
                    Text("我提的解決方案", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                }
                if (proposals.isEmpty()) {
                    item { Text("尚未建立任何解決方案", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
                items(proposals) { proposal ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text(proposal.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                            Text("狀態: ${proposal.status}", style = MaterialTheme.typography.bodyMedium)
                            Text("支持人數: ${proposal.supporterCount}", style = MaterialTheme.typography.bodyMedium)
                            Text("建立時間: ${proposal.createdAt.take(10)}", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }

                // My Pledges section
                item {
                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider()
                    Spacer(Modifier.height(16.dp))
                    Text("我支持的方案", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                }
                if (pledges.isEmpty()) {
                    item { Text("尚未支持任何方案", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
                items(pledges) { pledge ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text(
                                pledge.proposalTitle ?: "方案 ${pledge.proposalId.take(8)}...",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text("預算上限: ${formatAmount(pledge.budgetCap)}")
                            Text("個人上限: ${formatAmount(pledge.personalCap)}")
                            pledge.actualAmount?.let { Text("實際支出: ${formatAmount(it)}") }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }

                // My Contractors section
                item {
                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider()
                    Spacer(Modifier.height(16.dp))
                    Text("我的接案身份", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                }
                if (contractors.isEmpty()) {
                    item { Text("尚未登記接案身份", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
                items(contractors) { contractor ->
                    val typeLabel = when (contractor.type) {
                        ContractorType.INDIVIDUAL -> "個人"
                        ContractorType.TEAM -> "團隊"
                    }
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(contractor.displayName, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                                AssistChip(onClick = {}, label = { Text(typeLabel) })
                            }
                            if (contractor.description.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(contractor.description, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                item {
                    Spacer(Modifier.height(4.dp))
                    OutlinedButton(
                        onClick = onContractorRegistration,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("登記接案身份")
                    }
                }
            }
        }
    }
}
