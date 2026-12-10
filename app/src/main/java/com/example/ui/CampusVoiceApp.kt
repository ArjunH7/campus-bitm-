package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.data.model.ThemeMode
import com.example.ui.admin.AdminCampusControlsTab
import com.example.ui.admin.AdminPortalScreen
import com.example.ui.campus.CampusHomeDashboardScreen
import com.example.ui.campus.CampusMapScreen
import com.example.ui.campus.CampusModulesHubScreen
import com.example.ui.campus.EmergencySafetyHubScreen
import com.example.ui.campus.RoleSwitcherDialog
import com.example.ui.student.ComplaintSubmissionScreen
import com.example.ui.student.ComplaintTrackingScreen
import com.example.ui.student.StudentAssistantSheet
import com.example.ui.student.StudentHomeScreen
import com.example.ui.theme.CampusVoiceTheme
import com.example.ui.viewmodel.CampusHubViewModel
import com.example.ui.viewmodel.PortalViewModel
import com.example.ui.viewmodel.UnifiedRole

const val ROUTE_DASHBOARD = "dashboard"
const val ROUTE_MAP = "map"
const val ROUTE_CAMPUS = "campus"
const val ROUTE_SAFETY = "safety"
const val ROUTE_PORTAL = "portal"
const val ROUTE_SUBMIT = "submit"
const val ROUTE_TRACK = "track"
const val ROUTE_ADMIN = "admin"

private data class MainDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val mainDestinations = listOf(
    MainDestination(ROUTE_DASHBOARD, R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    MainDestination(ROUTE_MAP, R.string.nav_map, Icons.Filled.Map, Icons.Outlined.Map, "nav_map"),
    MainDestination(ROUTE_CAMPUS, R.string.nav_campus, Icons.Filled.Event, Icons.Outlined.Event, "nav_campus"),
    MainDestination(ROUTE_SAFETY, R.string.nav_safety, Icons.Filled.HealthAndSafety, Icons.Outlined.HealthAndSafety, "nav_safety"),
    MainDestination(ROUTE_PORTAL, R.string.nav_portal, Icons.Filled.Shield, Icons.Outlined.Shield, "nav_portal")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CampusVoiceApp(
    portalViewModel: PortalViewModel,
    campusViewModel: CampusHubViewModel
) {
    val themeMode by portalViewModel.themeMode.collectAsStateWithLifecycle()
    val systemDark = isSystemInDarkTheme()
    val isDarkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    CampusVoiceTheme(darkTheme = isDarkTheme) {
        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route ?: ROUTE_DASHBOARD

        val snackbarHostState = remember { SnackbarHostState() }
        val portalMessage by portalViewModel.snackbarMessage.collectAsStateWithLifecycle()
        val campusMessage by campusViewModel.toastMessage.collectAsStateWithLifecycle()

        // Existing Anonymous Portal State
        val faqs by portalViewModel.faqs.collectAsStateWithLifecycle()
        val draft by portalViewModel.draft.collectAsStateWithLifecycle()
        val submissionState by portalViewModel.submissionState.collectAsStateWithLifecycle()
        val trackingQuery by portalViewModel.trackingQuery.collectAsStateWithLifecycle()
        val activeTrackingCode by portalViewModel.activeTrackingCode.collectAsStateWithLifecycle()
        val trackedComplaint by portalViewModel.trackedComplaint.collectAsStateWithLifecycle()
        val studentNotifications by portalViewModel.studentNotifications.collectAsStateWithLifecycle()
        val savedTrackingCodes by portalViewModel.savedTrackingCodes.collectAsStateWithLifecycle()
        val chatbotState by portalViewModel.chatbotState.collectAsStateWithLifecycle()

        val currentAdmin by portalViewModel.currentAdmin.collectAsStateWithLifecycle()
        val adminLoginError by portalViewModel.adminLoginError.collectAsStateWithLifecycle()
        val adminFilter by portalViewModel.adminFilter.collectAsStateWithLifecycle()
        val filteredAdminComplaints by portalViewModel.filteredAdminComplaints.collectAsStateWithLifecycle()
        val analytics by portalViewModel.analytics.collectAsStateWithLifecycle()
        val selectedAdminDetails by portalViewModel.selectedAdminComplaintDetails.collectAsStateWithLifecycle()
        val complaintAnalysis by portalViewModel.complaintAiAnalysis.collectAsStateWithLifecycle()
        val isAnalyzingComplaint by portalViewModel.isAnalyzingComplaint.collectAsStateWithLifecycle()
        val institutionalInsights by portalViewModel.institutionalInsights.collectAsStateWithLifecycle()
        val isGeneratingInsights by portalViewModel.isGeneratingInsights.collectAsStateWithLifecycle()
        val adminNotifications by portalViewModel.adminNotifications.collectAsStateWithLifecycle()
        val auditLogs by portalViewModel.auditLogs.collectAsStateWithLifecycle()

        // Campus Hub State
        val activeRole by campusViewModel.activeRole.collectAsStateWithLifecycle()
        val roleAuthError by campusViewModel.roleAuthError.collectAsStateWithLifecycle()
        val buildings by campusViewModel.buildings.collectAsStateWithLifecycle()
        val rooms by campusViewModel.rooms.collectAsStateWithLifecycle()
        val pathways by campusViewModel.pathways.collectAsStateWithLifecycle()
        val events by campusViewModel.events.collectAsStateWithLifecycle()
        val qaItems by campusViewModel.organizerQa.collectAsStateWithLifecycle()
        val lostFoundItems by campusViewModel.lostFoundItems.collectAsStateWithLifecycle()
        val announcements by campusViewModel.announcements.collectAsStateWithLifecycle()
        val emergencyContacts by campusViewModel.emergencyContacts.collectAsStateWithLifecycle()
        val recentDestinationIds by campusViewModel.recentDestinationIds.collectAsStateWithLifecycle()
        val frequentVisitCounts by campusViewModel.frequentVisitCounts.collectAsStateWithLifecycle()
        val navState by campusViewModel.navState.collectAsStateWithLifecycle()
        val computedRoutes by campusViewModel.computedRoutes.collectAsStateWithLifecycle()
        val gpsState by campusViewModel.gpsState.collectAsStateWithLifecycle()

        var showRoleSwitcher by remember { mutableStateOf(false) }
        var campusModuleInitialTab by rememberSaveable { mutableIntStateOf(0) }

        LaunchedEffect(portalMessage) {
            portalMessage?.let {
                snackbarHostState.showSnackbar(it)
                portalViewModel.clearSnackbar()
            }
        }
        LaunchedEffect(campusMessage) {
            campusMessage?.let {
                snackbarHostState.showSnackbar(it)
                campusViewModel.consumeToast()
            }
        }

        // Keep PortalViewModel Admin session synchronized when PIN-verified UnifiedRole changes
        LaunchedEffect(activeRole) {
            if (activeRole == UnifiedRole.ADMIN && currentAdmin == null) {
                portalViewModel.activateVerifiedAdminSession()
            } else if (activeRole != UnifiedRole.ADMIN && currentAdmin != null) {
                portalViewModel.signOutAdmin()
            }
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

        val openMapWithDestination: (String?) -> Unit = { bldgId ->
            if (!bldgId.isNullOrBlank()) {
                campusViewModel.setEndBuilding(bldgId)
            }
            navigateTopLevel(ROUTE_MAP)
        }

        val showStudentAssistantFab = currentRoute != ROUTE_ADMIN && currentRoute != ROUTE_MAP

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 680.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    Column {
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                titleContentColor = MaterialTheme.colorScheme.onSurface
                            ),
                            title = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_campusvoice_logo_1796925815400),
                                        contentDescription = stringResource(R.string.cd_portal_logo),
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                    Column {
                                        Text(
                                            text = stringResource(R.string.app_name),
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = "Smart Campus & Feedback Hub",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            },
                            actions = {
                                // PIN-Gated Staff Access Action (shows elevated role badge when authenticated)
                                val roleIcon = when (activeRole) {
                                    UnifiedRole.STUDENT -> Icons.Filled.Lock
                                    UnifiedRole.ORGANIZER -> Icons.Filled.Event
                                    UnifiedRole.ADMIN -> Icons.Filled.AdminPanelSettings
                                }
                                val roleLabel = when (activeRole) {
                                    UnifiedRole.STUDENT -> "Staff PIN"
                                    UnifiedRole.ORGANIZER -> "Organizer"
                                    UnifiedRole.ADMIN -> "Admin"
                                }
                                Surface(
                                    onClick = { showRoleSwitcher = true },
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (activeRole == UnifiedRole.STUDENT) {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    } else {
                                        MaterialTheme.colorScheme.primaryContainer
                                    },
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.testTag("top_role_switcher_pill")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = roleIcon,
                                            contentDescription = stringResource(R.string.cd_switch_role),
                                            tint = if (activeRole == UnifiedRole.STUDENT) {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            } else {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            },
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = roleLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (activeRole == UnifiedRole.STUDENT) {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            } else {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            }
                                        )
                                    }
                                }
                                Spacer(Modifier.width(4.dp))
                                IconButton(
                                    onClick = { portalViewModel.toggleThemeMode(isDarkTheme) },
                                    modifier = Modifier.testTag("toggle_theme_button")
                                ) {
                                    Icon(
                                        imageVector = if (isDarkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                                        contentDescription = stringResource(R.string.cd_toggle_theme)
                                    )
                                }
                            }
                        )

                        // Clean Top View Switcher Bar for rapid view switching across all hubs & anonymous portal tools
                        Surface(color = MaterialTheme.colorScheme.surface) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                TopQuickSwitchChip("Home", currentRoute == ROUTE_DASHBOARD) { navigateTopLevel(ROUTE_DASHBOARD) }
                                TopQuickSwitchChip("Campus Map", currentRoute == ROUTE_MAP) { navigateTopLevel(ROUTE_MAP) }
                                TopQuickSwitchChip("Emergency Hub", currentRoute == ROUTE_SAFETY) { navigateTopLevel(ROUTE_SAFETY) }
                                TopQuickSwitchChip("Events", currentRoute == ROUTE_CAMPUS && campusModuleInitialTab == 0) {
                                    campusModuleInitialTab = 0
                                    navigateTopLevel(ROUTE_CAMPUS)
                                }
                                TopQuickSwitchChip("Lost & Found", currentRoute == ROUTE_CAMPUS && campusModuleInitialTab == 1) {
                                    campusModuleInitialTab = 1
                                    navigateTopLevel(ROUTE_CAMPUS)
                                }
                                TopQuickSwitchChip("Q&A", currentRoute == ROUTE_CAMPUS && campusModuleInitialTab == 2) {
                                    campusModuleInitialTab = 2
                                    navigateTopLevel(ROUTE_CAMPUS)
                                }
                                TopQuickSwitchChip("Complaints Portal", currentRoute == ROUTE_PORTAL) { navigateTopLevel(ROUTE_PORTAL) }
                                TopQuickSwitchChip("Submit Report", currentRoute == ROUTE_SUBMIT) { navigateTopLevel(ROUTE_SUBMIT) }
                                TopQuickSwitchChip("Track Status", currentRoute == ROUTE_TRACK) { navigateTopLevel(ROUTE_TRACK) }
                                TopQuickSwitchChip("Admin", currentRoute == ROUTE_ADMIN) { navigateTopLevel(ROUTE_ADMIN) }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                },
                bottomBar = {
                    if (!useNavRail) {
                        NavigationBar(
                            windowInsets = WindowInsets.navigationBars,
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            mainDestinations.forEach { dest ->
                                val selected = currentRoute == dest.route ||
                                    (dest.route == ROUTE_PORTAL && currentRoute in listOf(ROUTE_SUBMIT, ROUTE_TRACK, ROUTE_ADMIN))
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(dest.labelRes)) },
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }
                },
                floatingActionButton = {
                    if (showStudentAssistantFab) {
                        ExtendedFloatingActionButton(
                            onClick = { portalViewModel.setChatbotOpen(true) },
                            icon = {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = stringResource(R.string.cd_ai_assistant)
                                )
                            },
                            text = { Text("Ask AI") },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("floating_ai_assistant_fab")
                        )
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavRail) {
                        NavigationRail(
                            modifier = Modifier.fillMaxHeight(),
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            mainDestinations.forEach { dest ->
                                val selected = currentRoute == dest.route ||
                                    (dest.route == ROUTE_PORTAL && currentRoute in listOf(ROUTE_SUBMIT, ROUTE_TRACK, ROUTE_ADMIN))
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(dest.labelRes)) },
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_DASHBOARD,
                        modifier = Modifier.weight(1f)
                    ) {
                        composable(ROUTE_DASHBOARD) {
                            CampusHomeDashboardScreen(
                                activeRole = activeRole,
                                buildings = buildings,
                                rooms = rooms,
                                recentDestinationIds = recentDestinationIds,
                                frequentVisitCounts = frequentVisitCounts,
                                events = events,
                                lostFoundItems = lostFoundItems,
                                announcements = announcements,
                                onOpenMapWithDestination = openMapWithDestination,
                                onOpenSafetyHub = { navigateTopLevel(ROUTE_SAFETY) },
                                onQuickEmergencyRoute = { findMedical ->
                                    campusViewModel.navigateToNearestEmergency(findMedical)
                                    navigateTopLevel(ROUTE_MAP)
                                },
                                onOpenEvents = {
                                    campusModuleInitialTab = 0
                                    navigateTopLevel(ROUTE_CAMPUS)
                                },
                                onOpenLostFound = {
                                    campusModuleInitialTab = 1
                                    navigateTopLevel(ROUTE_CAMPUS)
                                },
                                onOpenAnonymousPortal = { navigateTopLevel(ROUTE_PORTAL) }
                            )
                        }

                        composable(ROUTE_MAP) {
                            CampusMapScreen(
                                buildings = buildings,
                                rooms = rooms,
                                pathways = pathways,
                                navState = navState,
                                routes = computedRoutes,
                                gpsState = gpsState,
                                hasLocationPermission = campusViewModel::hasLocationPermission,
                                onSelectStart = campusViewModel::setStartBuilding,
                                onSelectEnd = campusViewModel::setEndBuilding,
                                onSwapLocations = campusViewModel::swapStartAndEnd,
                                onToggleAccessibility = campusViewModel::toggleAccessibilityMode,
                                onSelectRouteIndex = campusViewModel::selectRouteIndex,
                                onRecalculateRoute = campusViewModel::recalculateRoute,
                                onStartGps = campusViewModel::startGpsNavigation,
                                onPauseGps = campusViewModel::pauseGpsNavigation,
                                onStopGps = campusViewModel::stopGpsNavigation,
                                onLocationPermissionDenied = campusViewModel::onLocationPermissionDenied,
                                onSelectIndoorBuilding = campusViewModel::selectIndoorBuilding,
                                onSelectRoomCategory = campusViewModel::selectRoomCategory,
                                onRoomSearchChange = campusViewModel::updateRoomSearchQuery
                            )
                        }

                        composable(ROUTE_CAMPUS) {
                            CampusModulesHubScreen(
                                initialTab = campusModuleInitialTab,
                                activeRole = activeRole,
                                buildings = buildings,
                                events = events,
                                qaItems = qaItems,
                                lostFoundItems = lostFoundItems,
                                onRouteToBuilding = { bldgId -> openMapWithDestination(bldgId) },
                                onSaveEvent = campusViewModel::saveEvent,
                                onDeleteEvent = campusViewModel::deleteEvent,
                                onSubmitQa = campusViewModel::submitQa,
                                onReplyQa = campusViewModel::replyQa,
                                onReportLostFound = campusViewModel::reportLostFound,
                                onContactRequest = campusViewModel::submitProtectedContactRequest,
                                onModerateLostFound = campusViewModel::moderateLostFoundStatus,
                                onOpenRoleSwitcher = { showRoleSwitcher = true }
                            )
                        }

                        composable(ROUTE_SAFETY) {
                            EmergencySafetyHubScreen(
                                buildings = buildings,
                                contacts = emergencyContacts,
                                announcements = announcements,
                                onNavigateToNearestEmergency = { findMedical ->
                                    campusViewModel.navigateToNearestEmergency(findMedical)
                                    navigateTopLevel(ROUTE_MAP)
                                },
                                onNavigateToBuilding = { bldgId -> openMapWithDestination(bldgId) }
                            )
                        }

                        // Preserved Anonymous Student Complaint & Academic Feedback Portal
                        composable(ROUTE_PORTAL) {
                            StudentHomeScreen(
                                faqs = faqs,
                                onNavigateToSubmit = { category ->
                                    if (!category.isNullOrBlank()) {
                                        portalViewModel.preselectCategory(category)
                                    }
                                    navigateTopLevel(ROUTE_SUBMIT)
                                },
                                onNavigateToTrack = { navigateTopLevel(ROUTE_TRACK) },
                                onOpenAssistant = { portalViewModel.setChatbotOpen(true) }
                            )
                        }

                        composable(ROUTE_SUBMIT) {
                            ComplaintSubmissionScreen(
                                draft = draft,
                                submissionState = submissionState,
                                onUpdateDraft = portalViewModel::updateDraft,
                                onSubmitConfirmed = portalViewModel::submitComplaint,
                                onResetForm = portalViewModel::resetSubmissionForm,
                                onTrackGeneratedCode = { code ->
                                    portalViewModel.lookupTrackingCode(code)
                                    navigateTopLevel(ROUTE_TRACK)
                                },
                                onShowMessage = portalViewModel::showMessage
                            )
                        }

                        composable(ROUTE_TRACK) {
                            ComplaintTrackingScreen(
                                trackingQuery = trackingQuery,
                                activeTrackingCode = activeTrackingCode,
                                trackedDetails = trackedComplaint,
                                studentNotifications = studentNotifications,
                                savedTrackingCodes = savedTrackingCodes,
                                onQueryChange = portalViewModel::updateTrackingQuery,
                                onLookup = portalViewModel::lookupTrackingCode,
                                onClearBookmarks = portalViewModel::clearSavedTrackingBookmarks
                            )
                        }

                        composable(ROUTE_ADMIN) {
                            AdminPortalScreen(
                                currentAdmin = currentAdmin,
                                loginError = adminLoginError,
                                filter = adminFilter,
                                complaints = filteredAdminComplaints,
                                analytics = analytics,
                                selectedDetails = selectedAdminDetails,
                                complaintAnalysis = complaintAnalysis,
                                isAnalyzingComplaint = isAnalyzingComplaint,
                                institutionalInsights = institutionalInsights,
                                isGeneratingInsights = isGeneratingInsights,
                                faqs = faqs,
                                adminNotifications = adminNotifications,
                                auditLogs = auditLogs,
                                onSignIn = { accountId, passcode ->
                                    portalViewModel.signInAdmin(accountId, passcode) {
                                        campusViewModel.activateVerifiedAdminRole()
                                    }
                                },
                                onSignOut = {
                                    portalViewModel.signOutAdmin()
                                    campusViewModel.resetToStudentRole()
                                },
                                onUpdateFilter = portalViewModel::updateAdminFilter,
                                onResetFilters = portalViewModel::resetAdminFilters,
                                onSelectComplaint = portalViewModel::selectAdminComplaint,
                                onUpdateStatus = portalViewModel::updateComplaintStatus,
                                onUpdateTriage = portalViewModel::updateComplaintTriage,
                                onAddInternalNote = portalViewModel::addInternalNote,
                                onAnalyzeComplaint = portalViewModel::analyzeSelectedComplaint,
                                onGenerateInsights = portalViewModel::generateAnalyticsInsights,
                                onSaveFaq = portalViewModel::saveFaq,
                                onDeleteFaq = portalViewModel::deleteFaq,
                                onMarkNotificationsRead = portalViewModel::markAdminNotificationsRead,
                                onBuildCsvExport = portalViewModel::buildCsvExport,
                                campusAdminContent = {
                                    AdminCampusControlsTab(
                                        buildings = buildings,
                                        rooms = rooms,
                                        pathways = pathways,
                                        announcements = announcements,
                                        emergencyContacts = emergencyContacts,
                                        lostFoundItems = lostFoundItems,
                                        onUpdateFloorPlan = campusViewModel::updateBuildingFloorPlan,
                                        onSaveRoom = campusViewModel::saveRoomLabel,
                                        onDeleteRoom = campusViewModel::deleteRoomLabel,
                                        onTogglePathwayBlocked = campusViewModel::togglePathwayBlocked,
                                        onPublishAnnouncement = campusViewModel::publishAnnouncement,
                                        onDeleteAnnouncement = campusViewModel::deleteAnnouncement,
                                        onSaveEmergencyContact = campusViewModel::saveEmergencyContact,
                                        onDeleteEmergencyContact = campusViewModel::deleteEmergencyContact,
                                        onModerateLostFound = campusViewModel::moderateLostFoundStatus
                                    )
                                }
                            )
                        }
                    }
                }
            }

            if (chatbotState.isOpen) {
                StudentAssistantSheet(
                    state = chatbotState,
                    onDismiss = { portalViewModel.setChatbotOpen(false) },
                    onSendMessage = portalViewModel::sendChatMessage
                )
            }

            if (showRoleSwitcher) {
                RoleSwitcherDialog(
                    currentRole = activeRole,
                    error = roleAuthError,
                    onDismiss = {
                        campusViewModel.clearRoleError()
                        showRoleSwitcher = false
                    },
                    onSwitchRole = { target, pin, onSuccess ->
                        campusViewModel.switchRoleWithPin(target, pin, onSuccess)
                    }
                )
            }
        }
    }
}

@Composable
private fun TopQuickSwitchChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, style = MaterialTheme.typography.labelMedium) }
    )
}
