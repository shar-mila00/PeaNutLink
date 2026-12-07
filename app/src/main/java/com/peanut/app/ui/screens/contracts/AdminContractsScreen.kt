package com.peanut.app.ui.screens.contracts

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.peanut.app.domain.models.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminContractsScreen(
    viewModel: AdminContractsViewModel = hiltViewModel()
) {
    val contracts by viewModel.contracts.collectAsState()
    val allFarmers by viewModel.selectedContractFarmers.collectAsState()
    val availableFarmers by viewModel.availableFarmers.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val successMessage by viewModel.successMessage.collectAsState()

    var showCreateDialog by remember { mutableStateOf(false) }
    var selectedContractForDetail by remember { mutableStateOf<ContractResponse?>(null) }
    var showInviteDialog by remember { mutableStateOf(false) }
    var showRenewDialogForCfId by remember { mutableStateOf<String?>(null) }
    var newEndDateInput by remember { mutableStateOf("2026-12-31") }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(errorMessage) {
        errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
    }

    LaunchedEffect(successMessage) {
        successMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showCreateDialog = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("New Contract") }
            )
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            if (isLoading && contracts.isEmpty()) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Text("Manage Contracts", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                    }

                    // Join requests & renewal requests section across all contracts
                    val joinRequests = allFarmers.filter { it.status == MembershipStatus.REQUESTED }
                    val renewalRequests = allFarmers.filter { it.renewalRequested }

                    if (joinRequests.isNotEmpty()) {
                        item {
                            Text("Pending Join Requests", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
                        }
                        items(joinRequests) { jr ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("Farmer: ${jr.farmer.name} (${jr.farmer.email})", style = MaterialTheme.typography.titleSmall)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                        OutlinedButton(onClick = { viewModel.respondJoinRequest(jr.contractFarmerId, MembershipStatus.DECLINED, jr.contractId) }) {
                                            Text("Decline")
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Button(onClick = { viewModel.respondJoinRequest(jr.contractFarmerId, MembershipStatus.ACCEPTED, jr.contractId) }) {
                                            Text("Accept")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (renewalRequests.isNotEmpty()) {
                        item {
                            Text("Pending Renewal Requests", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
                        }
                        items(renewalRequests) { rr ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("Farmer: ${rr.farmer.name}", style = MaterialTheme.typography.titleSmall)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Button(
                                        onClick = { showRenewDialogForCfId = rr.contractFarmerId },
                                        modifier = Modifier.align(Alignment.End)
                                    ) {
                                        Text("Approve Renewal")
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text("All Contracts", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    }

                    if (contracts.isEmpty()) {
                        item {
                            Text("No contracts created yet. Tap 'New Contract' to create one.", style = MaterialTheme.typography.bodyMedium)
                        }
                    } else {
                        items(contracts) { contract ->
                            Card(
                                modifier = Modifier.fillMaxWidth().clickable {
                                    selectedContractForDetail = contract
                                    viewModel.loadContractFarmers(contract.id)
                                }
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(contract.name, style = MaterialTheme.typography.titleMedium)
                                    Text("Description: ${contract.description}", style = MaterialTheme.typography.bodySmall)
                                    Text("Valid: ${contract.startDate} to ${contract.endDate}", style = MaterialTheme.typography.bodySmall)
                                    Text("Accepted Farmers: ${contract.acceptedFarmerCount}", style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }
        }

        // New Contract Dialog
        if (showCreateDialog) {
            var name by remember { mutableStateOf("") }
            var desc by remember { mutableStateOf("") }
            var start by remember { mutableStateOf("2026-01-01") }
            var end by remember { mutableStateOf("2026-12-31") }

            AlertDialog(
                onDismissRequest = { showCreateDialog = false },
                title = { Text("Create New Contract") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Contract Name") })
                        OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") })
                        OutlinedTextField(value = start, onValueChange = { start = it }, label = { Text("Start Date (YYYY-MM-DD)") })
                        OutlinedTextField(value = end, onValueChange = { end = it }, label = { Text("End Date (YYYY-MM-DD)") })
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        if (name.isNotBlank()) {
                            viewModel.createContract(name, desc, start, end)
                            showCreateDialog = false
                        }
                    }) {
                        Text("Create")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
                }
            )
        }

        // Contract Detail Dialog
        selectedContractForDetail?.let { contract ->
            AlertDialog(
                onDismissRequest = { selectedContractForDetail = null },
                title = { Text(contract.name) },
                text = {
                    Column(modifier = Modifier.height(350.dp)) {
                        Text("Farmers in Contract:", style = MaterialTheme.typography.titleSmall)
                        Spacer(modifier = Modifier.height(8.dp))
                        val contractFarmers = allFarmers.filter { it.contractId == contract.id }
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                            if (contractFarmers.isEmpty()) {
                                item { Text("No farmers assigned yet.") }
                            } else {
                                items(contractFarmers) { cf ->
                                    Card(modifier = Modifier.fillMaxWidth()) {
                                        Column(modifier = Modifier.padding(8.dp)) {
                                            Text("${cf.farmer.name} (${cf.status})", style = MaterialTheme.typography.bodyMedium)
                                            Text("Email: ${cf.farmer.email}", style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = {
                                viewModel.loadAvailableFarmers(contract.id)
                                showInviteDialog = true
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Invite More Farmers")
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { selectedContractForDetail = null }) { Text("Close") }
                }
            )
        }

        // Invite Farmers Dialog
        if (showInviteDialog && selectedContractForDetail != null) {
            val contract = selectedContractForDetail!!
            val selectedFarmersToInvite = remember { mutableStateListOf<String>() }

            AlertDialog(
                onDismissRequest = { showInviteDialog = false },
                title = { Text("Invite Farmers") },
                text = {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.height(300.dp)) {
                        if (availableFarmers.isEmpty()) {
                            item { Text("No available farmers to invite.") }
                        } else {
                            items(availableFarmers) { farmer ->
                                val isSelected = selectedFarmersToInvite.contains(farmer.id)
                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        if (isSelected) selectedFarmersToInvite.remove(farmer.id)
                                        else selectedFarmersToInvite.add(farmer.id)
                                    }.padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(checked = isSelected, onCheckedChange = { checked ->
                                        if (checked) selectedFarmersToInvite.add(farmer.id)
                                        else selectedFarmersToInvite.remove(farmer.id)
                                    })
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(farmer.name, style = MaterialTheme.typography.bodyMedium)
                                        Text(farmer.email, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        if (selectedFarmersToInvite.isNotEmpty()) {
                            viewModel.inviteFarmers(contract.id, selectedFarmersToInvite.toList())
                            showInviteDialog = false
                        }
                    }) {
                        Text("Send Invitations")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showInviteDialog = false }) { Text("Cancel") }
                }
            )
        }

        // Approve Renewal Dialog
        showRenewDialogForCfId?.let { cfId ->
            val targetCf = allFarmers.find { it.contractFarmerId == cfId }
            AlertDialog(
                onDismissRequest = { showRenewDialogForCfId = null },
                title = { Text("Approve Renewal") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Set new end date for contract farmer ${targetCf?.farmer?.name ?: ""}:")
                        OutlinedTextField(
                            value = newEndDateInput,
                            onValueChange = { newEndDateInput = it },
                            label = { Text("New End Date (YYYY-MM-DD)") }
                        )
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        if (targetCf != null) {
                            viewModel.approveRenewal(cfId, newEndDateInput, targetCf.contractId)
                            showRenewDialogForCfId = null
                        }
                    }) {
                        Text("Confirm Renewal")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showRenewDialogForCfId = null }) { Text("Cancel") }
                }
            )
        }
    }
}
