package com.peanut.app.ui.screens.payment

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.peanut.app.domain.models.*
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPaymentsScreen(
    viewModel: AdminPaymentsViewModel = hiltViewModel()
) {
    val payments by viewModel.payments.collectAsState()
    val moneyRequests by viewModel.moneyRequests.collectAsState()
    val farmers by viewModel.farmers.collectAsState()
    val staffList by viewModel.staffList.collectAsState()
    val drivers by viewModel.drivers.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val successMessage by viewModel.successMessage.collectAsState()

    var showCreatePaymentDialog by remember { mutableStateOf(false) }
    var ratingTargetUserId by remember { mutableStateOf<String?>(null) }
    var ratingStars by remember { mutableIntStateOf(5) }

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
                onClick = { showCreatePaymentDialog = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Create Payment") }
            )
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            if (isLoading && payments.isEmpty()) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        Text("Factory Payments & Money Requests", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                    }

                    // Money Requests Section
                    if (moneyRequests.isNotEmpty()) {
                        item {
                            Text("Pending Money Requests", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
                        }
                        items(moneyRequests) { mr ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text("Farmer: ${mr.farmerName}", style = MaterialTheme.typography.titleSmall)
                                    Text("Purpose: ${mr.purpose} | Amount: $${mr.amount}", style = MaterialTheme.typography.bodyMedium)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                        OutlinedButton(onClick = { viewModel.updateMoneyRequest(mr.id, MoneyRequestStatus.REJECTED) }) {
                                            Text("Reject")
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Button(onClick = { viewModel.updateMoneyRequest(mr.id, MoneyRequestStatus.APPROVED) }) {
                                            Text("Approve")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Recipients Rating & Quick Payment Sections
                    item {
                        Text("Farmers, Staff & Drivers Directory (Tap ⭐ to Rate)", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    }

                    item {
                        Text("Farmers (${farmers.size})", style = MaterialTheme.typography.titleSmall)
                    }
                    items(farmers) { f ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(12.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text(f.name, style = MaterialTheme.typography.bodyLarge)
                                    Text("Rating: ${String.format(Locale.US, "%.1f", f.ratingAverage)} ⭐ (${f.ratingCount})", style = MaterialTheme.typography.bodySmall)
                                }
                                IconButton(onClick = { ratingTargetUserId = f.id }) {
                                    Icon(imageVector = Icons.Default.Star, contentDescription = "Rate", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }

                    item {
                        Text("Staff (${staffList.size})", style = MaterialTheme.typography.titleSmall)
                    }
                    items(staffList) { st ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(12.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text(st.staff.name, style = MaterialTheme.typography.bodyLarge)
                                    Text("Rating: ${String.format(Locale.US, "%.1f", st.staff.ratingAverage)} ⭐", style = MaterialTheme.typography.bodySmall)
                                }
                                IconButton(onClick = { ratingTargetUserId = st.staff.id }) {
                                    Icon(imageVector = Icons.Default.Star, contentDescription = "Rate", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }

                    item {
                        Text("Drivers (${drivers.size})", style = MaterialTheme.typography.titleSmall)
                    }
                    items(drivers) { d ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(12.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text(d.name, style = MaterialTheme.typography.bodyLarge)
                                    Text("Rating: ${String.format(Locale.US, "%.1f", d.ratingAverage)} ⭐", style = MaterialTheme.typography.bodySmall)
                                }
                                IconButton(onClick = { ratingTargetUserId = d.id }) {
                                    Icon(imageVector = Icons.Default.Star, contentDescription = "Rate", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }

                    item {
                        Text("All Payments History", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    }

                    if (payments.isEmpty()) {
                        item { Text("No payments created yet.", style = MaterialTheme.typography.bodyMedium) }
                    } else {
                        items(payments) { p ->
                            AdminPaymentCard(p, onUpdateStatus = { id, status -> viewModel.updatePaymentStatus(id, status) })
                        }
                    }
                }
            }
        }

        // Create Payment Dialog
        if (showCreatePaymentDialog) {
            var recipientId by remember { mutableStateOf("") }
            var amount by remember { mutableStateOf("") }
            var note by remember { mutableStateOf("") }
            var recipientMenuExpanded by remember { mutableStateOf(false) }

            val allRecipients = remember(farmers, staffList, drivers) {
                farmers + staffList.map { it.staff } + drivers
            }
            val recipientName = allRecipients.find { it.id == recipientId }?.name ?: "Select Recipient"

            AlertDialog(
                onDismissRequest = { showCreatePaymentDialog = false },
                title = { Text("Create Payment") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.height(300.dp)) {
                        ExposedDropdownMenuBox(
                            expanded = recipientMenuExpanded,
                            onExpandedChange = { recipientMenuExpanded = !recipientMenuExpanded }
                        ) {
                            OutlinedTextField(
                                value = recipientName,
                                onValueChange = {},
                                readOnly = true,
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = recipientMenuExpanded) },
                                modifier = Modifier.fillMaxWidth().menuAnchor()
                            )
                            ExposedDropdownMenu(
                                expanded = recipientMenuExpanded,
                                onDismissRequest = { recipientMenuExpanded = false }
                            ) {
                                allRecipients.forEach { r ->
                                    DropdownMenuItem(
                                        text = { Text("${r.name} (${r.role})") },
                                        onClick = {
                                            recipientId = r.id
                                            recipientMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text("Amount ($)") })
                        OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Note") })
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        val amtVal = amount.toDoubleOrNull() ?: 0.0
                        if (recipientId.isNotBlank() && amtVal > 0) {
                            viewModel.createPayment(recipientId, amtVal, note)
                            showCreatePaymentDialog = false
                        }
                    }) {
                        Text("Create")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showCreatePaymentDialog = false }) { Text("Cancel") }
                }
            )
        }

        // Rating Dialog
        ratingTargetUserId?.let { targetId ->
            AlertDialog(
                onDismissRequest = { ratingTargetUserId = null },
                title = { Text("Rate User") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Select rating (1 to 5 stars):")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            (1..5).forEach { star ->
                                Button(
                                    onClick = { ratingStars = star },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (ratingStars == star) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                ) {
                                    Text("$star ⭐")
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        viewModel.rateUser(targetId, ratingStars)
                        ratingTargetUserId = null
                    }) {
                        Text("Submit Rating")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { ratingTargetUserId = null }) { Text("Cancel") }
                }
            )
        }
    }
}

@Composable
fun AdminPaymentCard(p: PaymentResponse, onUpdateStatus: (String, PaymentStatus) -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("To: ${p.recipientName} (${p.recipientRole})", style = MaterialTheme.typography.titleMedium)
                Badge { Text(p.status.name, modifier = Modifier.padding(4.dp)) }
            }
            Text("Amount: $${p.amount} | Note: ${p.note}", style = MaterialTheme.typography.bodyMedium)
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                if (p.status == PaymentStatus.PENDING) {
                    OutlinedButton(onClick = { onUpdateStatus(p.id, PaymentStatus.REJECTED) }) { Text("Reject") }
                    Spacer(modifier = Modifier.width(4.dp))
                    Button(onClick = { onUpdateStatus(p.id, PaymentStatus.APPROVED) }) { Text("Approve") }
                } else if (p.status == PaymentStatus.APPROVED) {
                    Button(onClick = { onUpdateStatus(p.id, PaymentStatus.PAID) }) { Text("Mark Paid") }
                }
            }
        }
    }
}
