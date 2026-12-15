package com.peanut.app.ui.screens.records

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.peanut.app.domain.models.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FarmerRecordsScreen(
    viewModel: FarmerRecordsViewModel = hiltViewModel()
) {
    val fields by viewModel.fields.collectAsState()
    val selectedField by viewModel.selectedField.collectAsState()
    val plantingRecords by viewModel.plantingRecords.collectAsState()
    val chemicalRecords by viewModel.chemicalRecords.collectAsState()
    val waterRecords by viewModel.waterRecords.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val successMessage by viewModel.successMessage.collectAsState()

    var fieldMenuExpanded by remember { mutableStateOf(false) }
    var activeDialog by remember { mutableStateOf<String?>(null) } // "planting", "chemical", "water"

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.loadFields()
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
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            if (isLoading && fields.isEmpty()) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        Text("Season Records & Dashboard", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                    }

                    // Field Selector Dropdown
                    item {
                        ExposedDropdownMenuBox(
                            expanded = fieldMenuExpanded,
                            onExpandedChange = { fieldMenuExpanded = !fieldMenuExpanded }
                        ) {
                            OutlinedTextField(
                                value = selectedField?.name ?: "Select Field",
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
                                            viewModel.selectField(f)
                                            fieldMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    if (selectedField != null) {
                        // Season Summary Card
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text("Season Summary for ${selectedField?.name}", style = MaterialTheme.typography.titleMedium)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("Total Chemical Applications: ${chemicalRecords.size}")
                                    Text("Total Water Applied: ${waterRecords.sumOf { it.amountMm }} mm")
                                }
                            }
                        }

                        // Planting Section
                        item {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Planting Records", style = MaterialTheme.typography.titleMedium)
                                TextButton(onClick = { activeDialog = "planting" }) { Text("+ Add Planting") }
                            }
                        }
                        if (plantingRecords.isEmpty()) {
                            item { Text("No planting records yet.", style = MaterialTheme.typography.bodySmall) }
                        } else {
                            items(plantingRecords) { p ->
                                Card(modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text("Drill Date: ${p.drillDate}", style = MaterialTheme.typography.bodyMedium)
                                        Text("Density: ${p.drillDensity} seeds/m", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }

                        // Chemical Section
                        item {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Chemical Records", style = MaterialTheme.typography.titleMedium)
                                TextButton(onClick = { activeDialog = "chemical" }) { Text("+ Add Chemical") }
                            }
                        }
                        if (chemicalRecords.isEmpty()) {
                            item { Text("No chemical records yet.", style = MaterialTheme.typography.bodySmall) }
                        } else {
                            items(chemicalRecords) { c ->
                                Card(modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text("Product: ${c.product}", style = MaterialTheme.typography.bodyMedium)
                                        Text("Rate: ${c.rate} L/ha | Applied: ${c.appliedOn}", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }

                        // Water Section
                        item {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Water Records", style = MaterialTheme.typography.titleMedium)
                                TextButton(onClick = { activeDialog = "water" }) { Text("+ Add Water") }
                            }
                        }
                        if (waterRecords.isEmpty()) {
                            item { Text("No water records yet.", style = MaterialTheme.typography.bodySmall) }
                        } else {
                            items(waterRecords) { w ->
                                Card(modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text("Source: ${w.waterSource}", style = MaterialTheme.typography.bodyMedium)
                                        Text("Amount: ${w.amountMm} mm | Applied: ${w.appliedOn}", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Add Planting Dialog
        if (activeDialog == "planting") {
            var date by remember { mutableStateOf("2025-05-01") }
            var density by remember { mutableStateOf("120.0") }
            AlertDialog(
                onDismissRequest = { activeDialog = null },
                title = { Text("Add Planting Record") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Drill Date (YYYY-MM-DD)") })
                        OutlinedTextField(value = density, onValueChange = { density = it }, label = { Text("Drill Density") })
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        viewModel.addPlanting(date, density.toDoubleOrNull() ?: 0.0)
                        activeDialog = null
                    }) { Text("Save") }
                },
                dismissButton = { TextButton(onClick = { activeDialog = null }) { Text("Cancel") } }
            )
        }

        // Add Chemical Dialog
        if (activeDialog == "chemical") {
            var product by remember { mutableStateOf("") }
            var rate by remember { mutableStateOf("2.0") }
            var appliedOn by remember { mutableStateOf("2025-05-10") }
            AlertDialog(
                onDismissRequest = { activeDialog = null },
                title = { Text("Add Chemical Record") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = product, onValueChange = { product = it }, label = { Text("Product Name") })
                        OutlinedTextField(value = rate, onValueChange = { rate = it }, label = { Text("Rate (L/ha)") })
                        OutlinedTextField(value = appliedOn, onValueChange = { appliedOn = it }, label = { Text("Applied On (YYYY-MM-DD)") })
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        if (product.isNotBlank()) {
                            viewModel.addChemical(product, rate.toDoubleOrNull() ?: 0.0, appliedOn)
                            activeDialog = null
                        }
                    }) { Text("Save") }
                },
                dismissButton = { TextButton(onClick = { activeDialog = null }) { Text("Cancel") } }
            )
        }

        // Add Water Dialog
        if (activeDialog == "water") {
            var source by remember { mutableStateOf("IRRIGATION") }
            var amount by remember { mutableStateOf("25.0") }
            var appliedOn by remember { mutableStateOf("2025-05-15") }
            AlertDialog(
                onDismissRequest = { activeDialog = null },
                title = { Text("Add Water Record") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = source, onValueChange = { source = it }, label = { Text("Source (RAIN or IRRIGATION)") })
                        OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text("Amount (mm)") })
                        OutlinedTextField(value = appliedOn, onValueChange = { appliedOn = it }, label = { Text("Applied On (YYYY-MM-DD)") })
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        viewModel.addWater(source, amount.toDoubleOrNull() ?: 0.0, appliedOn)
                        activeDialog = null
                    }) { Text("Save") }
                },
                dismissButton = { TextButton(onClick = { activeDialog = null }) { Text("Cancel") } }
            )
        }
    }
}
