package com.peanut.app.ui.screens.transport

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Map
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.peanut.app.domain.models.*

@Composable
fun AdminTransportScreen(
    viewModel: AdminTransportViewModel = hiltViewModel()
) {
    val requests by viewModel.requests.collectAsState()
    val drivers by viewModel.drivers.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val successMessage by viewModel.successMessage.collectAsState()

    var selectedFilter by remember { mutableStateOf<String?>(null) }
    var approvingRequestId by remember { mutableStateOf<String?>(null) }
    var selectedDriverId by remember { mutableStateOf<String?>(null) }

    val context = LocalContext.current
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
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            if (isLoading && requests.isEmpty()) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Text("Factory Transport Management", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                    }

                    // Status filter chips
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(selected = selectedFilter == null, onClick = { selectedFilter = null; viewModel.loadData(null) }, label = { Text("All") })
                            FilterChip(selected = selectedFilter == "PENDING", onClick = { selectedFilter = "PENDING"; viewModel.loadData("PENDING") }, label = { Text("Pending") })
                            FilterChip(selected = selectedFilter == "APPROVED", onClick = { selectedFilter = "APPROVED"; viewModel.loadData("APPROVED") }, label = { Text("Approved") })
                            FilterChip(selected = selectedFilter == "INCOMING", onClick = { selectedFilter = "INCOMING"; viewModel.loadData("INCOMING") }, label = { Text("Incoming") })
                            FilterChip(selected = selectedFilter == "COMPLETED", onClick = { selectedFilter = "COMPLETED"; viewModel.loadData("COMPLETED") }, label = { Text("Completed") })
                        }
                    }

                    if (requests.isEmpty()) {
                        item {
                            Text("No transport requests found.", style = MaterialTheme.typography.bodyMedium)
                        }
                    } else {
                        items(requests) { req ->
                            AdminTransportCard(
                                req = req,
                                onApproveClick = { approvingRequestId = req.id },
                                onRejectClick = { viewModel.reject(req.id) }
                            )
                        }
                    }
                }
            }
        }

        // Driver Picker Dialog
        approvingRequestId?.let { reqId ->
            AlertDialog(
                onDismissRequest = { approvingRequestId = null },
                title = { Text("Assign Driver & Approve") },
                text = {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.height(250.dp)) {
                        if (drivers.isEmpty()) {
                            item { Text("No available drivers registered.") }
                        } else {
                            items(drivers) { driver ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = selectedDriverId == driver.id,
                                        onClick = { selectedDriverId = driver.id }
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(driver.name, style = MaterialTheme.typography.bodyMedium)
                                        Text(driver.phone, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        if (selectedDriverId != null) {
                            viewModel.approve(reqId, selectedDriverId!!)
                            approvingRequestId = null
                            selectedDriverId = null
                        }
                    }) {
                        Text("Approve")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { approvingRequestId = null }) { Text("Cancel") }
                }
            )
        }
    }
}

@Composable
fun AdminTransportCard(req: TransportResponse, onApproveClick: () -> Unit, onRejectClick: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Requester: ${req.requestedByName} (${req.requestedByRole})", style = MaterialTheme.typography.titleMedium)
                Badge { Text(req.status.name, modifier = Modifier.padding(4.dp)) }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text("Field: ${req.fieldName}", style = MaterialTheme.typography.bodyMedium)
            Text("Load Info: ${req.loadInfo}", style = MaterialTheme.typography.bodyMedium)
            if (!req.driverName.isNullOrBlank()) {
                Text("Assigned Driver: ${req.driverName}", style = MaterialTheme.typography.bodySmall)
            }
            Text("Created: ${req.createdAt}", style = MaterialTheme.typography.bodySmall)

            if (req.status == TransportStatus.PENDING) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    OutlinedButton(onClick = onRejectClick, colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
                        Text("Reject")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(onClick = onApproveClick) {
                        Text("Approve & Assign")
                    }
                }
            }
        }
    }
}
