package com.peanut.app.ui.screens.fields

import android.Manifest
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Map
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.google.android.gms.location.LocationServices
import com.peanut.app.domain.models.FieldResponse
import com.peanut.app.ui.screens.settings.uriToFile
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FarmerFieldsScreen(
    viewModel: FarmerFieldsViewModel = hiltViewModel()
) {
    val fields by viewModel.fields.collectAsState()
    val availableFields by viewModel.availableFields.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val successMessage by viewModel.successMessage.collectAsState()

    var showAddDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current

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
                onClick = { showAddDialog = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Add Field") }
            )
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            if (isLoading && fields.isEmpty()) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Text("My Fields", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                    }

                    if (fields.isEmpty()) {
                        item {
                            Text("No fields registered yet. Tap 'Add Field' to create one.", style = MaterialTheme.typography.bodyMedium)
                        }
                    } else {
                        items(fields) { field ->
                            FieldCard(
                                field = field,
                                onToggleActive = { viewModel.toggleActive(field.id, field.active) },
                                onOpenMap = {
                                    val gmmIntentUri = Uri.parse("geo:${field.latitude},${field.longitude}?q=${field.latitude},${field.longitude}(${field.name})")
                                    val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri)
                                    context.startActivity(mapIntent)
                                }
                            )
                        }
                    }

                    if (availableFields.isNotEmpty()) {
                        item {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Available Fields to Claim", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
                        }
                        items(availableFields) { field ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(field.name, style = MaterialTheme.typography.titleMedium)
                                    Text("Area: ${field.areaHectares} ha | Cultivar: ${field.cultivar}", style = MaterialTheme.typography.bodySmall)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Button(
                                        onClick = { viewModel.claimField(field.id) },
                                        modifier = Modifier.align(Alignment.End)
                                    ) {
                                        Text("Claim Field")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showAddDialog) {
            var name by remember { mutableStateOf("") }
            var area by remember { mutableStateOf("") }
            var cultivar by remember { mutableStateOf("") }
            var lat by remember { mutableStateOf("34.0522") }
            var lon by remember { mutableStateOf("-118.2437") }
            var photoFile by remember { mutableStateOf<File?>(null) }

            val fusedLocationClient = remember { LocationServices.getFusedLocationProviderClient(context) }
            val locationPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { granted ->
                if (granted) {
                    try {
                        fusedLocationClient.lastLocation.addOnSuccessListener { loc ->
                            loc?.let {
                                lat = it.latitude.toString()
                                lon = it.longitude.toString()
                            }
                        }
                    } catch (_: SecurityException) {}
                }
            }

            val imagePickerLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.GetContent()
            ) { uri: Uri? ->
                uri?.let { photoFile = uriToFile(context, it) }
            }

            AlertDialog(
                onDismissRequest = { showAddDialog = false },
                title = { Text("Add New Field") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.height(400.dp)) {
                        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Field Name") })
                        OutlinedTextField(value = area, onValueChange = { area = it }, label = { Text("Area (Hectares)") })
                        OutlinedTextField(value = cultivar, onValueChange = { cultivar = it }, label = { Text("Cultivar") })
                        OutlinedTextField(value = lat, onValueChange = { lat = it }, label = { Text("Latitude") })
                        OutlinedTextField(value = lon, onValueChange = { lon = it }, label = { Text("Longitude") })

                        Button(onClick = { locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION) }) {
                            Text("Use My Current Location")
                        }

                        Button(onClick = { imagePickerLauncher.launch("image/*") }) {
                            Text(if (photoFile == null) "Select Field Photo" else "Photo Selected")
                        }
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        val areaVal = area.toDoubleOrNull() ?: 0.0
                        val latVal = lat.toDoubleOrNull() ?: 0.0
                        val lonVal = lon.toDoubleOrNull() ?: 0.0
                        if (name.isNotBlank()) {
                            viewModel.createField(name, areaVal, latVal, lonVal, cultivar, photoFile)
                            showAddDialog = false
                        }
                    }) {
                        Text("Save Field")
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
fun FieldCard(field: FieldResponse, onToggleActive: () -> Unit, onOpenMap: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            if (!field.imageUrl.isNullOrBlank()) {
                AsyncImage(
                    model = "http://10.0.2.2:8080${field.imageUrl}",
                    contentDescription = "Field Photo",
                    modifier = Modifier.fillMaxWidth().height(150.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(field.name, style = MaterialTheme.typography.titleMedium)
                Switch(checked = field.active, onCheckedChange = { onToggleActive() })
            }
            Text("Area: ${field.areaHectares} ha | Cultivar: ${field.cultivar}", style = MaterialTheme.typography.bodyMedium)
            Text("GPS: ${field.latitude}, ${field.longitude}", style = MaterialTheme.typography.bodySmall)
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = onOpenMap,
                modifier = Modifier.align(Alignment.End)
            ) {
                Icon(imageVector = Icons.Default.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Open in Google Maps")
            }
        }
    }
}
