package com.example.ui.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.auth.signOut
import com.example.data.remote.ResidentRepository
import com.example.ui.components.EmptyResidentState
import com.example.ui.screens.CommunityBoardScreen
import com.example.ui.screens.ComplaintsScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.HelpSupportScreen
import com.example.ui.screens.InvitationClaimScreen
import com.example.ui.screens.MaintenanceAndPaymentsScreen
import com.example.ui.screens.MyFamilyScreen
import com.example.ui.screens.MyFlatScreen
import com.example.ui.screens.MyVehiclesScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.PendingAuthorizationScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.VisitorsScreen
import com.example.ui.viewmodel.ResidentDashboardBundle
import com.example.ui.viewmodel.ResidentGateState
import com.example.ui.viewmodel.ResidentViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.firestore.FirebaseFirestore

object ResidentRoutes {
    const val ROUTE_DASHBOARD = "dashboard"
    const val ROUTE_VISITORS = "visitors"
    const val ROUTE_BILLING = "billing"
    const val ROUTE_COMMUNITY = "community"
    const val ROUTE_PROFILE = "profile"
    const val ROUTE_MY_FLAT = "my_flat"
    const val ROUTE_MY_FAMILY = "my_family"
    const val ROUTE_MY_VEHICLES = "my_vehicles"
    const val ROUTE_COMPLAINTS = "complaints"
    const val ROUTE_NOTIFICATIONS = "notifications"
    const val ROUTE_SUPPORT = "support"
}

private data class TopLevelNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val TOP_LEVEL_DESTINATIONS = listOf(
    TopLevelNavItem(ResidentRoutes.ROUTE_DASHBOARD, "Home", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    TopLevelNavItem(ResidentRoutes.ROUTE_VISITORS, "Visitors", Icons.Rounded.Visibility, Icons.Outlined.Visibility, "nav_visitors"),
    TopLevelNavItem(ResidentRoutes.ROUTE_BILLING, "Billing", Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong, "nav_billing"),
    TopLevelNavItem(ResidentRoutes.ROUTE_COMMUNITY, "Board", Icons.Rounded.Campaign, Icons.Outlined.Campaign, "nav_community"),
    TopLevelNavItem(ResidentRoutes.ROUTE_PROFILE, "Profile", Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile")
)

@Composable
fun AuthenticatedResidentEntry(
    currentUserId: String,
    currentUserEmail: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: ResidentViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                ResidentViewModel(
                    repository = ResidentRepository(db),
                    currentUserId = currentUserId,
                    currentUserEmail = currentUserEmail
                )
            }
        }
    )

    val gateState by viewModel.gateState.collectAsStateWithLifecycle()
    val dashboardState by viewModel.dashboardState.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val isMutating by viewModel.isMutating.collectAsStateWithLifecycle()

    val performSignOut: () -> Unit = {
        signOut(credentialManager = credentialManager, scope = scope)
    }

    when (val gate = gateState) {
        is ResidentGateState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator()
                    Text(
                        text = "Verifying resident society access...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        is ResidentGateState.InvitationAvailable -> {
            InvitationClaimScreen(
                invitations = gate.invitations,
                isMutating = isMutating,
                actionMessage = actionMessage,
                onClaimInvitation = { viewModel.claimInvitation(it) },
                onSignOut = performSignOut
            )
        }
        is ResidentGateState.PendingAuthorization -> {
            PendingAuthorizationScreen(
                uid = gate.uid,
                email = gate.email,
                profile = gate.profile,
                reason = gate.reason,
                onSignOut = performSignOut
            )
        }
        is ResidentGateState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
                    .windowInsetsPadding(WindowInsets.safeDrawing),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    EmptyResidentState(
                        title = "Verification Unavailable",
                        message = gate.message
                    )
                    OutlinedButton(onClick = performSignOut) {
                        Text("Sign Out")
                    }
                }
            }
        }
        is ResidentGateState.Authorized -> {
            AuthorizedResidentShell(
                dashboardState = dashboardState,
                fallbackBundle = ResidentDashboardBundle(profile = gate.profile),
                isMutating = isMutating,
                actionMessage = actionMessage,
                onClearActionMessage = viewModel::clearActionMessage,
                viewModel = viewModel,
                onSignOut = performSignOut
            )
        }
    }
}

@Composable
private fun AuthorizedResidentShell(
    dashboardState: UiState<ResidentDashboardBundle>,
    fallbackBundle: ResidentDashboardBundle,
    isMutating: Boolean,
    actionMessage: String?,
    onClearActionMessage: () -> Unit,
    viewModel: ResidentViewModel,
    onSignOut: () -> Unit
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val topLevelRoutes = remember { TOP_LEVEL_DESTINATIONS.map { it.route }.toSet() }
    val showTopLevelChrome = currentDestination?.route in topLevelRoutes

    LaunchedEffect(actionMessage) {
        val msg = actionMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        onClearActionMessage()
    }

    val bundle = when (dashboardState) {
        is UiState.Success -> dashboardState.data
        is UiState.Loading -> fallbackBundle
        is UiState.Error -> fallbackBundle
    }

    val navigateTopLevel: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 640.dp

        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail && showTopLevelChrome) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        TOP_LEVEL_DESTINATIONS.forEach { item ->
                            val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail && showTopLevelChrome) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        Spacer(Modifier.height(12.dp))
                        TOP_LEVEL_DESTINATIONS.forEach { item ->
                            val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = ResidentRoutes.ROUTE_DASHBOARD,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 840.dp)
                    ) {
                        composable(ResidentRoutes.ROUTE_DASHBOARD) {
                            DashboardScreen(
                                bundle = bundle,
                                onNavigateMyFlat = { navController.navigate(ResidentRoutes.ROUTE_MY_FLAT) },
                                onNavigateMyFamily = { navController.navigate(ResidentRoutes.ROUTE_MY_FAMILY) },
                                onNavigateVehicles = { navController.navigate(ResidentRoutes.ROUTE_MY_VEHICLES) },
                                onNavigateVisitors = { navigateTopLevel(ResidentRoutes.ROUTE_VISITORS) },
                                onNavigateBilling = { navigateTopLevel(ResidentRoutes.ROUTE_BILLING) },
                                onNavigateComplaints = { navController.navigate(ResidentRoutes.ROUTE_COMPLAINTS) },
                                onNavigateCommunity = { navigateTopLevel(ResidentRoutes.ROUTE_COMMUNITY) },
                                onNavigateNotifications = { navController.navigate(ResidentRoutes.ROUTE_NOTIFICATIONS) },
                                onNavigateSupport = { navController.navigate(ResidentRoutes.ROUTE_SUPPORT) },
                                onRespondVisitor = viewModel::respondToVisitor
                            )
                        }

                        composable(ResidentRoutes.ROUTE_VISITORS) {
                            val approvalEnabled = bundle.flat?.visitorApprovalEnabled
                                ?: bundle.society?.visitorApprovalEnabled
                                ?: true
                            VisitorsScreen(
                                profile = bundle.profile,
                                visitors = bundle.visitors,
                                visitorApprovalEnabled = approvalEnabled,
                                isMutating = isMutating,
                                onPreApproveVisitor = { name, phone, purpose, vehicle ->
                                    viewModel.preApproveVisitor(bundle.profile, name, phone, purpose, vehicle)
                                },
                                onRespondVisitor = viewModel::respondToVisitor
                            )
                        }

                        composable(ResidentRoutes.ROUTE_BILLING) {
                            MaintenanceAndPaymentsScreen(
                                profile = bundle.profile,
                                bills = bundle.maintenanceBills,
                                payments = bundle.payments,
                                isMutating = isMutating,
                                onSubmitPayment = { bill, method, ref ->
                                    viewModel.submitPayment(bundle.profile, bill, method, ref)
                                }
                            )
                        }

                        composable(ResidentRoutes.ROUTE_COMMUNITY) {
                            CommunityBoardScreen(
                                notices = bundle.notices,
                                announcements = bundle.announcements
                            )
                        }

                        composable(ResidentRoutes.ROUTE_PROFILE) {
                            ProfileScreen(
                                profile = bundle.profile,
                                isMutating = isMutating,
                                onUpdateProfile = viewModel::updatePersonalProfile,
                                onOpenHelpSupport = { navController.navigate(ResidentRoutes.ROUTE_SUPPORT) },
                                onSignOut = onSignOut
                            )
                        }

                        composable(ResidentRoutes.ROUTE_MY_FLAT) {
                            MyFlatScreen(
                                profile = bundle.profile,
                                society = bundle.society,
                                flat = bundle.flat,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(ResidentRoutes.ROUTE_MY_FAMILY) {
                            MyFamilyScreen(
                                profile = bundle.profile,
                                members = bundle.familyMembers,
                                isMutating = isMutating,
                                onAddMember = { name, rel, phone, age, access ->
                                    viewModel.addFamilyMember(bundle.profile, name, rel, phone, age, access)
                                },
                                onDeleteMember = viewModel::deleteFamilyMember,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(ResidentRoutes.ROUTE_MY_VEHICLES) {
                            MyVehiclesScreen(
                                profile = bundle.profile,
                                vehicles = bundle.vehicles,
                                isMutating = isMutating,
                                onAddVehicle = { number, type, model, color, slot ->
                                    viewModel.addVehicle(bundle.profile, number, type, model, color, slot)
                                },
                                onDeleteVehicle = viewModel::deleteVehicle,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(ResidentRoutes.ROUTE_COMPLAINTS) {
                            ComplaintsScreen(
                                complaints = bundle.complaints,
                                isMutating = isMutating,
                                onRaiseComplaint = { title, cat, desc, priority ->
                                    viewModel.raiseComplaint(bundle.profile, title, cat, desc, priority)
                                },
                                onCloseComplaint = viewModel::closeResolvedComplaint,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(ResidentRoutes.ROUTE_NOTIFICATIONS) {
                            NotificationsScreen(
                                notifications = bundle.notifications,
                                onMarkRead = viewModel::markNotificationRead,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(ResidentRoutes.ROUTE_SUPPORT) {
                            HelpSupportScreen(
                                society = bundle.society,
                                tickets = bundle.supportTickets,
                                onSubmitTicket = { subject, cat, msg ->
                                    viewModel.submitSupportTicket(bundle.profile, subject, cat, msg)
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
