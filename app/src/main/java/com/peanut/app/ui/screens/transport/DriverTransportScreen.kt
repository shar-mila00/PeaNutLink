package com.peanut.app.ui.screens.transport

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.peanut.app.domain.models.TransportResponse
import com.peanut.app.domain.models.TransportStatus

@Composable
fun DriverTransportScreen(
    viewModel: DriverTransportViewModel = hiltViewModel()
) {
    val requests by viewModel.requests.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val successMessage by viewModel.successMessage.collectAsState()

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
                        Text("My Assigned Transport Tasks", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                    }

                    if (requests.isEmpty()) {
                        item {
                            Text("No transport tasks assigned yet.", style = MaterialTheme.typography.bodyMedium)
                        }
                    } else {
                        items(requests) { req ->
                            DriverTransportCard(
                                req = req,
                                onAccept = { viewModel.accept(req.id) },
                                onDecline = { viewModel.decline(req.id) },
                                onComplete = { viewModel.complete(req.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DriverTransportCard(
    req: TransportResponse,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    onComplete: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Field: ${req.fieldName}", style = MaterialTheme.typography.titleMedium)
                Badge { Text(req.status.name, modifier = Modifier.padding(4.dp)) }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text("Load: ${req.loadInfo}", style = MaterialTheme.typography.bodyMedium)
            Text("Requester: ${req.requestedByName} (${req.requestedByRole})", style = MaterialTheme.typography.bodySmall)

            Spacer(modifier = Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                if (req.status == TransportStatus.APPROVED) {
                    OutlinedButton(onClick = onDecline, colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
                        Text("Decline")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(onClick = onAccept) {
                        Text("Accept Task")
                    }
                } else if (req.status == TransportStatus.INCOMING) {
                    Button(onClick = onComplete) {
                        Text("Mark Delivered")
                    }
                }
            }
        }
    }
}
