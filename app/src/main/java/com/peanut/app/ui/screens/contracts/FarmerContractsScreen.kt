package com.peanut.app.ui.screens.contracts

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
fun FarmerContractsScreen(
    viewModel: FarmerContractsViewModel = hiltViewModel()
) {
    val contracts by viewModel.contracts.collectAsState()
    val availableContracts by viewModel.availableContracts.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val successMessage by viewModel.successMessage.collectAsState()

    var showFindDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.loadData()
    }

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
                onClick = { showFindDialog = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Find New Contract") }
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
                    val invitations = contracts.filter { it.membershipStatus == MembershipStatus.INVITED }
                    val activeOrJoined = contracts.filter { it.membershipStatus != MembershipStatus.INVITED }

                    if (invitations.isNotEmpty()) {
                        item {
                            Text("Pending Invitations", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        items(invitations) { inv ->
                            InvitationCard(inv, onRespond = { cfId, status -> viewModel.respond(cfId, status) })
                        }
                    }

                    item {
                        Text("My Contracts", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    }

                    if (activeOrJoined.isEmpty()) {
                        item {
                            Text("No active contracts yet. Tap 'Find New Contract' to join one.", style = MaterialTheme.typography.bodyMedium)
                        }
                    } else {
                        items(activeOrJoined) { contract ->
                            ContractCard(
                                contract = contract,
                                onRequestRenewal = { viewModel.requestRenewal(contract.contractFarmerId) }
                            )
                        }
                    }
                }
            }
        }

        if (showFindDialog) {
            AlertDialog(
                onDismissRequest = { showFindDialog = false },
                title = { Text("Available Contracts") },
                text = {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.height(300.dp)) {
                        if (availableContracts.isEmpty()) {
                            item { Text("No available contracts found.") }
                        } else {
                            items(availableContracts) { ac ->
                                Card(modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(ac.name, style = MaterialTheme.typography.titleSmall)
                                        Text("Factory: ${ac.adminName}", style = MaterialTheme.typography.bodySmall)
                                        Text("Ends: ${ac.endDate}", style = MaterialTheme.typography.bodySmall)
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Button(
                                            onClick = {
                                                viewModel.requestJoin(ac.id)
                                                showFindDialog = false
                                            },
                                            modifier = Modifier.align(Alignment.End)
                                        ) {
                                            Text("Request to Join")
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showFindDialog = false }) {
                        Text("Close")
                    }
                }
            )
        }
    }
}

@Composable
fun InvitationCard(contract: FarmerContractResponse, onRespond: (String, MembershipStatus) -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(contract.name, style = MaterialTheme.typography.titleMedium)
            Text("From Factory: ${contract.factoryName}", style = MaterialTheme.typography.bodyMedium)
            Text("Dates: ${contract.startDate} to ${contract.endDate}", style = MaterialTheme.typography.bodySmall)
            Spacer(modifier = Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                OutlinedButton(onClick = { onRespond(contract.contractFarmerId, MembershipStatus.DECLINED) }) {
                    Text("Decline")
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(onClick = { onRespond(contract.contractFarmerId, MembershipStatus.ACCEPTED) }) {
                    Text("Accept")
                }
            }
        }
    }
}

@Composable
fun ContractCard(contract: FarmerContractResponse, onRequestRenewal: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(contract.name, style = MaterialTheme.typography.titleMedium)
                if (contract.expiringSoon) {
                    Badge(containerColor = MaterialTheme.colorScheme.error) {
                        Text("Expiring soon", modifier = Modifier.padding(4.dp))
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text("Factory: ${contract.factoryName}", style = MaterialTheme.typography.bodyMedium)
            Text("Description: ${contract.description}", style = MaterialTheme.typography.bodySmall)
            Text("Valid: ${contract.startDate} - ${contract.endDate}", style = MaterialTheme.typography.bodySmall)
            Text("Status: ${contract.status} (${contract.membershipStatus})", style = MaterialTheme.typography.bodySmall)

            if (contract.membershipStatus == MembershipStatus.ACCEPTED) {
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onRequestRenewal,
                    enabled = contract.expiringSoon && !contract.renewalRequested,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text(if (contract.renewalRequested) "Renewal Requested" else "Request Renewal")
                }
            }
        }
    }
}
