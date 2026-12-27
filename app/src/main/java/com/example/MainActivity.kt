package com.example

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.FirestoreRailRelayRepository
import com.example.data.IndianStations
import com.example.ui.AppTab
import com.example.ui.RailRelayUiState
import com.example.ui.RailRelayViewModel
import com.example.ui.components.CloudAccountDialog
import com.example.ui.screens.AlertsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BookedPassSuccessDialog
import com.example.ui.screens.LiveBoardScreen
import com.example.ui.screens.MyTripsScreen
import com.example.ui.screens.ReleaseTicketScreen
import com.example.ui.screens.TicketDetailScreen
import com.example.ui.screens.saveRecentAccount
import com.example.ui.screens.signOutFromRailRelay
import com.example.ui.theme.RailRelayTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            RailRelayTheme {
                RailRelayAuthRoot()
            }
        }
    }
}

@Composable
private fun RailRelayAuthRoot() {
    val context = LocalContext.current
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var showDevNotice by rememberSaveable { mutableStateOf(true) }

    val firstLaunchPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    LaunchedEffect(showDevNotice) {
        if (!showDevNotice) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val alreadyPrompted = prefs.getBoolean(KEY_PROMPTED_LOCATION, false)
            if (!alreadyPrompted && !IndianStations.hasCoarseLocationPermission(context)) {
                prefs.edit().putBoolean(KEY_PROMPTED_LOCATION, true).apply()
                firstLaunchPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
            } else if (!alreadyPrompted) {
                prefs.edit().putBoolean(KEY_PROMPTED_LOCATION, true).apply()
            }
        }
    }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            auth.currentUser?.let { signedIn ->
                saveRecentAccount(context, signedIn.email, signedIn.displayName)
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        key(user.uid) {
            val viewModel: RailRelayViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        RailRelayViewModel(
                            repository = FirestoreRailRelayRepository(db),
                            currentUserId = user.uid,
                            currentUserDisplayName = user.displayName ?: "Traveler",
                            currentUserEmail = user.email.orEmpty()
                        )
                    }
                }
            )
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            RailRelayAppShell(
                uiState = uiState,
                viewModel = viewModel
            )
        }
    }

    if (showDevNotice) {
        DevelopmentNoticeDialog(onDismiss = { showDevNotice = false })
    }
}

@Composable
private fun DevelopmentNoticeDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(MaterialTheme.colorScheme.secondaryContainer, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.RateReview,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        },
        title = {
            Text(
                text = stringResource(R.string.dev_notice_title),
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Text(
                text = stringResource(R.string.dev_notice_message),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.testTag("dev_notice_dismiss_button")
            ) {
                Text(stringResource(R.string.dev_notice_button))
            }
        }
    )
}

private data class NavDestination(
    val tab: AppTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val appDestinations = listOf(
    NavDestination(
        tab = AppTab.BOARD,
        labelRes = R.string.nav_board,
        selectedIcon = Icons.Rounded.Explore,
        unselectedIcon = Icons.Outlined.Explore,
        testTag = "nav_board"
    ),
    NavDestination(
        tab = AppTab.RELEASE,
        labelRes = R.string.nav_release,
        selectedIcon = Icons.Rounded.AddCircle,
        unselectedIcon = Icons.Outlined.AddCircleOutline,
        testTag = "nav_release"
    ),
    NavDestination(
        tab = AppTab.TRIPS,
        labelRes = R.string.nav_trips,
        selectedIcon = Icons.Rounded.ConfirmationNumber,
        unselectedIcon = Icons.Outlined.ConfirmationNumber,
        testTag = "nav_trips"
    ),
    NavDestination(
        tab = AppTab.ALERTS,
        labelRes = R.string.nav_alerts,
        selectedIcon = Icons.Rounded.Notifications,
        unselectedIcon = Icons.Outlined.Notifications,
        testTag = "nav_alerts"
    )
)

@Composable
private fun RailRelayAppShell(
    uiState: RailRelayUiState,
    viewModel: RailRelayViewModel
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    if (uiState.showAccountDialog) {
        CloudAccountDialog(
            displayName = uiState.userDisplayName,
            email = uiState.userEmail,
            updateStatus = uiState.updateStatus,
            onCheckForUpdates = viewModel::checkForUpdates,
            onOpenUpdateUrl = { url ->
                if (url.startsWith("https://") || url.startsWith("market://")) {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                    }.onFailure {
                        viewModel.showMessage("Could not open update link.")
                    }
                }
            },
            onDismiss = { viewModel.setShowAccountDialog(false) },
            onAddSampleDepartures = { viewModel.addSampleDepartures() },
            onSignOut = {
                viewModel.setShowAccountDialog(false)
                signOutFromRailRelay(credentialManager, scope)
            }
        )
    }

    val bookedTicket = uiState.recentlyBookedTicket
    val bookedPassCode = uiState.recentlyBookedPassCode
    if (bookedTicket != null && bookedPassCode != null) {
        BookedPassSuccessDialog(
            ticket = bookedTicket,
            passCode = bookedPassCode,
            onViewPass = { viewModel.openBookedPassFromSuccess() },
            onDismiss = { viewModel.dismissBookedSuccess() }
        )
    }

    val detailTicket = uiState.selectedTicketDetail
    if (detailTicket != null) {
        TicketDetailScreen(
            ticket = detailTicket,
            defaultPassengerName = uiState.userDisplayName,
            onBack = { viewModel.closeTicketDetail() },
            onConfirmBooking = { ticket, name, phone, idType ->
                viewModel.bookTicket(ticket, name, phone, idType)
            }
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp
                    ) {
                        appDestinations.forEach { dest ->
                            val selected = uiState.selectedTab == dest.tab
                            val badgeCount = when (dest.tab) {
                                AppTab.TRIPS -> uiState.bookedTickets.size
                                AppTab.ALERTS -> uiState.activeAlertMatchesTotal
                                else -> 0
                            }
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (badgeCount > 0) {
                                                Badge { Text(badgeCount.toString()) }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes)
                                        )
                                    }
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag(dest.testTag)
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
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        appDestinations.forEach { dest ->
                            val selected = uiState.selectedTab == dest.tab
                            val badgeCount = when (dest.tab) {
                                AppTab.TRIPS -> uiState.bookedTickets.size
                                AppTab.ALERTS -> uiState.activeAlertMatchesTotal
                                else -> 0
                            }
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (badgeCount > 0) {
                                                Badge { Text(badgeCount.toString()) }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes)
                                        )
                                    }
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    AnimatedContent(
                        targetState = uiState.selectedTab,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "tab_content",
                        modifier = Modifier.widthIn(max = 760.dp)
                    ) { tab ->
                        when (tab) {
                            AppTab.BOARD -> LiveBoardScreen(
                                uiState = uiState,
                                onSearchChanged = viewModel::updateSearchQuery,
                                onClassSelected = viewModel::selectClassFilter,
                                onWindowSelected = viewModel::selectWindowFilter,
                                onTicketsNeededSelected = viewModel::selectTicketsNeeded,
                                onToggleForNeedy = viewModel::toggleOnlyForNeedy,
                                onTicketClick = viewModel::openTicketDetail,
                                onClearFilters = viewModel::clearBoardFilters,
                                onOpenAccountDialog = { viewModel.setShowAccountDialog(true) },
                                onOpenUpdates = {
                                    viewModel.setShowAccountDialog(true)
                                    viewModel.checkForUpdates()
                                },
                                onCreateAlertShortcut = {
                                    viewModel.selectTab(AppTab.ALERTS)
                                    viewModel.setShowAddAlertDialog(true)
                                },
                                onShowMessage = viewModel::showMessage
                            )
                            AppTab.RELEASE -> ReleaseTicketScreen(
                                defaultSellerName = uiState.userDisplayName,
                                onPublishTicket = viewModel::releaseTicket
                            )
                            AppTab.TRIPS -> MyTripsScreen(
                                uiState = uiState,
                                onSubTabSelected = viewModel::selectTripsSubTab,
                                onBrowseBoard = { viewModel.selectTab(AppTab.BOARD) },
                                onReleaseNow = { viewModel.selectTab(AppTab.RELEASE) },
                                onCancelAndRerelease = viewModel::cancelAndRerelease,
                                onWithdrawListing = viewModel::withdrawListing,
                                onRelistTicket = viewModel::relistTicket
                            )
                            AppTab.ALERTS -> AlertsScreen(
                                uiState = uiState,
                                onOpenAddDialog = { viewModel.setShowAddAlertDialog(true) },
                                onDismissAddDialog = { viewModel.setShowAddAlertDialog(false) },
                                onSaveAlert = viewModel::addAlert,
                                onToggleAlert = viewModel::toggleAlert,
                                onDeleteAlert = viewModel::deleteAlert,
                                onViewMatches = viewModel::applyAlertFilterToBoard
                            )
                        }
                    }
                }
            }
        }
    }
}

private const val PREFS_NAME = "railrelay_prefs"
private const val KEY_PROMPTED_LOCATION = "prompted_location_permission"

