package com.peanut.app.ui.screens.factory

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel

@Composable
fun StaffFactoryScreen(
    viewModel: StaffFactoryViewModel = hiltViewModel()
) {
    val myFactory by viewModel.myFactory.collectAsState()
    val factories by viewModel.factories.collectAsState()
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
            if (isLoading && myFactory == null && factories.isEmpty()) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        Text("Factory Membership", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                    }

                    myFactory?.let { factory ->
                        item {
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text("Current Factory", style = MaterialTheme.typography.titleMedium)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text("Admin: ${factory.adminName}", style = MaterialTheme.typography.bodyLarge)
                                    Text("Status: ${factory.status}", style = MaterialTheme.typography.bodyMedium)
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Button(
                                        onClick = { viewModel.leaveFactory() },
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                        modifier = Modifier.align(Alignment.End)
                                    ) {
                                        Text("Leave Factory")
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text("Available Factories", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    }

                    if (factories.isEmpty()) {
                        item {
                            Text("No factories available.", style = MaterialTheme.typography.bodyMedium)
                        }
                    } else {
                        items(factories) { fac ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(fac.name, style = MaterialTheme.typography.titleMedium)
                                    Text("Email: ${fac.email} | Phone: ${fac.phone}", style = MaterialTheme.typography.bodySmall)
                                    Text("Rating: ${fac.ratingAverage} ⭐", style = MaterialTheme.typography.bodySmall)
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Button(
                                        onClick = { viewModel.requestJoin(fac.adminId) },
                                        enabled = myFactory == null,
                                        modifier = Modifier.align(Alignment.End)
                                    ) {
                                        Text("Request to Join")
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
