package com.peanut.app.ui.screens.staff

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.peanut.app.domain.models.MembershipStatus

@Composable
fun AdminStaffScreen(
    viewModel: AdminStaffViewModel = hiltViewModel()
) {
    val requests by viewModel.staffRequests.collectAsState()
    val acceptedStaff by viewModel.acceptedStaff.collectAsState()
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
            if (isLoading && requests.isEmpty() && acceptedStaff.isEmpty()) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Text("Factory Staff Management", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                    }

                    if (requests.isNotEmpty()) {
                        item {
                            Text("Pending Staff Join Requests", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
                        }
                        items(requests) { req ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text("Name: ${req.staff.name}", style = MaterialTheme.typography.titleMedium)
                                    Text("Email: ${req.staff.email} | Phone: ${req.staff.phone}", style = MaterialTheme.typography.bodySmall)
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                        OutlinedButton(onClick = { viewModel.respond(req.id, MembershipStatus.DECLINED) }) {
                                            Text("Decline")
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Button(onClick = { viewModel.respond(req.id, MembershipStatus.ACCEPTED) }) {
                                            Text("Accept")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text("Accepted Staff & Entered Loads", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    }

                    if (acceptedStaff.isEmpty()) {
                        item {
                            Text("No accepted staff members in factory.", style = MaterialTheme.typography.bodyMedium)
                        }
                    } else {
                        items(acceptedStaff) { st ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text("Staff: ${st.staff.name} (${st.staff.email})", style = MaterialTheme.typography.titleMedium)
                                    Text("Phone: ${st.staff.phone}", style = MaterialTheme.typography.bodySmall)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("Loads Entered (${st.loads.size}):", style = MaterialTheme.typography.titleSmall)
                                    if (st.loads.isEmpty()) {
                                        Text("No loads logged by this staff member.", style = MaterialTheme.typography.bodySmall)
                                    } else {
                                        st.loads.forEach { l ->
                                            Text("• ${l.weightKg} kg (Grade ${l.grade}) - Fields: ${l.fieldNames.joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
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
