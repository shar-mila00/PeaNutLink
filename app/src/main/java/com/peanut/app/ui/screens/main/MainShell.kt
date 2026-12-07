package com.peanut.app.ui.screens.main

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.hilt.navigation.compose.hiltViewModel
import com.peanut.app.domain.models.Role
import com.peanut.app.ui.components.PeanutTopBar
import com.peanut.app.ui.screens.contracts.AdminContractsScreen
import com.peanut.app.ui.screens.contracts.FarmerContractsScreen
import com.peanut.app.ui.screens.factory.StaffFactoryScreen
import com.peanut.app.ui.screens.farmers.AdminFarmersScreen
import com.peanut.app.ui.screens.fields.FarmerFieldsScreen
import com.peanut.app.ui.screens.payment.AdminPaymentsScreen
import com.peanut.app.ui.screens.payment.FarmerPaymentScreen
import com.peanut.app.ui.screens.payment.StaffDriverPaymentScreen
import com.peanut.app.ui.screens.records.FarmerRecordsScreen
import com.peanut.app.ui.screens.staff.AdminStaffScreen
import com.peanut.app.ui.screens.transport.AdminTransportScreen
import com.peanut.app.ui.screens.transport.DriverTransportScreen
import com.peanut.app.ui.screens.transport.FarmerTransportScreen
import com.peanut.app.ui.screens.transport.StaffLoadsScreen

data class BottomNavItem(val label: String, val icon: ImageVector)

@Composable
fun MainShell(
    onAccountSettingsClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    viewModel: MainViewModel = hiltViewModel(),
) {
    val currentUser by viewModel.currentUser.collectAsState()
    val unreadNotificationCount by viewModel.unreadNotificationCount.collectAsState()
    val role = currentUser?.role ?: Role.FARMER

    LaunchedEffect(Unit) {
        viewModel.loadData()
    }

    val items = when (role) {
        Role.FARMER -> listOf(
            BottomNavItem("Contracts", Icons.Default.Description),
            BottomNavItem("Fields", Icons.Default.Landscape),
            BottomNavItem("Records", Icons.AutoMirrored.Filled.ListAlt),
            BottomNavItem("Transport", Icons.Default.LocalShipping),
            BottomNavItem("Payment", Icons.Default.Payments)
        )
        Role.ADMIN -> listOf(
            BottomNavItem("Contracts", Icons.Default.Description),
            BottomNavItem("Farmers", Icons.Default.Group),
            BottomNavItem("Staff", Icons.Default.Badge),
            BottomNavItem("Transport", Icons.Default.LocalShipping),
            BottomNavItem("Payments", Icons.Default.Payments)
        )
        Role.DRIVER -> listOf(
            BottomNavItem("Transport", Icons.Default.LocalShipping),
            BottomNavItem("Payment", Icons.Default.Payments)
        )
        Role.STAFF -> listOf(
            BottomNavItem("Factory", Icons.Default.Factory),
            BottomNavItem("Loads", Icons.Default.Inventory),
            BottomNavItem("Payment", Icons.Default.Payments)
        )
    }

    var selectedIndex by remember(role) { mutableIntStateOf(0) }

    Scaffold(
        topBar = {
            PeanutTopBar(
                user = currentUser,
                unreadCount = unreadNotificationCount,
                onAccountSettingsClick = onAccountSettingsClick,
                onNotificationsClick = onNotificationsClick
            )
        },
        bottomBar = {
            NavigationBar {
                items.forEachIndexed { index, item ->
                    NavigationBarItem(
                        icon = { Icon(item.icon, contentDescription = item.label) },
                        label = { Text(item.label) },
                        selected = selectedIndex == index,
                        onClick = { selectedIndex = index }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
            when (role) {
                Role.FARMER -> {
                    when (selectedIndex) {
                        0 -> FarmerContractsScreen()
                        1 -> FarmerFieldsScreen()
                        2 -> FarmerRecordsScreen()
                        3 -> FarmerTransportScreen()
                        4 -> FarmerPaymentScreen()
                    }
                }
                Role.ADMIN -> {
                    when (selectedIndex) {
                        0 -> AdminContractsScreen()
                        1 -> AdminFarmersScreen()
                        2 -> AdminStaffScreen()
                        3 -> AdminTransportScreen()
                        4 -> AdminPaymentsScreen()
                    }
                }
                Role.STAFF -> {
                    when (selectedIndex) {
                        0 -> StaffFactoryScreen()
                        1 -> StaffLoadsScreen()
                        2 -> StaffDriverPaymentScreen()
                    }
                }
                Role.DRIVER -> {
                    when (selectedIndex) {
                        0 -> DriverTransportScreen()
                        1 -> StaffDriverPaymentScreen()
                    }
                }
            }
        }
    }
}
