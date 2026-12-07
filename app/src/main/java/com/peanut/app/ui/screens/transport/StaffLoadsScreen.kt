package com.peanut.app.ui.screens.transport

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
import com.peanut.app.domain.models.LoadEntryResponse
import com.peanut.app.domain.models.TransportResponse

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StaffLoadsScreen(
    viewModel: StaffLoadsViewModel = hiltViewModel()
) {
    val incomingTransport by viewModel.incomingTransport.collectAsState()
    val myLoads by viewModel.myLoads.collectAsState()
    val availableFields by viewModel.availableFields.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val successMessage by viewModel.successMessage.collectAsState()

    var showRequestDialog by remember { mutableStateOf(false) }
    var showEnterLoadDialog by remember { mutableStateOf(false) }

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

    LaunchedEffect(Unit) {
        viewModel.loadData()
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ExtendedFloatingActionButton(
                    onClick = { showEnterLoadDialog = true },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text("Enter Load") }
                )
                ExtendedFloatingActionButton(
                    onClick = { showRequestDialog = true },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text("Request Load") }
                )
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            if (isLoading && myLoads.isEmpty()) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Text("Staff Load Intake & Deliveries", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                    }

                    // Incoming Loads Section
                    if (incomingTransport.isNotEmpty()) {
                        item {
                            Text("Incoming Deliveries to Receive", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
                        }
                        items(incomingTransport) { inc ->
                            IncomingTransportCard(inc)
                        }
                    }

                    // History of Entered Loads
                    item {
                        Text("Entered Loads History", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    }

                    if (myLoads.isEmpty()) {
                        item {
                            Text("No load entries recorded yet.", style = MaterialTheme.typography.bodyMedium)
                        }
                    } else {
                        items(myLoads) { load ->
                            LoadCard(load)
                        }
                    }
                }
            }
        }

        // Request More Load Dialog
        if (showRequestDialog) {
            var loadInfo by remember { mutableStateOf("") }
            var selectedFieldId by remember { mutableStateOf(availableFields.firstOrNull()?.id ?: "") }
            var menuExpanded by remember { mutableStateOf(false) }

            LaunchedEffect(availableFields) {
                if (selectedFieldId.isBlank() && availableFields.isNotEmpty()) {
                    selectedFieldId = availableFields.first().id
                }
            }

            val selectedFieldName = availableFields.find { it.id == selectedFieldId }?.name
                ?: if (availableFields.isEmpty()) "No Fields Available" else "Select Field"

            AlertDialog(
                onDismissRequest = { showRequestDialog = false },
                title = { Text("Request More Load (Notify Admin)") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ExposedDropdownMenuBox(
                            expanded = menuExpanded,
                            onExpandedChange = { if (availableFields.isNotEmpty()) menuExpanded = !menuExpanded }
                        ) {
                            OutlinedTextField(
                                value = selectedFieldName,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Select Field") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = menuExpanded) },
                                modifier = Modifier.fillMaxWidth().menuAnchor()
                            )
                            ExposedDropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false }
                            ) {
                                availableFields.forEach { f ->
                                    DropdownMenuItem(
                                        text = { Text("${f.name} (${f.cultivar})") },
                                        onClick = {
                                            selectedFieldId = f.id
                                            menuExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = loadInfo,
                            onValueChange = { loadInfo = it },
                            label = { Text("Load Details / Notes") },
                            placeholder = { Text("e.g. Need 5 tons delivery") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (loadInfo.isNotBlank() && selectedFieldId.isNotBlank()) {
                                viewModel.requestMoreLoad(selectedFieldId, loadInfo)
                                showRequestDialog = false
                            }
                        },
                        enabled = loadInfo.isNotBlank() && selectedFieldId.isNotBlank()
                    ) {
                        Text("Send Request to Admin")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showRequestDialog = false }) { Text("Cancel") }
                }
            )
        }

        // Enter Load Form Dialog
        if (showEnterLoadDialog) {
            var weight by remember { mutableStateOf("") }
            var moisture by remember { mutableStateOf("") }
            var grade by remember { mutableStateOf("A") }
            var gradeMenuExpanded by remember { mutableStateOf(false) }
            val selectedFieldsToLoad = remember { mutableStateListOf<String>() }

            AlertDialog(
                onDismissRequest = { showEnterLoadDialog = false },
                title = { Text("Enter Load Intake") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.height(350.dp)) {
                        OutlinedTextField(
                            value = weight,
                            onValueChange = { weight = it },
                            label = { Text("Weight (kg)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = moisture,
                            onValueChange = { moisture = it },
                            label = { Text("Moisture (%)") },
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Grade Dropdown
                        ExposedDropdownMenuBox(
                            expanded = gradeMenuExpanded,
                            onExpandedChange = { gradeMenuExpanded = !gradeMenuExpanded }
                        ) {
                            OutlinedTextField(
                                value = "Grade $grade",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Grade") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = gradeMenuExpanded) },
                                modifier = Modifier.fillMaxWidth().menuAnchor()
                            )
                            ExposedDropdownMenu(
                                expanded = gradeMenuExpanded,
                                onDismissRequest = { gradeMenuExpanded = false }
                            ) {
                                listOf("A", "B", "C").forEach { g ->
                                    DropdownMenuItem(
                                        text = { Text("Grade $g") },
                                        onClick = { grade = g; gradeMenuExpanded = false }
                                    )
                                }
                            }
                        }

                        Text("Select Source Fields:", style = MaterialTheme.typography.titleSmall)
                        if (availableFields.isEmpty()) {
                            Text("No active fields available.", style = MaterialTheme.typography.bodySmall)
                        } else {
                            LazyColumn(modifier = Modifier.height(120.dp)) {
                                items(availableFields) { f ->
                                    val isSelected = selectedFieldsToLoad.contains(f.id)
                                    Row(
                                        modifier = Modifier.fillMaxWidth().clickable {
                                            if (isSelected) selectedFieldsToLoad.remove(f.id)
                                            else selectedFieldsToLoad.add(f.id)
                                        }.padding(4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = isSelected,
                                            onCheckedChange = { checked ->
                                                if (checked) selectedFieldsToLoad.add(f.id)
                                                else selectedFieldsToLoad.remove(f.id)
                                            }
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("${f.name} (${f.cultivar})")
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val wVal = weight.toDoubleOrNull() ?: 0.0
                            val mVal = moisture.toDoubleOrNull() ?: 0.0
                            if (wVal > 0 && selectedFieldsToLoad.isNotEmpty()) {
                                viewModel.createLoad(wVal, mVal, grade, selectedFieldsToLoad.toList(), null)
                                showEnterLoadDialog = false
                            }
                        },
                        enabled = (weight.toDoubleOrNull() ?: 0.0) > 0 && selectedFieldsToLoad.isNotEmpty()
                    ) {
                        Text("Record Load Intake")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showEnterLoadDialog = false }) { Text("Cancel") }
                }
            )
        }
    }
}

@Composable
fun IncomingTransportCard(inc: TransportResponse) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Field: ${inc.fieldName} | Requester: ${inc.requestedByName}", style = MaterialTheme.typography.titleSmall)
            Text("Load Details: ${inc.loadInfo}", style = MaterialTheme.typography.bodyMedium)
            inc.driverName?.let {
                Text("Driver: $it", style = MaterialTheme.typography.bodySmall)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Badge { Text(inc.status.name, modifier = Modifier.padding(4.dp)) }
        }
    }
}

@Composable
fun LoadCard(load: LoadEntryResponse) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Weight: ${load.weightKg} kg (Grade ${load.grade})", style = MaterialTheme.typography.titleMedium)
            Text("Moisture: ${load.moisturePct}%", style = MaterialTheme.typography.bodyMedium)
            Text("Fields: ${load.fieldNames.joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
            Text("Logged on: ${load.createdAt}", style = MaterialTheme.typography.bodySmall)
        }
    }
}
