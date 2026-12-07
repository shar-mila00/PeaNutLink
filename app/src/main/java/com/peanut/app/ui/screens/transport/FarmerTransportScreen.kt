package com.peanut.app.ui.screens.transport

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
import com.peanut.app.domain.models.TransportResponse
import com.peanut.app.domain.models.TransportStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FarmerTransportScreen(
    viewModel: FarmerTransportViewModel = hiltViewModel()
) {
    val requests by viewModel.requests.collectAsState()
    val fields by viewModel.fields.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val successMessage by viewModel.successMessage.collectAsState()

    var showAddDialog by remember { mutableStateOf(false) }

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
                onClick = { showAddDialog = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("New Transport Request") }
            )
        }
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
                        Text("My Transport Requests", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                    }

                    if (requests.isEmpty()) {
                        item {
                            Text("No transport requests submitted yet.", style = MaterialTheme.typography.bodyMedium)
                        }
                    } else {
                        items(requests) { req ->
                            TransportCard(req)
                        }
                    }
                }
            }
        }

        if (showAddDialog) {
            var loadInfo by remember { mutableStateOf("") }
            var selectedFieldId by remember { mutableStateOf(fields.firstOrNull()?.id ?: "") }
            var fieldMenuExpanded by remember { mutableStateOf(false) }
            val selectedFieldName = fields.find { it.id == selectedFieldId }?.name ?: "Select Field"

            AlertDialog(
                onDismissRequest = { showAddDialog = false },
                title = { Text("New Transport Request") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ExposedDropdownMenuBox(
                            expanded = fieldMenuExpanded,
                            onExpandedChange = { fieldMenuExpanded = !fieldMenuExpanded }
                        ) {
                            OutlinedTextField(
                                value = selectedFieldName,
                                onValueChange = {},
                                readOnly = true,
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = fieldMenuExpanded) },
                                modifier = Modifier.fillMaxWidth().menuAnchor()
                            )
                            ExposedDropdownMenu(
                                expanded = fieldMenuExpanded,
                                onDismissRequest = { fieldMenuExpanded = false }
                            ) {
                                fields.forEach { f ->
                                    DropdownMenuItem(
                                        text = { Text(f.name) },
                                        onClick = {
                                            selectedFieldId = f.id
                                            fieldMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = loadInfo,
                            onValueChange = { loadInfo = it },
                            label = { Text("Load Info (e.g. 10 tons)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        if (loadInfo.isNotBlank() && selectedFieldId.isNotBlank()) {
                            viewModel.createRequest(selectedFieldId, loadInfo)
                            showAddDialog = false
                        }
                    }) {
                        Text("Submit Request")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showAddDialog = false }) { Text("Cancel") }
                }
            )
        }
    }
}

@Composable
fun TransportCard(req: TransportResponse) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Field: ${req.fieldName}", style = MaterialTheme.typography.titleMedium)
                val badgeColor = when (req.status) {
                    TransportStatus.PENDING -> MaterialTheme.colorScheme.tertiary
                    TransportStatus.APPROVED -> MaterialTheme.colorScheme.primary
                    TransportStatus.REJECTED -> MaterialTheme.colorScheme.error
                    TransportStatus.INCOMING -> MaterialTheme.colorScheme.secondary
                    TransportStatus.COMPLETED -> MaterialTheme.colorScheme.outline
                }
                Badge(containerColor = badgeColor) {
                    Text(req.status.name, modifier = Modifier.padding(4.dp))
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text("Load: ${req.loadInfo}", style = MaterialTheme.typography.bodyMedium)
            if (!req.driverName.isNullOrBlank()) {
                Text("Driver: ${req.driverName}", style = MaterialTheme.typography.bodySmall)
            }
            Text("Created: ${req.createdAt}", style = MaterialTheme.typography.bodySmall)
        }
    }
}
