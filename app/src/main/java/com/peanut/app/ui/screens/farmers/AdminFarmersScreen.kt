package com.peanut.app.ui.screens.farmers

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminFarmersScreen(
    viewModel: AdminFarmersViewModel = hiltViewModel()
) {
    val contracts by viewModel.contracts.collectAsState()
    val selectedContract by viewModel.selectedContract.collectAsState()
    val farmerRecords by viewModel.farmerRecords.collectAsState()
    val adminLoads by viewModel.adminLoads.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val successMessage by viewModel.successMessage.collectAsState()

    var contractMenuExpanded by remember { mutableStateOf(false) }
    var expandedFarmerId by remember { mutableStateOf<String?>(null) }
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
            if (isLoading && contracts.isEmpty()) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Contract Farmers & Records", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                            if (selectedContract != null) {
                                Button(onClick = { viewModel.generateReport(context, selectedContract!!.id, selectedContract!!.name) }) {
                                    Text("Export CSV")
                                }
                            }
                        }
                    }

                    // Contract Dropdown
                    item {
                        ExposedDropdownMenuBox(
                            expanded = contractMenuExpanded,
                            onExpandedChange = { contractMenuExpanded = !contractMenuExpanded }
                        ) {
                            OutlinedTextField(
                                value = selectedContract?.name ?: "Select Contract",
                                onValueChange = {},
                                readOnly = true,
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = contractMenuExpanded) },
                                modifier = Modifier.fillMaxWidth().menuAnchor()
                            )
                            ExposedDropdownMenu(
                                expanded = contractMenuExpanded,
                                onDismissRequest = { contractMenuExpanded = false }
                            ) {
                                contracts.forEach { c ->
                                    DropdownMenuItem(
                                        text = { Text("${c.name} (${c.startDate} - ${c.endDate})") },
                                        onClick = {
                                            viewModel.selectContract(c)
                                            contractMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    if (farmerRecords.isEmpty()) {
                        item {
                            Text("No accepted farmers or records found for this contract.", style = MaterialTheme.typography.bodyMedium)
                        }
                    } else {
                        items(farmerRecords) { fr ->
                            val isExpanded = expandedFarmerId == fr.farmer.id
                            val farmerFieldNames = fr.fields.map { it.field.name }
                            val farmerLoads = adminLoads.filter { load -> load.fieldNames.any { it in farmerFieldNames } }
                            val totalWeight = farmerLoads.sumOf { it.weightKg }

                            Card(
                                modifier = Modifier.fillMaxWidth().clickable {
                                    expandedFarmerId = if (isExpanded) null else fr.farmer.id
                                }
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(fr.farmer.name, style = MaterialTheme.typography.titleMedium)
                                    Text("Email: ${fr.farmer.email} | Phone: ${fr.farmer.phone}", style = MaterialTheme.typography.bodySmall)
                                    Text("Fields registered: ${fr.fields.size} | Total Loads Weight: ${totalWeight} kg", style = MaterialTheme.typography.bodyMedium)

                                    if (isExpanded) {
                                        Spacer(modifier = Modifier.height(12.dp))
                                        HorizontalDivider()
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text("Fields & Season Records:", style = MaterialTheme.typography.titleSmall)
                                        if (fr.fields.isEmpty()) {
                                            Text("No fields registered by this farmer.", style = MaterialTheme.typography.bodySmall)
                                        } else {
                                            fr.fields.forEach { fDetail ->
                                                Card(
                                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                                                ) {
                                                    Column(modifier = Modifier.padding(12.dp)) {
                                                        Text("Field: ${fDetail.field.name} (${fDetail.field.areaHectares} ha)", style = MaterialTheme.typography.titleSmall)
                                                        Text("Cultivar: ${fDetail.field.cultivar}", style = MaterialTheme.typography.bodySmall)
                                                        Text("Planting Logs: ${fDetail.plantingRecords.size} | Chemical Logs: ${fDetail.chemicalRecords.size} | Water Logs: ${fDetail.waterRecords.size}", style = MaterialTheme.typography.bodySmall)
                                                    }
                                                }
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text("Linked Loads Intake:", style = MaterialTheme.typography.titleSmall)
                                        if (farmerLoads.isEmpty()) {
                                            Text("No loads linked to this farmer's fields yet.", style = MaterialTheme.typography.bodySmall)
                                        } else {
                                            farmerLoads.forEach { fl ->
                                                Text("• ${fl.weightKg} kg (Grade ${fl.grade}) - Fields: ${fl.fieldNames.joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
