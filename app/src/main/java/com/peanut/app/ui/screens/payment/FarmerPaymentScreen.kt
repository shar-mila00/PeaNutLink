package com.peanut.app.ui.screens.payment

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
import com.peanut.app.domain.models.PaymentResponse
import com.peanut.app.domain.models.PaymentStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FarmerPaymentScreen(
    viewModel: FarmerPaymentViewModel = hiltViewModel()
) {
    val payments by viewModel.payments.collectAsState()
    val moneyRequests by viewModel.moneyRequests.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val successMessage by viewModel.successMessage.collectAsState()

    var showRequestDialog by remember { mutableStateOf(false) }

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
                onClick = { showRequestDialog = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Request Money") }
            )
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            if (isLoading && payments.isEmpty()) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Text("My Payments", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                    }

                    if (payments.isEmpty()) {
                        item { Text("No payments received yet.", style = MaterialTheme.typography.bodyMedium) }
                    } else {
                        items(payments) { p ->
                            PaymentCard(p)
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("My Money Requests", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
                    }

                    if (moneyRequests.isEmpty()) {
                        item { Text("No money requests submitted.", style = MaterialTheme.typography.bodyMedium) }
                    } else {
                        items(moneyRequests) { mr ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("Purpose: ${mr.purpose} ($${mr.amount})", style = MaterialTheme.typography.titleSmall)
                                        Badge { Text(mr.status.name, modifier = Modifier.padding(4.dp)) }
                                    }
                                    Text("Requested on: ${mr.createdAt}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showRequestDialog) {
            var purpose by remember { mutableStateOf("CHEMICAL") }
            var amount by remember { mutableStateOf("") }
            var purposeMenuExpanded by remember { mutableStateOf(false) }

            AlertDialog(
                onDismissRequest = { showRequestDialog = false },
                title = { Text("Request Money") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ExposedDropdownMenuBox(
                            expanded = purposeMenuExpanded,
                            onExpandedChange = { purposeMenuExpanded = !purposeMenuExpanded }
                        ) {
                            OutlinedTextField(
                                value = purpose,
                                onValueChange = {},
                                readOnly = true,
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = purposeMenuExpanded) },
                                modifier = Modifier.fillMaxWidth().menuAnchor()
                            )
                            ExposedDropdownMenu(
                                expanded = purposeMenuExpanded,
                                onDismissRequest = { purposeMenuExpanded = false }
                            ) {
                                listOf("CHEMICAL", "WATER").forEach { p ->
                                    DropdownMenuItem(
                                        text = { Text(p) },
                                        onClick = { purpose = p; purposeMenuExpanded = false }
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = amount,
                            onValueChange = { amount = it },
                            label = { Text("Amount ($)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        val amtVal = amount.toDoubleOrNull() ?: 0.0
                        if (amtVal > 0) {
                            viewModel.requestMoney(purpose, amtVal)
                            showRequestDialog = false
                        }
                    }) {
                        Text("Submit Request")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showRequestDialog = false }) { Text("Cancel") }
                }
            )
        }
    }
}

@Composable
fun PaymentCard(p: PaymentResponse) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Amount: $${p.amount}", style = MaterialTheme.typography.titleMedium)
                val statusText = if (p.status == PaymentStatus.PAID) "Received" else p.status.name
                val badgeColor = if (p.status == PaymentStatus.PAID) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
                Badge(containerColor = badgeColor) {
                    Text(statusText, modifier = Modifier.padding(4.dp))
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text("Note: ${p.note}", style = MaterialTheme.typography.bodyMedium)
            Text("Date: ${p.createdAt}", style = MaterialTheme.typography.bodySmall)
        }
    }
}
