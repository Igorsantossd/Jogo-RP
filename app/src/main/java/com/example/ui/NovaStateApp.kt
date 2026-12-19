package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.HomeWork
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.HomeWork
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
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
import com.example.R
import com.example.auth.AuthScreen
import com.example.auth.performSignOut
import com.example.data.BOOTSTRAPPED_ADMIN_EMAIL
import com.example.data.MessageChannel
import com.example.data.RpRepository
import com.example.data.UiState
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.TopHudBar
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.GarageScreen
import com.example.ui.screens.JobsAndRadioScreen
import com.example.ui.screens.MapScreen
import com.example.ui.screens.RealEstateScreen
import com.example.ui.theme.AdminGold
import com.example.ui.theme.AsphaltObsidian
import com.example.ui.theme.DeepSlate
import com.example.ui.theme.NeonCyan
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private data class NavTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
    val isAdminTab: Boolean = false
)

@Composable
fun NovaStateApp(auth: FirebaseAuth = Firebase.auth) {
    var currentUser by remember { mutableStateOf(auth.currentUser) }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = auth.currentUser })
    } else {
        val isBootstrappedAdmin = user.isEmailVerified &&
            user.email.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)
        key(user.uid) {
            AuthenticatedRpShell(
                currentUserId = user.uid,
                displayName = user.displayName ?: if (isBootstrappedAdmin) "Fundador ADM" else "Cidadão",
                initialIsAdmin = isBootstrappedAdmin
            )
        }
    }
}

@Composable
private fun AuthenticatedRpShell(
    currentUserId: String,
    displayName: String,
    initialIsAdmin: Boolean
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: NovaStateViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                NovaStateViewModel(
                    repository = RpRepository(db),
                    currentUserId = currentUserId,
                    initialDisplayName = displayName,
                    initialIsAdmin = initialIsAdmin
                )
            }
        }
    )

    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val citizenState by viewModel.citizenState.collectAsStateWithLifecycle()
    val housesState by viewModel.housesState.collectAsStateWithLifecycle()
    val vehiclesState by viewModel.vehiclesState.collectAsStateWithLifecycle()
    val ownedState by viewModel.ownedVehiclesState.collectAsStateWithLifecycle()
    val jobsState by viewModel.jobsState.collectAsStateWithLifecycle()
    val messagesState by viewModel.messagesState.collectAsStateWithLifecycle()
    val allCitizensState by viewModel.allCitizensState.collectAsStateWithLifecycle()
    val logsState by viewModel.adminLogsState.collectAsStateWithLifecycle()

    val activeVehicleId by viewModel.activeVehicleId.collectAsStateWithLifecycle()
    val posX by viewModel.localPosX.collectAsStateWithLifecycle()
    val posY by viewModel.localPosY.collectAsStateWithLifecycle()
    val speedKmh by viewModel.currentSpeedKmh.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.feedback.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var adminInitialSubTab by remember { mutableIntStateOf(0) }

    if (selectedTab != 0) {
        BackHandler { selectedTab = 0 }
    }

    val tabs = remember(isAdmin) {
        buildList {
            add(NavTab("Mapa", Icons.Filled.Map, Icons.Outlined.Map, "nav_map"))
            add(NavTab("Casas", Icons.Filled.HomeWork, Icons.Outlined.HomeWork, "nav_houses"))
            add(NavTab("Garagem", Icons.Filled.DirectionsCar, Icons.Outlined.DirectionsCar, "nav_garage"))
            add(NavTab("Empregos", Icons.Filled.Work, Icons.Outlined.WorkOutline, "nav_jobs"))
            if (isAdmin) {
                add(NavTab("ADM", Icons.Filled.AdminPanelSettings, Icons.Outlined.AdminPanelSettings, "nav_admin", isAdminTab = true))
            }
        }
    }

    val citizen = (citizenState as? UiState.Success)?.data
    val houses = (housesState as? UiState.Success)?.data.orEmpty()
    val vehicles = (vehiclesState as? UiState.Success)?.data.orEmpty()
    val ownedVehicles = (ownedState as? UiState.Success)?.data.orEmpty()
    val jobs = (jobsState as? UiState.Success)?.data.orEmpty()
    val messages = (messagesState as? UiState.Success)?.data.orEmpty()
    val allCitizens = (allCitizensState as? UiState.Success)?.data.orEmpty()
    val logs = (logsState as? UiState.Success)?.data.orEmpty()
    val activeVehicle = ownedVehicles.firstOrNull { it.id == activeVehicleId && it.ownerId == currentUserId }

    val firstError = listOfNotNull(
        (citizenState as? UiState.Error)?.message,
        (housesState as? UiState.Error)?.message,
        (vehiclesState as? UiState.Error)?.message,
        (jobsState as? UiState.Error)?.message
    ).firstOrNull()

    Scaffold(
        containerColor = AsphaltObsidian,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopHudBar(
                citizen = citizen,
                isAdmin = isAdmin,
                onSignOutClick = { performSignOut(credentialManager, scope) }
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = DeepSlate,
                tonalElevation = 4.dp
            ) {
                tabs.forEachIndexed { index, tab ->
                    val isSelected = selectedTab == index
                    NavigationBarItem(
                        selected = isSelected,
                        onClick = { selectedTab = index },
                        icon = {
                            Icon(
                                imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.label
                            )
                        },
                        label = { Text(tab.label, maxLines = 1) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = AsphaltObsidian,
                            selectedTextColor = if (tab.isAdminTab) AdminGold else NeonCyan,
                            indicatorColor = if (tab.isAdminTab) AdminGold else NeonCyan,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.testTag(tab.testTag)
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (firstError != null) {
                Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                    ErrorBannerCard(firstError)
                }
            }

            if (citizenState is UiState.Loading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = NeonCyan)
                }
            } else {
                when (selectedTab) {
                    0 -> MapScreen(
                        citizen = citizen,
                        houses = houses,
                        activeVehicle = activeVehicle,
                        posX = posX,
                        posY = posY,
                        speedKmh = speedKmh,
                        isAdmin = isAdmin,
                        onMoveTo = viewModel::driveTo,
                        onNudge = viewModel::nudgePosition,
                        onBuyHouse = { h -> citizen?.let { viewModel.buyHouse(it, h) } },
                        onSellHouse = { h -> citizen?.let { viewModel.sellHouse(it, h) } },
                        onToggleLock = viewModel::toggleHouseLock,
                        onAdminEvictHouse = viewModel::adminEvictHouse,
                        onEquipVehicle = viewModel::equipVehicle,
                        onNavigateToGarage = { selectedTab = 2 },
                        onNavigateToJobs = { selectedTab = 3 },
                        onNavigateToAdminHouses = {
                            if (isAdmin) {
                                adminInitialSubTab = 0
                                selectedTab = 4
                            }
                        },
                        onSeedCity = viewModel::seedCity
                    )

                    1 -> RealEstateScreen(
                        citizen = citizen,
                        houses = houses,
                        isAdmin = isAdmin,
                        onBuyHouse = { h -> citizen?.let { viewModel.buyHouse(it, h) } },
                        onSellHouse = { h -> citizen?.let { viewModel.sellHouse(it, h) } },
                        onToggleLock = viewModel::toggleHouseLock,
                        onAdminOpenHouses = {
                            if (isAdmin) {
                                adminInitialSubTab = 0
                                selectedTab = 4
                            }
                        },
                        onSeedCity = viewModel::seedCity
                    )

                    2 -> GarageScreen(
                        citizen = citizen,
                        catalog = vehicles,
                        ownedVehicles = ownedVehicles,
                        activeVehicleId = activeVehicleId,
                        isAdmin = isAdmin,
                        onBuyVehicle = { v -> citizen?.let { viewModel.buyVehicle(it, v) } },
                        onEquipVehicle = viewModel::equipVehicle,
                        onCustomizeVehicle = viewModel::customizeVehicle,
                        onSellVehicle = { ov -> citizen?.let { viewModel.sellVehicle(it, ov) } },
                        onAdminOpenVehicles = {
                            if (isAdmin) {
                                adminInitialSubTab = 1
                                selectedTab = 4
                            }
                        },
                        onSeedCity = viewModel::seedCity
                    )

                    3 -> JobsAndRadioScreen(
                        citizen = citizen,
                        jobs = jobs,
                        messages = messages,
                        isAdmin = isAdmin,
                        onSelectJob = viewModel::selectJob,
                        onClaimPaycheck = { citizen?.let { viewModel.claimPaycheck(it, jobs) } },
                        onTransferMoney = { toBank, amount ->
                            citizen?.let { viewModel.transferMoney(it, toBank, amount) }
                        },
                        onPayBail = { citizen?.let { viewModel.payBail(it) } },
                        onSendMessage = { ch, text, ann ->
                            viewModel.sendMessage(
                                senderName = citizen?.displayName ?: displayName,
                                faction = if (isAdmin && ann) "ADMIN" else (citizen?.faction ?: "CIVIL"),
                                channel = ch,
                                text = text,
                                isAnnouncement = ann
                            )
                        },
                        onSeedCity = viewModel::seedCity
                    )

                    4 -> if (isAdmin) {
                        AdminPanelScreen(
                            houses = houses,
                            vehicles = vehicles,
                            allOwnedVehicles = ownedVehicles,
                            jobs = jobs,
                            citizens = allCitizens,
                            logs = logs,
                            initialTab = adminInitialSubTab,
                            onSeedCity = viewModel::seedCity,
                            onSaveHouse = viewModel::adminSaveHouse,
                            onDeleteHouse = viewModel::adminDeleteHouse,
                            onEvictHouse = viewModel::adminEvictHouse,
                            onAssignHouse = viewModel::adminAssignHouse,
                            onSaveVehicle = viewModel::adminSaveVehicle,
                            onDeleteVehicle = viewModel::adminDeleteVehicle,
                            onGrantVehicle = viewModel::adminGrantVehicle,
                            onConfiscateVehicle = viewModel::adminConfiscateVehicle,
                            onSaveJob = viewModel::adminSaveJob,
                            onDeleteJob = viewModel::adminDeleteJob,
                            onPayAllSalaries = { viewModel.adminPayAllSalaries(allCitizens, jobs) },
                            onUpdateCitizen = viewModel::adminUpdateCitizen,
                            onBroadcastDecree = { text ->
                                viewModel.sendMessage(
                                    senderName = citizen?.displayName ?: "ADM",
                                    faction = "ADMIN",
                                    channel = MessageChannel.DECRETO,
                                    text = text,
                                    isAnnouncement = true
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}
