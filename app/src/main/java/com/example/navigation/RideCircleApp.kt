package com.example.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import androidx.annotation.StringRes
import com.example.R
import com.example.data.FeedPost
import com.example.data.NotificationType
import com.example.hardware.NativeIntents
import com.example.store.RideCircleStore
import com.example.ui.components.EmptyStateView
import com.example.ui.components.RideMotion
import com.example.ui.i18n.localizedString
import com.example.ui.screens.*
import com.example.ui.theme.*
import kotlinx.coroutines.flow.collectLatest

private data class BottomNavTab(
    val route: String,
    @StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val bottomTabs = listOf(
    BottomNavTab(Routes.HOME, R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home),
    BottomNavTab(Routes.RIDES, R.string.nav_rides, Icons.Filled.Route, Icons.Outlined.Route),
    BottomNavTab(Routes.GROUPS, R.string.nav_groups, Icons.Filled.Groups, Icons.Outlined.Groups),
    BottomNavTab(Routes.STORE, R.string.nav_store, Icons.Filled.Storefront, Icons.Outlined.Storefront),
    BottomNavTab(Routes.PROFILE, R.string.nav_profile, Icons.Filled.Person, Icons.Outlined.Person)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RideCircleApp(
    store: RideCircleStore = viewModel(),
    incomingQrPayload: String? = null,
    onConsumeIncomingQr: () -> Unit = {},
    onSignOut: () -> Unit = {}
) {
    val state by store.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val navController = rememberNavController()
    var showCreateSheet by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        store.toastEvents.collectLatest { msg ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
        }
    }

    LaunchedEffect(incomingQrPayload, state.hasCompletedOnboarding) {
        if (incomingQrPayload != null && state.hasCompletedOnboarding) {
            navController.navigate(Routes.qrScanner(incomingQrPayload))
            onConsumeIncomingQr()
        }
    }

    if (!state.hasCompletedOnboarding) {
        Box(modifier = Modifier.fillMaxSize()) {
            OnboardingScreen(
                groups = state.groups,
                onFinish = { style, groupIds, detectedCity ->
                    store.completeOnboarding(style, groupIds, detectedCity)
                }
            )
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(16.dp)
            )
        }
        return
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val bottomTabRoutes = remember { bottomTabs.map { it.route }.toSet() }
    val showBottomBar = currentRoute in bottomTabRoutes

    fun navigateTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val fabRotation by animateFloatAsState(
        targetValue = if (showCreateSheet) 45f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "fab_rotation"
    )

    Scaffold(
        containerColor = AsphaltBlack,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = ElevatedCardHigh,
                    contentColor = TextPrimary,
                    actionColor = RideOrangeBright,
                    shape = RoundedCornerShape(14.dp)
                )
            }
        },
        floatingActionButton = {
            AnimatedVisibility(
                visible = showBottomBar,
                enter = RideMotion.fabEnter,
                exit = RideMotion.fabExit
            ) {
                FloatingActionButton(
                    onClick = { showCreateSheet = true },
                    containerColor = RideOrange,
                    contentColor = Color.White,
                    shape = CircleShape,
                    modifier = Modifier.testTag("global_create_fab")
                ) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = "Create",
                        modifier = Modifier.graphicsLayer { rotationZ = fabRotation }
                    )
                }
            }
        },
        bottomBar = {
            AnimatedVisibility(
                visible = showBottomBar,
                enter = RideMotion.bottomBarEnter,
                exit = RideMotion.bottomBarExit
            ) {
                NavigationBar(
                    containerColor = CharcoalSurface,
                    tonalElevation = 0.dp
                ) {
                    bottomTabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        val iconScale by animateFloatAsState(
                            targetValue = if (selected) 1.12f else 1f,
                            animationSpec = RideMotion.snappySpring,
                            label = "tab_icon_scale_${tab.route}"
                        )
                        val tabLabel = localizedString(tab.labelRes)
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateTab(tab.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tabLabel,
                                    modifier = Modifier.graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    }
                                )
                            },
                            label = {
                                Text(tabLabel, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = RideOrange,
                                selectedTextColor = RideOrange,
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary,
                                indicatorColor = RideOrangeDim
                            ),
                            modifier = Modifier.testTag("tab_${tab.route}")
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = if (showBottomBar) innerPadding.calculateBottomPadding() else 0.dp)
        ) {
            NavHost(
                navController = navController,
                startDestination = Routes.HOME,
                enterTransition = {
                    val isTabSwitch = initialState.destination.route in bottomTabRoutes &&
                        targetState.destination.route in bottomTabRoutes
                    if (isTabSwitch) RideMotion.tabFadeEnter else RideMotion.detailEnter
                },
                exitTransition = {
                    val isTabSwitch = initialState.destination.route in bottomTabRoutes &&
                        targetState.destination.route in bottomTabRoutes
                    if (isTabSwitch) RideMotion.tabFadeExit else RideMotion.detailExit
                },
                popEnterTransition = {
                    val isTabSwitch = initialState.destination.route in bottomTabRoutes &&
                        targetState.destination.route in bottomTabRoutes
                    if (isTabSwitch) RideMotion.tabFadeEnter else RideMotion.detailPopEnter
                },
                popExitTransition = {
                    val isTabSwitch = initialState.destination.route in bottomTabRoutes &&
                        targetState.destination.route in bottomTabRoutes
                    if (isTabSwitch) RideMotion.tabFadeExit else RideMotion.detailPopExit
                }
            ) {
                composable(Routes.HOME) {
                    HomeFeedScreen(
                        state = state,
                        onSelectGroupFilter = store::selectHomeGroupFilter,
                        onToggleLike = store::toggleLikePost,
                        onToggleSave = store::toggleSavePost,
                        onAddComment = store::addCommentToPost,
                        onEditPostCaption = store::editPostCaption,
                        onDeletePost = store::deletePost,
                        onDeleteComment = store::deleteComment,
                        onSharePost = { store.showToast("Shared post from ${it.location}") },
                        onOpenRiderProfile = { rid ->
                            if (rid == state.currentUserId) navigateTab(Routes.PROFILE)
                            else navController.navigate(Routes.riderProfile(rid))
                        },
                        onOpenTravelogue = { tid -> navController.navigate(Routes.travelogueReader(tid)) },
                        onOpenExplore = { navController.navigate(Routes.EXPLORE) },
                        onOpenSearch = { navController.navigate(Routes.SEARCH) },
                        onOpenNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                        onOpenQrScanner = { navController.navigate(Routes.qrScanner()) },
                        onOpenDirectMessages = { navController.navigate(Routes.DIRECT_MESSAGES) },
                        onOpenAiStudio = { navController.navigate(Routes.aiStudio(0)) },
                        onOpenSavedHub = { navController.navigate(Routes.SAVED_HUB) },
                        onOpenSafetyIce = { navController.navigate(Routes.SAFETY_ICE) },
                        onOpenReminderTarget = { target ->
                            if (target == "gear") {
                                navController.navigate(Routes.GEAR)
                            } else {
                                val firstVehicle = state.vehicles.firstOrNull { it.ownerId == state.currentUserId }
                                if (firstVehicle != null) navController.navigate(Routes.vehicleDetail(firstVehicle.id))
                                else navigateTab(Routes.PROFILE)
                            }
                        },
                        onOpenCreatePost = { navController.navigate(Routes.CREATE_POST) },
                        onOpenLinkedRoute = { route -> navController.navigate(route) },
                        onDismissAnnouncement = store::dismissAnnouncement,
                        onRetrySync = store::syncNow
                    )
                }

                composable(Routes.RIDES) {
                    RidesScreen(
                        state = state,
                        onSelectGroupFilter = store::selectRidesGroupFilter,
                        onOpenRideDetail = { rid -> navController.navigate(Routes.rideDetail(rid)) },
                        onOpenCreateRide = { navController.navigate(Routes.CREATE_RIDE) },
                        onOpenAiPlanner = { navController.navigate(Routes.aiStudio(0)) }
                    )
                }

                composable(Routes.GROUPS) {
                    GroupsScreen(
                        state = state,
                        onOpenGroupDetail = { gid -> navController.navigate(Routes.groupDetail(gid)) },
                        onJoinOrRequestGroup = store::joinOrRequestGroup,
                        onOpenCreateGroup = { navController.navigate(Routes.groupForm()) },
                        onCopyQr = { store.showToast("Group QR link copied!") },
                        onPreviewQr = { payload -> navController.navigate(Routes.qrScanner(payload)) }
                    )
                }

                composable(Routes.STORE) {
                    GaragesDirectoryScreen(
                        state = state,
                        onBack = null,
                        isMainTab = true,
                        onOpenGarageProfile = { gid -> navController.navigate(Routes.garageProfile(gid)) },
                        onOpenAddGarage = { navController.navigate(Routes.partnerForm()) },
                        onOpenBusinessHub = { navController.navigate(Routes.BUSINESS_HUB) },
                        onOpenBookingsCart = { navController.navigate(Routes.myBookingsCart(0)) },
                        onRefreshPartners = store::refreshApprovedPartnersFromCloud,
                        onShowToast = store::showToast
                    )
                }

                composable(Routes.GARAGE) {
                    GarageScreen(
                        state = state,
                        onOpenVehicleDetail = { vid -> navController.navigate(Routes.vehicleDetail(vid)) },
                        onOpenAddVehicle = { navController.navigate(Routes.vehicleForm()) },
                        onOpenGear = { navController.navigate(Routes.GEAR) },
                        onOpenAccessories = { navController.navigate(Routes.ACCESSORIES) },
                        onOpenAnalytics = { navController.navigate(Routes.GARAGE_ANALYTICS) },
                        onCopyQr = { store.showToast("Vehicle QR link copied!") },
                        onPreviewQr = { payload -> navController.navigate(Routes.qrScanner(payload)) }
                    )
                }

                composable(Routes.PROFILE) {
                    ProfileScreen(
                        rider = state.currentUser,
                        state = state,
                        isCurrentUser = true,
                        onBack = null,
                        onFollowToggle = {},
                        onMessageRider = { rid -> navController.navigate(Routes.dmThread(rid)) },
                        onEditProfile = { navController.navigate(Routes.EDIT_PROFILE) },
                        onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                        onOpenVehicle = { vid -> navController.navigate(Routes.vehicleDetail(vid)) },
                        onOpenAddVehicle = { navController.navigate(Routes.vehicleForm()) },
                        onOpenGear = { navController.navigate(Routes.GEAR) },
                        onOpenAddGear = { navController.navigate(Routes.gearForm()) },
                        onEditGear = { gid -> navController.navigate(Routes.gearForm(gid)) },
                        onDeleteGear = store::removeGearItem,
                        onOpenGearDetail = { gid -> navController.navigate(Routes.gearDetail(gid)) },
                        onOpenAccessories = { navController.navigate(Routes.ACCESSORIES) },
                        onOpenGroup = { gid -> navController.navigate(Routes.groupDetail(gid)) },
                        onOpenTravelogue = { tid -> navController.navigate(Routes.travelogueReader(tid)) },
                        onOpenAchievements = { navController.navigate(Routes.ACHIEVEMENTS) },
                        onReportAndBlock = { _, _ -> },
                        onCopyQr = { store.showToast("Rider QR pass copied!") },
                        onPreviewQr = { payload -> navController.navigate(Routes.qrScanner(payload)) },
                        onOpenBusinessHub = { navController.navigate(Routes.BUSINESS_HUB) },
                        onOpenSafetyIce = { navController.navigate(Routes.SAFETY_ICE) },
                        onOpenAnalytics = { navController.navigate(Routes.GARAGE_ANALYTICS) },
                        onOpenBookingsCart = { navController.navigate(Routes.myBookingsCart(0)) },
                        onOpenSavedHub = { navController.navigate(Routes.SAVED_HUB) },
                        onOpenDirectMessages = { navController.navigate(Routes.DIRECT_MESSAGES) },
                        onOpenAiStudio = { navController.navigate(Routes.aiStudio(0)) },
                        onSaveSocialLinks = store::updateMySocialLinks,
                        onSaveBio = store::updateMyBio,
                        onUploadAvatar = { uri, cb -> store.uploadUserPhoto(uri, "avatar", state.currentUserId, cb) },
                        onUpdateAvatar = store::updateMyAvatar,
                        onOpenPost = { post ->
                            when {
                                isGearFeedPost(post) -> navController.navigate(Routes.gearPostDetail(post.id))
                                post.travelogueId != null -> navController.navigate(Routes.travelogueReader(post.travelogueId))
                                !post.linkedRoute.isNullOrBlank() -> navController.navigate(post.linkedRoute)
                                isAccessoryFeedPost(post) -> navController.navigate(Routes.accessoryPostDetail(post.id))
                                isVehicleFeedPost(post) -> navController.navigate(Routes.vehiclePostDetail(post.id))
                            }
                        }
                    )
                }

                composable(Routes.EXPLORE) {
                    ExploreScreen(
                        state = state,
                        onBack = { navController.popBackStack() },
                        onOpenEvents = { navController.navigate(Routes.EVENTS) },
                        onOpenMarketplace = { navController.navigate(Routes.MARKETPLACE) },
                        onOpenGarages = { navController.navigate(Routes.GARAGES_DIRECTORY) },
                        onOpenLeaderboard = { navController.navigate(Routes.LEADERBOARD) },
                        onOpenAchievements = { navController.navigate(Routes.ACHIEVEMENTS) },
                        onOpenTravelogue = { tid -> navController.navigate(Routes.travelogueReader(tid)) },
                        onOpenClubMerch = { navController.navigate(Routes.CLUB_MERCH) },
                        onOpenBusinessHub = { navController.navigate(Routes.BUSINESS_HUB) },
                        onOpenAiStudio = { navController.navigate(Routes.aiStudio(0)) },
                        onOpenSafetyIce = { navController.navigate(Routes.SAFETY_ICE) },
                        onOpenAnalytics = { navController.navigate(Routes.GARAGE_ANALYTICS) },
                        onOpenBookingsCart = { navController.navigate(Routes.myBookingsCart(0)) },
                        onOpenDirectMessages = { navController.navigate(Routes.DIRECT_MESSAGES) },
                        onOpenSavedHub = { navController.navigate(Routes.SAVED_HUB) }
                    )
                }

                composable(Routes.SEARCH) {
                    SearchScreen(
                        state = state,
                        onBack = { navController.popBackStack() },
                        onOpenRider = { rid -> navController.navigate(Routes.riderProfile(rid)) },
                        onOpenGroup = { gid -> navController.navigate(Routes.groupDetail(gid)) },
                        onOpenRide = { rid -> navController.navigate(Routes.rideDetail(rid)) },
                        onOpenGarage = { gid -> navController.navigate(Routes.garageProfile(gid)) }
                    )
                }

                composable(Routes.NOTIFICATIONS) {
                    NotificationsScreen(
                        state = state,
                        onBack = { navController.popBackStack() },
                        onMarkRead = store::markNotificationRead,
                        onMarkAllRead = store::markAllNotificationsRead,
                        onNavigateTarget = { type, targetId ->
                            when (type) {
                                NotificationType.RIDE -> targetId?.let { navController.navigate(Routes.rideDetail(it)) }
                                NotificationType.GROUP -> targetId?.let { navController.navigate(Routes.groupDetail(it)) }
                                NotificationType.COMMENT -> targetId?.let { navController.navigate(Routes.travelogueReader(it)) }
                                NotificationType.REMINDER -> {
                                    if (targetId == "gear") navController.navigate(Routes.GEAR)
                                    else targetId?.let { navController.navigate(Routes.vehicleDetail(it)) }
                                }
                                NotificationType.MARKETPLACE -> targetId?.let { navController.navigate(Routes.listingDetail(it)) }
                                NotificationType.EVENT -> targetId?.let { navController.navigate(Routes.eventDetail(it)) }
                            }
                        }
                    )
                }

                composable(Routes.CREATE_POST) {
                    CreatePostScreen(
                        groups = state.groups,
                        onBack = { navController.popBackStack() },
                        onSubmit = store::createPost,
                        onUploadPhoto = store::uploadUserPhoto
                    )
                }

                composable(Routes.RIDE_DETAIL) { entry ->
                    val rideId = entry.arguments?.getString("rideId") ?: ""
                    val ride = state.rideById(rideId)
                    if (ride != null) {
                        RideDetailScreen(
                            ride = ride,
                            state = state,
                            onBack = { navController.popBackStack() },
                            onUpdateRsvp = { st -> store.updateRsvp(ride.id, st) },
                            onToggleChecklist = { chk -> store.toggleRideChecklist(ride.id, chk) },
                            onSendChat = { msg -> store.sendRideChat(ride.id, msg) },
                            onOpenLiveRide = { navController.navigate(Routes.liveRide(ride.id)) },
                            onOpenRideSummary = { navController.navigate(Routes.rideSummary(ride.id)) },
                            onOpenRideAlbum = { navController.navigate(Routes.rideAlbum(ride.id)) },
                            onOpenRider = { rid -> navController.navigate(Routes.riderProfile(rid)) },
                            onShowToast = store::showToast
                        )
                    } else {
                        MissingEntityScaffold("Ride not found") { navController.popBackStack() }
                    }
                }

                composable(Routes.CREATE_RIDE) {
                    CreateRideScreen(
                        groups = state.groups,
                        onBack = { navController.popBackStack() },
                        onCreate = store::createRide
                    )
                }

                composable(Routes.RIDE_SUMMARY) { entry ->
                    val ride = state.rideById(entry.arguments?.getString("rideId") ?: "")
                    if (ride != null) {
                        RideSummaryScreen(
                            ride = ride,
                            onBack = { navController.popBackStack() },
                            onWriteTravelogue = { navController.navigate(Routes.travelogueEditor(ride.id)) },
                            onOpenAlbum = { navController.navigate(Routes.rideAlbum(ride.id)) }
                        )
                    } else {
                        MissingEntityScaffold("Ride not found") { navController.popBackStack() }
                    }
                }

                composable(Routes.LIVE_RIDE) { entry ->
                    val ride = state.rideById(entry.arguments?.getString("rideId") ?: "")
                    if (ride != null) {
                        LiveRideScreen(
                            ride = ride,
                            state = state,
                            onBack = { navController.popBackStack() },
                            onTriggerSos = store::triggerLiveSos,
                            onClearSos = store::clearLiveSos,
                            onToggleFallingBehind = store::toggleFallingBehindDemo,
                            onOpenSafetyIce = { navController.navigate(Routes.SAFETY_ICE) },
                            onShowToast = store::showToast,
                            onStartLiveSession = { store.startLiveRideSession(ride.id) },
                            onStopLiveSession = { store.stopLiveRideSession(ride.id) },
                            onBroadcastLiveGps = { lat, lng, spd, st ->
                                store.broadcastLiveGpsPoint(ride.id, lat, lng, spd, st)
                            }
                        )
                    } else {
                        MissingEntityScaffold("Ride not found") { navController.popBackStack() }
                    }
                }

                composable(Routes.RIDE_ALBUM) { entry ->
                    val ride = state.rideById(entry.arguments?.getString("rideId") ?: "")
                    if (ride != null) {
                        RideAlbumScreen(
                            ride = ride,
                            onBack = { navController.popBackStack() },
                            onAddPhoto = { seed -> store.addPhotoToRideAlbum(ride.id, seed) },
                            onUploadPhoto = store::uploadUserPhoto
                        )
                    } else {
                        MissingEntityScaffold("Album not found") { navController.popBackStack() }
                    }
                }

                composable(Routes.GROUP_DETAIL) { entry ->
                    val group = state.groupById(entry.arguments?.getString("groupId") ?: "")
                    if (group != null) {
                        GroupDetailScreen(
                            group = group,
                            state = state,
                            onBack = { navController.popBackStack() },
                            onClearUnread = { store.clearGroupUnread(group.id) },
                            onJoinOrLeave = { store.joinOrRequestGroup(group.id) },
                            onApproveRequest = { rid, ok -> store.approveJoinRequest(group.id, rid, ok) },
                            onSendChat = { text -> store.sendGroupChat(group.id, text) },
                            onEditGroup = { navController.navigate(Routes.groupForm(group.id)) },
                            onOpenRide = { rid -> navController.navigate(Routes.rideDetail(rid)) },
                            onOpenRider = { rid -> navController.navigate(Routes.riderProfile(rid)) },
                            onShareInvite = { store.showToast("Invite QR link copied!") },
                            onPreviewQr = { payload -> navController.navigate(Routes.qrScanner(payload)) },
                            onBuyOrClaimMerch = store::buyOrClaimMerch,
                            onCreateMerch = { name, cat, av, price, sizes, stock, desc, note ->
                                store.createClubMerch(group.id, name, cat, av, price, sizes, stock, desc, note)
                            },
                            onCreatePoll = { question, options ->
                                store.createGroupPoll(group.id, question, options)
                            },
                            onVotePoll = store::voteInGroupPoll,
                            onAssignRole = { memberId, role ->
                                store.assignGroupRole(group.id, memberId, role)
                            }
                        )
                    } else {
                        MissingEntityScaffold("Group not found") { navController.popBackStack() }
                    }
                }

                composable(Routes.CLUB_MERCH) {
                    ClubMerchHubScreen(
                        state = state,
                        onBack = { navController.popBackStack() },
                        onOpenGroup = { gid -> navController.navigate(Routes.groupDetail(gid)) },
                        onBuyOrClaimMerch = store::buyOrClaimMerch
                    )
                }

                composable(
                    route = Routes.GROUP_FORM,
                    arguments = listOf(navArgument("groupId") { type = NavType.StringType; nullable = true; defaultValue = null })
                ) { entry ->
                    val gid = entry.arguments?.getString("groupId")
                    val editing = gid?.let { state.groupById(it) }
                    GroupFormScreen(
                        editingGroup = editing,
                        onBack = { navController.popBackStack() },
                        onSave = { name, city, type, privacy, desc, rules, socials ->
                            store.saveGroup(gid, name, city, type, privacy, desc, rules, socials)
                        }
                    )
                }

                composable(Routes.VEHICLE_DETAIL) { entry ->
                    val vehicleId = entry.arguments?.getString("vehicleId").orEmpty()
                    val v = state.vehicleById(vehicleId)
                    if (v != null) {
                        VehicleDetailScreen(
                            vehicle = v,
                            isOwner = v.ownerId == state.currentUserId,
                            garages = state.garages,
                            onBack = { navController.popBackStack() },
                            onEditVehicle = { navController.navigate(Routes.vehicleForm(v.id)) },
                            onOpenAddAccessory = { navController.navigate(Routes.accessoryForm(v.id)) },
                            onOpenAccessoryDetail = { accId -> navController.navigate(Routes.accessoryDetail(v.id, accId)) },
                            onRemoveAccessory = { accId -> store.removeVehicleAccessory(v.id, accId) },
                            onAddServiceLog = { t, w, o, c, n, city, ph, addr, sType, cName, cPhone, billUri, billLabel ->
                                store.addServiceLog(v.id, t, w, o, c, n, city, ph, addr, sType, cName, cPhone, billUri, billLabel)
                            },
                            onAddFuelLog = { o, l, c -> store.addFuelLog(v.id, o, l, c) },
                            onListForSale = {
                                store.prefillListingFromVehicle(v)
                                navController.navigate(Routes.CREATE_LISTING)
                            },
                            onCopyQr = { store.showToast("Vehicle QR link copied!") },
                            onPreviewQr = { payload -> navController.navigate(Routes.qrScanner(payload)) },
                            documents = state.documentsForVehicle(v.id),
                            bicycleLogs = state.bicycleLogsForVehicle(v.id),
                            onAddDocument = { type, title, refNo, expiry, uri, notes ->
                                store.addVehicleDocument(v.id, type, title, refNo, expiry, uri, notes)
                            },
                            onRemoveDocument = store::removeVehicleDocument,
                            onAddBicycleCareLog = { component, odo, fPsi, rPsi, elev, cadence, notes ->
                                store.addBicycleCareLog(
                                    vehicleId = v.id,
                                    component = component,
                                    odometerKm = odo,
                                    nextDueKm = odo + component.defaultIntervalKm,
                                    frontPsi = fPsi,
                                    rearPsi = rPsi,
                                    elevationGainM = elev,
                                    avgCadenceRpm = cadence,
                                    notes = notes
                                )
                            },
                            onUploadPhoto = store::uploadUserPhoto,
                            onOpenAiAdvisor = { navController.navigate(Routes.aiStudio(1, v.id)) }
                        )
                    } else {
                        val fallbackPost = state.posts.find {
                            it.linkedRoute.equals("vehicle_detail/$vehicleId", ignoreCase = true)
                        }
                        if (fallbackPost != null) {
                            val context = LocalContext.current
                            val authorName = state.riderById(fallbackPost.userId)?.name ?: "Rider"
                            VehiclePostDetailScreen(
                                post = fallbackPost,
                                state = state,
                                onBack = { navController.popBackStack() },
                                onOpenRiderProfile = { rid ->
                                    if (rid == state.currentUserId) navigateTab(Routes.PROFILE)
                                    else navController.navigate(Routes.riderProfile(rid))
                                },
                                onToggleLike = { store.toggleLikePost(fallbackPost.id) },
                                onToggleSave = { store.toggleSavePost(fallbackPost.id) },
                                onAddComment = { commentText -> store.addCommentToPost(fallbackPost.id, commentText) },
                                onDeleteComment = { commentId -> store.deleteComment(fallbackPost.id, commentId) },
                                onShare = {
                                    NativeIntents.shareText(
                                        context,
                                        "RideCircle Garage Post — ${fallbackPost.location}",
                                        "$authorName shared a garage update:\n${fallbackPost.caption}\n\nShared via RideCircle"
                                    )
                                    store.showToast("Shared garage post from ${fallbackPost.location}")
                                }
                            )
                        } else {
                            MissingEntityScaffold("Vehicle not found") { navController.popBackStack() }
                        }
                    }
                }

                composable(Routes.VEHICLE_POST_DETAIL) { entry ->
                    val postId = entry.arguments?.getString("postId") ?: ""
                    val post = state.posts.find { it.id == postId }
                    if (post != null) {
                        val context = LocalContext.current
                        val authorName = state.riderById(post.userId)?.name ?: "Rider"
                        VehiclePostDetailScreen(
                            post = post,
                            state = state,
                            onBack = { navController.popBackStack() },
                            onOpenRiderProfile = { rid ->
                                if (rid == state.currentUserId) navigateTab(Routes.PROFILE)
                                else navController.navigate(Routes.riderProfile(rid))
                            },
                            onToggleLike = { store.toggleLikePost(post.id) },
                            onToggleSave = { store.toggleSavePost(post.id) },
                            onAddComment = { commentText -> store.addCommentToPost(post.id, commentText) },
                            onDeleteComment = { commentId -> store.deleteComment(post.id, commentId) },
                            onShare = {
                                NativeIntents.shareText(
                                    context,
                                    "RideCircle Garage Post — ${post.location}",
                                    "$authorName shared a garage update:\n${post.caption}\n\nShared via RideCircle"
                                )
                                store.showToast("Shared garage post from ${post.location}")
                            }
                        )
                    } else {
                        MissingEntityScaffold("Vehicle post not found") { navController.popBackStack() }
                    }
                }

                composable(Routes.ACCESSORY_DETAIL) { entry ->
                    val vid = entry.arguments?.getString("vehicleId") ?: ""
                    val aid = entry.arguments?.getString("accessoryId") ?: ""
                    val v = state.vehicleById(vid)
                    val acc = state.accessoryById(vid, aid)
                    if (v != null && acc != null) {
                        AccessoryDetailScreen(
                            vehicle = v,
                            accessory = acc,
                            isOwner = v.ownerId == state.currentUserId,
                            onBack = { navController.popBackStack() },
                            onEdit = { navController.navigate(Routes.accessoryForm(v.id, acc.id)) },
                            onDelete = { store.removeVehicleAccessory(v.id, acc.id) },
                            taxonomy = state.accessoryTaxonomy
                        )
                    } else {
                        val fallbackPost = state.posts.find {
                            it.linkedRoute.equals("accessory_detail/$vid/$aid", ignoreCase = true)
                        }
                        if (fallbackPost != null) {
                            val context = LocalContext.current
                            val authorName = state.riderById(fallbackPost.userId)?.name ?: "Rider"
                            AccessoryPostDetailScreen(
                                post = fallbackPost,
                                state = state,
                                onBack = { navController.popBackStack() },
                                onOpenRiderProfile = { rid ->
                                    if (rid == state.currentUserId) navigateTab(Routes.PROFILE)
                                    else navController.navigate(Routes.riderProfile(rid))
                                },
                                onToggleLike = { store.toggleLikePost(fallbackPost.id) },
                                onToggleSave = { store.toggleSavePost(fallbackPost.id) },
                                onAddComment = { commentText -> store.addCommentToPost(fallbackPost.id, commentText) },
                                onDeleteComment = { commentId -> store.deleteComment(fallbackPost.id, commentId) },
                                onShare = {
                                    NativeIntents.shareText(
                                        context,
                                        "RideCircle Accessory Post — ${fallbackPost.location}",
                                        "$authorName shared an accessory/mod:\n${fallbackPost.caption}\n\nShared via RideCircle"
                                    )
                                    store.showToast("Shared accessory post from ${fallbackPost.location}")
                                },
                                onEditAccessory = { vId, aId -> navController.navigate(Routes.accessoryForm(vId, aId)) },
                                onDeleteAccessory = store::removeVehicleAccessory
                            )
                        } else {
                            MissingEntityScaffold("Accessory not found") { navController.popBackStack() }
                        }
                    }
                }

                composable(Routes.ACCESSORY_POST_DETAIL) { entry ->
                    val postId = entry.arguments?.getString("postId") ?: ""
                    val post = state.posts.find { it.id == postId }
                    if (post != null) {
                        val context = LocalContext.current
                        val authorName = state.riderById(post.userId)?.name ?: "Rider"
                        AccessoryPostDetailScreen(
                            post = post,
                            state = state,
                            onBack = { navController.popBackStack() },
                            onOpenRiderProfile = { rid ->
                                if (rid == state.currentUserId) navigateTab(Routes.PROFILE)
                                else navController.navigate(Routes.riderProfile(rid))
                            },
                            onToggleLike = { store.toggleLikePost(post.id) },
                            onToggleSave = { store.toggleSavePost(post.id) },
                            onAddComment = { commentText -> store.addCommentToPost(post.id, commentText) },
                            onDeleteComment = { commentId -> store.deleteComment(post.id, commentId) },
                            onShare = {
                                NativeIntents.shareText(
                                    context,
                                    "RideCircle Accessory Post — ${post.location}",
                                    "$authorName shared an accessory/mod:\n${post.caption}\n\nShared via RideCircle"
                                )
                                store.showToast("Shared accessory post from ${post.location}")
                            },
                            onEditAccessory = { vId, aId -> navController.navigate(Routes.accessoryForm(vId, aId)) },
                            onDeleteAccessory = store::removeVehicleAccessory
                        )
                    } else {
                        MissingEntityScaffold("Accessory post not found") { navController.popBackStack() }
                    }
                }

                composable(
                    route = Routes.ACCESSORY_FORM,
                    arguments = listOf(
                        navArgument("vehicleId") { type = NavType.StringType },
                        navArgument("accessoryId") { type = NavType.StringType; nullable = true; defaultValue = null }
                    )
                ) { entry ->
                    val vid = entry.arguments?.getString("vehicleId") ?: ""
                    val aid = entry.arguments?.getString("accessoryId")
                    val v = state.vehicleById(vid)
                    val editingAcc = aid?.let { state.accessoryById(vid, it) }
                    if (v != null) {
                        AccessoryFormScreen(
                            vehicle = v,
                            editingAccessory = editingAcc,
                            taxonomy = state.accessoryTaxonomy,
                            onBack = { navController.popBackStack() },
                            onSave = { cat, sub, br, prod, notes, price, date, photos, post, stName, stSite, isOnline, catId, catLabel ->
                                store.saveVehicleAccessory(
                                    vehicleId = v.id,
                                    editingAccessoryId = aid,
                                    category = cat,
                                    subCategory = sub,
                                    brand = br,
                                    productName = prod,
                                    notes = notes,
                                    priceInr = price,
                                    installedDate = date,
                                    photos = photos,
                                    postToFeed = post,
                                    storeName = stName,
                                    storeWebsite = stSite,
                                    isOnlinePurchase = isOnline,
                                    categoryId = catId,
                                    categoryLabel = catLabel
                                )
                            },
                            onUploadPhoto = store::uploadUserPhoto
                        )
                    } else {
                        MissingEntityScaffold("Vehicle not found") { navController.popBackStack() }
                    }
                }

                composable(
                    route = Routes.VEHICLE_FORM,
                    arguments = listOf(navArgument("vehicleId") { type = NavType.StringType; nullable = true; defaultValue = null })
                ) { entry ->
                    val vid = entry.arguments?.getString("vehicleId")
                    val editing = vid?.let { state.vehicleById(it) }
                    VehicleFormScreen(
                        editingVehicle = editing,
                        accessoryTaxonomy = state.accessoryTaxonomy,
                        onBack = { navController.popBackStack() },
                        onSave = { n, mk, md, yr, tp, rg, od, sp, mds, sdt, skm, ins, puc, accs, used, shName, shCity, shPhone, shAddr, pDate, pPrice, prevCount, prevName, pOdo, acqNotes, photos ->
                            store.saveVehicle(
                                editingId = vid,
                                name = n,
                                make = mk,
                                model = md,
                                year = yr,
                                type = tp,
                                regNo = rg,
                                odometerKm = od,
                                specs = sp,
                                modsText = mds,
                                serviceDueDate = sdt,
                                nextServiceKm = skm,
                                insuranceExpiry = ins,
                                pucExpiry = puc,
                                accessories = accs,
                                isUsedVehicle = used,
                                showroomName = shName,
                                showroomCity = shCity,
                                showroomPhone = shPhone,
                                showroomAddress = shAddr,
                                purchaseDate = pDate,
                                purchasePriceInr = pPrice,
                                previousOwnersCount = prevCount,
                                previousOwnerName = prevName,
                                purchaseOdometerKm = pOdo,
                                acquisitionNotes = acqNotes,
                                photos = photos
                            )
                        },
                        onUploadPhoto = store::uploadUserPhoto
                    )
                }

                composable(Routes.GEAR) {
                    GearScreen(
                        state = state,
                        onBack = { navController.popBackStack() },
                        onAddGear = { navController.navigate(Routes.gearForm()) },
                        onEditGear = { gid -> navController.navigate(Routes.gearForm(gid)) },
                        onDeleteGear = store::removeGearItem,
                        onOpenGearDetail = { gid -> navController.navigate(Routes.gearDetail(gid)) }
                    )
                }

                composable(Routes.ACCESSORIES) {
                    AccessoriesVaultScreen(
                        state = state,
                        onBack = { navController.popBackStack() },
                        onOpenAccessoryDetail = { vid, aid -> navController.navigate(Routes.accessoryDetail(vid, aid)) },
                        onAddAccessoryForVehicle = { vid -> navController.navigate(Routes.accessoryForm(vid)) },
                        onEditAccessory = { vid, aid -> navController.navigate(Routes.accessoryForm(vid, aid)) },
                        onOpenAddVehicle = { navController.navigate(Routes.vehicleForm()) }
                    )
                }

                composable(Routes.GEAR_DETAIL) { entry ->
                    val gid = entry.arguments?.getString("gearId") ?: ""
                    val item = state.gearById(gid)
                    if (item != null) {
                        GearDetailScreen(
                            item = item,
                            isOwner = item.ownerId == state.currentUserId,
                            gearTaxonomy = state.gearTaxonomy,
                            onBack = { navController.popBackStack() },
                            onEdit = { navController.navigate(Routes.gearForm(item.id)) },
                            onDelete = { store.removeGearItem(item.id) }
                        )
                    } else {
                        MissingEntityScaffold("Gear item not found") { navController.popBackStack() }
                    }
                }

                composable(Routes.GEAR_POST_DETAIL) { entry ->
                    val postId = entry.arguments?.getString("postId") ?: ""
                    val post = state.posts.find { it.id == postId }
                    val context = LocalContext.current
                    if (post != null) {
                        val authorName = state.riderById(post.userId)?.name ?: "Rider"
                        GearPostDetailScreen(
                            post = post,
                            state = state,
                            onBack = { navController.popBackStack() },
                            onOpenRiderProfile = { rid ->
                                if (rid == state.currentUserId) navigateTab(Routes.PROFILE)
                                else navController.navigate(Routes.riderProfile(rid))
                            },
                            onToggleLike = { store.toggleLikePost(post.id) },
                            onToggleSave = { store.toggleSavePost(post.id) },
                            onAddComment = { commentText -> store.addCommentToPost(post.id, commentText) },
                            onDeleteComment = { commentId -> store.deleteComment(post.id, commentId) },
                            onShare = {
                                NativeIntents.shareText(
                                    context,
                                    "RideCircle Gear Post — ${post.location}",
                                    "$authorName shared riding gear:\n${post.caption}\n\nShared via RideCircle"
                                )
                                store.showToast("Shared gear post from ${post.location}")
                            },
                            onEditGear = { gid -> navController.navigate(Routes.gearForm(gid)) },
                            onDeleteGear = store::removeGearItem
                        )
                    } else {
                        MissingEntityScaffold("Gear post not found") { navController.popBackStack() }
                    }
                }

                composable(
                    route = Routes.GEAR_FORM,
                    arguments = listOf(navArgument("gearId") { type = NavType.StringType; nullable = true; defaultValue = null })
                ) { entry ->
                    val gid = entry.arguments?.getString("gearId")
                    val editing = gid?.let { id -> state.gearById(id) }
                    GearFormScreen(
                        editingItem = editing,
                        gearTaxonomy = state.gearTaxonomy,
                        onBack = { navController.popBackStack() },
                        onSave = { cat, catId, catLabel, n, br, sz, pd, ed, cd, sp, ph, stName, stSite, isOnline ->
                            store.saveGearItem(gid, cat, n, br, sz, pd, ed, cd, sp, ph, stName, stSite, isOnline, catId, catLabel)
                        },
                        onUploadPhoto = store::uploadUserPhoto
                    )
                }

                composable(Routes.TRAVELOGUE_READER) { entry ->
                    val t = state.travelogueById(entry.arguments?.getString("travelogueId") ?: "")
                    if (t != null) {
                        TravelogueReaderScreen(
                            travelogue = t,
                            state = state,
                            onBack = { navController.popBackStack() },
                            onToggleLike = { store.toggleLikeTravelogue(t.id) },
                            onToggleSave = { store.toggleSaveTravelogue(t.id) },
                            onAddComment = { txt -> store.addCommentToTravelogue(t.id, txt) },
                            onOpenRider = { rid -> navController.navigate(Routes.riderProfile(rid)) }
                        )
                    } else {
                        MissingEntityScaffold("Travelogue not found") { navController.popBackStack() }
                    }
                }

                composable(
                    route = Routes.TRAVELOGUE_EDITOR,
                    arguments = listOf(navArgument("rideId") { type = NavType.StringType; nullable = true; defaultValue = null })
                ) { entry ->
                    val rid = entry.arguments?.getString("rideId")
                    val ride = rid?.let { state.rideById(it) }
                    TravelogueEditorScreen(
                        prefillRide = ride,
                        onBack = { navController.popBackStack() },
                        onSave = store::saveTravelogue,
                        onUploadPhoto = store::uploadUserPhoto
                    )
                }

                composable(Routes.RIDER_PROFILE) { entry ->
                    val rid = entry.arguments?.getString("riderId") ?: ""
                    val rider = state.riderById(rid)
                    if (rider != null) {
                        ProfileScreen(
                            rider = rider,
                            state = state,
                            isCurrentUser = rider.id == state.currentUserId,
                            onBack = { navController.popBackStack() },
                            onFollowToggle = { store.toggleFollowRider(rider.id) },
                            onMessageRider = { targetId -> navController.navigate(Routes.dmThread(targetId)) },
                            onEditProfile = { navController.navigate(Routes.EDIT_PROFILE) },
                            onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                            onOpenVehicle = { vid -> navController.navigate(Routes.vehicleDetail(vid)) },
                            onOpenAddVehicle = { navController.navigate(Routes.vehicleForm()) },
                            onOpenGear = { navController.navigate(Routes.GEAR) },
                            onOpenAddGear = { navController.navigate(Routes.gearForm()) },
                            onEditGear = { gid -> navController.navigate(Routes.gearForm(gid)) },
                            onDeleteGear = store::removeGearItem,
                            onOpenGearDetail = { gid -> navController.navigate(Routes.gearDetail(gid)) },
                            onOpenAccessories = { navController.navigate(Routes.ACCESSORIES) },
                            onOpenGroup = { gid -> navController.navigate(Routes.groupDetail(gid)) },
                            onOpenTravelogue = { tid -> navController.navigate(Routes.travelogueReader(tid)) },
                            onOpenAchievements = { navController.navigate(Routes.ACHIEVEMENTS) },
                            onReportAndBlock = { reason, block -> store.reportAndBlockUser(rider.id, reason, block) },
                            onCopyQr = { store.showToast("Rider QR pass copied!") },
                            onPreviewQr = { payload -> navController.navigate(Routes.qrScanner(payload)) },
                            onOpenBusinessHub = { navController.navigate(Routes.BUSINESS_HUB) },
                            onOpenSafetyIce = { navController.navigate(Routes.SAFETY_ICE) },
                            onOpenAnalytics = { navController.navigate(Routes.GARAGE_ANALYTICS) },
                            onOpenBookingsCart = { navController.navigate(Routes.myBookingsCart(0)) },
                            onOpenSavedHub = { navController.navigate(Routes.SAVED_HUB) },
                            onOpenDirectMessages = { navController.navigate(Routes.DIRECT_MESSAGES) },
                            onOpenAiStudio = { navController.navigate(Routes.aiStudio(0)) },
                            onSaveSocialLinks = store::updateMySocialLinks,
                            onSaveBio = store::updateMyBio,
                            onUploadAvatar = { uri, cb -> store.uploadUserPhoto(uri, "avatar", state.currentUserId, cb) },
                            onUpdateAvatar = store::updateMyAvatar,
                            onOpenPost = { post ->
                                when {
                                    isGearFeedPost(post) -> navController.navigate(Routes.gearPostDetail(post.id))
                                    post.travelogueId != null -> navController.navigate(Routes.travelogueReader(post.travelogueId))
                                    !post.linkedRoute.isNullOrBlank() -> navController.navigate(post.linkedRoute)
                                    isAccessoryFeedPost(post) -> navController.navigate(Routes.accessoryPostDetail(post.id))
                                    isVehicleFeedPost(post) -> navController.navigate(Routes.vehiclePostDetail(post.id))
                                }
                            }
                        )
                    } else {
                        MissingEntityScaffold("Rider not found") { navController.popBackStack() }
                    }
                }

                composable(Routes.EDIT_PROFILE) {
                    EditProfileScreen(
                        rider = state.currentUser,
                        onBack = { navController.popBackStack() },
                        onSave = { name, city, bio, blood, emergency, hideLoc, privGar, socials, showSocials ->
                            store.updateProfile(name, city, bio, blood, emergency, hideLoc, privGar, socials, showSocials)
                        },
                        onUploadAvatar = { uri, cb -> store.uploadUserPhoto(uri, "avatar", state.currentUserId, cb) },
                        onUpdateAvatar = store::updateMyAvatar
                    )
                }

                composable(Routes.SETTINGS) {
                    SettingsScreen(
                        state = state,
                        onBack = { navController.popBackStack() },
                        onUpdateSettings = store::updateSettings,
                        onUnblockUser = store::unblockUser,
                        onShowToast = store::showToast,
                        onSyncNow = store::syncNow,
                        onSignOut = onSignOut,
                        onSaveSocialLinks = store::updateMySocialLinks,
                        onToggleDemoData = store::setShowDemoData,
                        onScheduleRemindersNow = store::scheduleBackgroundRemindersNow,
                        onExportMyDataJson = store::exportMyDataJson,
                        onDeleteAccount = {
                            store.deleteMyAccount { res ->
                                if (res.isSuccess) {
                                    onSignOut()
                                }
                            }
                        },
                        onOpenAdminApiVault = { navController.navigate(Routes.ADMIN_API_VAULT) }
                    )
                }

                composable(Routes.ADMIN_API_VAULT) {
                    AdminApiVaultScreen(
                        state = state,
                        onBack = { navController.popBackStack() },
                        onSaveApiKey = store::saveAdminApiKey,
                        onDeleteApiKey = store::deleteAdminApiKey,
                        onPruneUsageLogs = store::pruneAdminUsageLogs,
                        onPublishVerifiedShowrooms = store::publishVerifiedShowroomsToCloud,
                        onPublishVerifiedRynoxStores = store::publishVerifiedRynoxStoresToCloud,
                        onPublishGearTaxonomy = store::publishGearTaxonomyToCloud,
                        onUpsertGearCategory = store::upsertAdminGearCategory,
                        onDeleteGearCategory = store::deleteAdminGearCategory,
                        onAddGearOption = store::addAdminGearOption,
                        onRemoveGearOption = store::removeAdminGearOption,
                        onAddGearStorePreset = store::addAdminGearStorePreset,
                        onRemoveGearStorePreset = store::removeAdminGearStorePreset,
                        onUpsertGearProductDetail = store::upsertAdminGearProductDetail,
                        onPublishAccessoryTaxonomy = store::publishAccessoryTaxonomyToCloud,
                        onUpsertAccessoryCategory = store::upsertAdminAccessoryCategory,
                        onDeleteAccessoryCategory = store::deleteAdminAccessoryCategory,
                        onUpsertAccessorySubCategory = store::upsertAdminAccessorySubCategory,
                        onRemoveAccessorySubCategory = store::removeAdminAccessorySubCategory,
                        onAddAccessoryBrand = store::addAdminAccessoryBrand,
                        onRemoveAccessoryBrand = store::removeAdminAccessoryBrand,
                        onUpsertAccessoryProduct = store::upsertAdminAccessoryProduct,
                        onRemoveAccessoryProduct = store::removeAdminAccessoryProduct,
                        onAddAccessoryPhotoPreset = store::addAdminAccessoryPhotoPreset,
                        onRemoveAccessoryPhotoPreset = store::removeAdminAccessoryPhotoPreset,
                        onAddAccessoryStorePreset = store::addAdminAccessoryStorePreset,
                        onRemoveAccessoryStorePreset = store::removeAdminAccessoryStorePreset,
                        onShowToast = store::showToast
                    )
                }

                composable(Routes.EVENTS) {
                    EventsScreen(
                        state = state,
                        onBack = { navController.popBackStack() },
                        onOpenEventDetail = { eid -> navController.navigate(Routes.eventDetail(eid)) },
                        onOpenCreateEvent = { navController.navigate(Routes.CREATE_EVENT) }
                    )
                }

                composable(Routes.EVENT_DETAIL) { entry ->
                    val ev = state.eventById(entry.arguments?.getString("eventId") ?: "")
                    if (ev != null) {
                        EventDetailScreen(
                            event = ev,
                            state = state,
                            onBack = { navController.popBackStack() },
                            onRegister = { vid, pil, ref -> store.registerForEvent(ev.id, vid, pil, ref) },
                            onOpenCheckIn = { navController.navigate(Routes.eventCheckIn(ev.id)) },
                            onOpenRider = { rid -> navController.navigate(Routes.riderProfile(rid)) }
                        )
                    } else {
                        MissingEntityScaffold("Event not found") { navController.popBackStack() }
                    }
                }

                composable(Routes.EVENT_CHECKIN) { entry ->
                    val ev = state.eventById(entry.arguments?.getString("eventId") ?: "")
                    if (ev != null) {
                        EventCheckInScreen(
                            event = ev,
                            state = state,
                            onBack = { navController.popBackStack() },
                            onToggleCheckIn = { uid -> store.toggleEventAttendeeCheckIn(ev.id, uid) }
                        )
                    } else {
                        MissingEntityScaffold("Event not found") { navController.popBackStack() }
                    }
                }

                composable(Routes.CREATE_EVENT) {
                    CreateEventScreen(
                        onBack = { navController.popBackStack() },
                        onUploadPhoto = store::uploadUserPhoto,
                        onCreate = { title, type, venue, city, dateLabel, feeInr, capacity, desc, socials, timeLabel, photos ->
                            store.createEvent(
                                title = title,
                                type = type,
                                venue = venue,
                                city = city,
                                dateLabel = dateLabel,
                                feeInr = feeInr,
                                capacity = capacity,
                                description = desc,
                                socialLinks = socials,
                                timeLabel = timeLabel,
                                photos = photos
                            )
                        }
                    )
                }

                composable(Routes.MARKETPLACE) {
                    MarketplaceScreen(
                        state = state,
                        onBack = { navController.popBackStack() },
                        onOpenListing = { lid -> navController.navigate(Routes.listingDetail(lid)) },
                        onToggleSave = store::toggleSaveListing,
                        onOpenCreateListing = {
                            store.clearListingPrefill()
                            navController.navigate(Routes.CREATE_LISTING)
                        }
                    )
                }

                composable(Routes.LISTING_DETAIL) { entry ->
                    val l = state.listingById(entry.arguments?.getString("listingId") ?: "")
                    if (l != null) {
                        ListingDetailScreen(
                            listing = l,
                            state = state,
                            onBack = { navController.popBackStack() },
                            onToggleSave = { store.toggleSaveListing(l.id) },
                            onSendMessage = { txt, offer -> store.sendMarketplaceMessage(l.id, txt, offer) },
                            onUpdateStatus = { st -> store.updateListingStatus(l.id, st) },
                            onEditListing = { title, priceInr, desc ->
                                store.editMarketplaceListing(l.id, title, priceInr, l.condition, desc)
                            },
                            onDeleteListing = { store.deleteMarketplaceListing(l.id) },
                            onOpenSeller = { sid -> navController.navigate(Routes.riderProfile(sid)) }
                        )
                    } else {
                        MissingEntityScaffold("Listing not found") { navController.popBackStack() }
                    }
                }

                composable(Routes.CREATE_LISTING) {
                    CreateListingScreen(
                        prefill = state.listingPrefill,
                        onBack = {
                            store.clearListingPrefill()
                            navController.popBackStack()
                        },
                        onCreate = store::createListing
                    )
                }

                composable(Routes.GARAGES_DIRECTORY) {
                    GaragesDirectoryScreen(
                        state = state,
                        onBack = { navController.popBackStack() },
                        onOpenGarageProfile = { gid -> navController.navigate(Routes.garageProfile(gid)) },
                        onOpenAddGarage = { navController.navigate(Routes.partnerForm()) },
                        onOpenBusinessHub = { navController.navigate(Routes.BUSINESS_HUB) },
                        onOpenBookingsCart = { navController.navigate(Routes.myBookingsCart(0)) },
                        onRefreshPartners = store::refreshApprovedPartnersFromCloud,
                        onShowToast = store::showToast
                    )
                }

                composable(Routes.GARAGE_PROFILE) { entry ->
                    val g = state.garageById(entry.arguments?.getString("garageId") ?: "")
                    if (g != null) {
                        GarageProfileScreen(
                            garage = g,
                            state = state,
                            onBack = { navController.popBackStack() },
                            onAddReview = { r, c -> store.addGarageReview(g.id, r, c) },
                            onSubmitPartnerReview = { overall, subs, tag, comment, photos ->
                                store.submitPartnerReview(g.id, overall, subs, tag, comment, photos)
                            },
                            onToggleHelpfulReview = { revId -> store.toggleHelpfulPartnerReview(g.id, revId) },
                            onReplyToReview = { revId, reply -> store.replyToPartnerReview(g.id, revId, reply) },
                            onClaimBusiness = { store.claimPartnerBusiness(g.id) },
                            onManageCatalog = { navController.navigate(Routes.partnerManage(g.id)) },
                            onSubmitInquiry = { vid, type, items, date, notes ->
                                store.submitPartnerInquiry(g.id, vid, type, items, date, notes)
                            },
                            onToggleSaveStore = { store.toggleSaveStore(g.id) },
                            onCreateBooking = { bookingType, vid, vName, pkg, dt, slot, est, notes ->
                                store.createServiceBooking(g.id, bookingType, vid, vName, pkg, dt, slot, est, notes)
                            },
                            onAddToCart = { title, variant, price, photo ->
                                store.addToCart(g.id, g.name, title, variant, price, photo, isClubMerch = false)
                            },
                            onOpenBookingsCart = { navController.navigate(Routes.myBookingsCart(0)) },
                            onShowToast = store::showToast
                        )
                    } else {
                        MissingEntityScaffold("Business not found") { navController.popBackStack() }
                    }
                }

                composable(Routes.ADD_GARAGE) {
                    PartnerFormScreen(
                        editingPartner = null,
                        onBack = { navController.popBackStack() },
                        onSave = { editingId, name, roles, pType, tagline, city, addr, phone, web, hours, brands, services, online, testRides, finance, photo, partnerState, socials ->
                            val newId = store.savePartnerBusiness(editingId, name, roles, pType, tagline, city, addr, phone, web, hours, brands, services, online, testRides, finance, photo, state = partnerState, socialLinks = socials)
                            navController.popBackStack()
                            navController.navigate(Routes.partnerManage(newId))
                        }
                    )
                }

                composable(Routes.BUSINESS_HUB) {
                    BusinessHubScreen(
                        state = state,
                        onBack = { navController.popBackStack() },
                        onRegisterBusiness = { navController.navigate(Routes.partnerForm()) },
                        onEditBusiness = { pid -> navController.navigate(Routes.partnerForm(pid)) },
                        onManageCatalog = { pid -> navController.navigate(Routes.partnerManage(pid)) },
                        onOpenStorefront = { pid -> navController.navigate(Routes.garageProfile(pid)) },
                        onClaimBusiness = store::claimPartnerBusiness,
                        onUpdateInquiryStatus = store::updateInquiryStatus,
                        onUpdatePartnerBookingStatus = store::updateIncomingPartnerBookingStatus
                    )
                }

                composable(
                    route = Routes.PARTNER_FORM,
                    arguments = listOf(navArgument("partnerId") { type = NavType.StringType; nullable = true; defaultValue = null })
                ) { entry ->
                    val pid = entry.arguments?.getString("partnerId")
                    val editing = pid?.let { state.garageById(it) }
                    PartnerFormScreen(
                        editingPartner = editing,
                        onBack = { navController.popBackStack() },
                        onSave = { editingId, name, roles, pType, tagline, city, addr, phone, web, hours, brands, services, online, testRides, finance, photo, partnerState, socials ->
                            val savedId = store.savePartnerBusiness(editingId, name, roles, pType, tagline, city, addr, phone, web, hours, brands, services, online, testRides, finance, photo, state = partnerState, socialLinks = socials)
                            navController.popBackStack()
                            if (editing == null) {
                                navController.navigate(Routes.partnerManage(savedId))
                            }
                        }
                    )
                }

                composable(Routes.PARTNER_MANAGE) { entry ->
                    val pid = entry.arguments?.getString("partnerId") ?: ""
                    val partner = state.garageById(pid)
                    if (partner != null) {
                        PartnerManageCatalogScreen(
                            partner = partner,
                            state = state,
                            onBack = { navController.popBackStack() },
                            onEditPartner = { navController.navigate(Routes.partnerForm(partner.id)) },
                            onOpenPublicStorefront = { navController.navigate(Routes.garageProfile(partner.id)) },
                            onSaveProduct = { editingProdId, domain, cat, sub, brand, pName, price, mrp, stock, types, makes, specs, online, inStore, photo ->
                                store.savePartnerProduct(partner.id, editingProdId, domain, cat, sub, brand, pName, price, mrp, stock, types, makes, specs, online, inStore, photo)
                            },
                            onUpdateProductStock = { prodId, stock -> store.updatePartnerProductStock(partner.id, prodId, stock) },
                            onRemoveProduct = { prodId -> store.removePartnerProduct(partner.id, prodId) },
                            onSaveShowroomUnit = { editingUnitId, vType, make, model, variant, year, used, price, odo, owners, testRide, avail, specs, hl, photo ->
                                store.saveShowroomUnit(partner.id, editingUnitId, vType, make, model, variant, year, used, price, odo, owners, testRide, avail, specs, hl, photo)
                            },
                            onToggleUnitAvailability = { unitId -> store.toggleShowroomUnitAvailability(partner.id, unitId) },
                            onRemoveShowroomUnit = { unitId -> store.removeShowroomUnit(partner.id, unitId) },
                            onSaveService = { editingSvcId, cat, title, desc, fromP, toP, dur, warr, types ->
                                store.savePartnerService(partner.id, editingSvcId, cat, title, desc, fromP, toP, dur, warr, types)
                            },
                            onRemoveService = { svcId -> store.removePartnerService(partner.id, svcId) },
                            onReplyToReview = { revId, reply -> store.replyToPartnerReview(partner.id, revId, reply) }
                        )
                    } else {
                        MissingEntityScaffold("Business not found") { navController.popBackStack() }
                    }
                }

                composable(Routes.ACHIEVEMENTS) {
                    AchievementsScreen(
                        state = state,
                        onBack = { navController.popBackStack() },
                        onOpenLeaderboard = { navController.navigate(Routes.LEADERBOARD) },
                        onShareBadge = { b -> store.showToast("Shared '${b.title}' achievement card!") }
                    )
                }

                composable(Routes.LEADERBOARD) {
                    LeaderboardScreen(
                        state = state,
                        onBack = { navController.popBackStack() },
                        onOpenRider = { rid -> navController.navigate(Routes.riderProfile(rid)) }
                    )
                }

                composable(
                    route = Routes.QR_SCANNER,
                    arguments = listOf(navArgument("payload") { type = NavType.StringType; nullable = true; defaultValue = null })
                ) { entry ->
                    val payload = entry.arguments?.getString("payload")
                    QrScannerScreen(
                        initialPayload = payload,
                        state = state,
                        resolveQr = store::resolveQrPayload,
                        onBack = { navController.popBackStack() },
                        onFollowRider = store::toggleFollowRider,
                        onJoinGroup = store::joinOrRequestGroup,
                        onOpenRiderProfile = { rid ->
                            if (rid == state.currentUserId) navigateTab(Routes.PROFILE)
                            else navController.navigate(Routes.riderProfile(rid))
                        },
                        onOpenGroupDetail = { gid -> navController.navigate(Routes.groupDetail(gid)) },
                        onOpenVehicleDetail = { vid -> navController.navigate(Routes.vehicleDetail(vid)) },
                        onOpenRideDetail = { rid -> navController.navigate(Routes.rideDetail(rid)) },
                        onOpenEventDetail = { eid -> navController.navigate(Routes.eventDetail(eid)) }
                    )
                }

                // ---- v2.0.0 Feature Hubs ----
                composable(
                    route = Routes.AI_STUDIO,
                    arguments = listOf(
                        navArgument("tab") { type = NavType.IntType; defaultValue = 0 },
                        navArgument("vehicleId") { type = NavType.StringType; nullable = true; defaultValue = null }
                    )
                ) { entry ->
                    val initialTab = entry.arguments?.getInt("tab") ?: 0
                    val initialVehicleId = entry.arguments?.getString("vehicleId")
                    RideAiStudioScreen(
                        state = state,
                        initialTab = initialTab,
                        initialVehicleId = initialVehicleId,
                        onBack = { navController.popBackStack() },
                        onCreateRideFromPlan = { plan, diff ->
                            val targetGroupId = state.groups.firstOrNull { state.currentUserId in it.memberIds }?.id
                                ?: state.groups.firstOrNull()?.id
                                ?: "g1"
                            store.createRide(
                                title = plan.title,
                                route = plan.routeSummary,
                                dateLabel = "This Weekend",
                                timeLabel = plan.bestStartTime.ifBlank { "05:30 AM" },
                                meetingPoint = plan.meetingPoint,
                                distanceKm = plan.distanceKm.coerceAtLeast(10),
                                groupId = targetGroupId,
                                difficulty = diff,
                                ridingStyle = plan.ridingStyle.ifBlank { "Group Touring" },
                                costEstimateInr = plan.estimatedCostInr.coerceAtLeast(0),
                                waypoints = plan.waypoints,
                                spotsLeft = 14
                            )
                            navigateTab(Routes.RIDES)
                        },
                        onShowToast = store::showToast
                    )
                }

                composable(Routes.SAFETY_ICE) {
                    SafetyIceScreen(
                        state = state,
                        onBack = { navController.popBackStack() },
                        onUpdateIceProfile = store::updateIceProfile,
                        onAddIceContact = store::addIceContact,
                        onRemoveIceContact = store::removeIceContact
                    )
                }

                composable(Routes.GARAGE_ANALYTICS) {
                    GarageAnalyticsScreen(
                        state = state,
                        onBack = { navController.popBackStack() },
                        onOpenVehicle = { vid -> navController.navigate(Routes.vehicleDetail(vid)) }
                    )
                }

                composable(
                    route = Routes.MY_BOOKINGS_CART,
                    arguments = listOf(navArgument("tab") { type = NavType.IntType; defaultValue = 0 })
                ) { entry ->
                    val initialTab = entry.arguments?.getInt("tab") ?: 0
                    BookingsAndCartScreen(
                        state = state,
                        initialTab = initialTab,
                        onBack = { navController.popBackStack() },
                        onUpdateCartQty = store::updateCartQuantity,
                        onCheckoutCart = store::checkoutCart,
                        onUpdateBookingStatus = store::updateBookingStatus,
                        onOpenGarage = { gid -> navController.navigate(Routes.garageProfile(gid)) }
                    )
                }

                composable(Routes.DIRECT_MESSAGES) {
                    DirectMessagesInboxScreen(
                        state = state,
                        onBack = { navController.popBackStack() },
                        onOpenThread = { rid -> navController.navigate(Routes.dmThread(rid)) }
                    )
                }

                composable(Routes.DM_THREAD) { entry ->
                    val rid = entry.arguments?.getString("riderId") ?: ""
                    DirectMessageThreadScreen(
                        participantId = rid,
                        state = state,
                        onBack = { navController.popBackStack() },
                        onSendMessage = { msg -> store.sendDirectMessage(rid, msg) },
                        onMarkRead = { store.markDmThreadRead(rid) },
                        onOpenProfile = { navController.navigate(Routes.riderProfile(rid)) }
                    )
                }

                composable(Routes.SAVED_HUB) {
                    SavedBookmarksHubScreen(
                        state = state,
                        onBack = { navController.popBackStack() },
                        onOpenListing = { lid -> navController.navigate(Routes.listingDetail(lid)) },
                        onOpenStore = { gid -> navController.navigate(Routes.garageProfile(gid)) },
                        onUnsavePost = store::toggleSavePost,
                        onUnsaveListing = store::toggleSaveListing,
                        onUnsaveStore = store::toggleSaveStore,
                        onOpenPost = { post ->
                            when {
                                isGearFeedPost(post) -> navController.navigate(Routes.gearPostDetail(post.id))
                                post.travelogueId != null -> navController.navigate(Routes.travelogueReader(post.travelogueId))
                                !post.linkedRoute.isNullOrBlank() -> navController.navigate(post.linkedRoute)
                                isAccessoryFeedPost(post) -> navController.navigate(Routes.accessoryPostDetail(post.id))
                                isVehicleFeedPost(post) -> navController.navigate(Routes.vehiclePostDetail(post.id))
                            }
                        }
                    )
                }
            }
        }
    }

    // Floating "+" Create Sheet: New post, New ride, AI planner, New travelogue, New event, New listing
    if (showCreateSheet) {
        ModalBottomSheet(
            onDismissRequest = { showCreateSheet = false },
            containerColor = CharcoalSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(localizedString(R.string.create_sheet_title), style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                CreateSheetItem(localizedString(R.string.create_ai_planner), localizedString(R.string.create_ai_planner_sub), Icons.Default.AutoAwesome) {
                    showCreateSheet = false
                    navController.navigate(Routes.aiStudio(0))
                }
                CreateSheetItem(localizedString(R.string.create_new_post), localizedString(R.string.create_new_post_sub), Icons.Default.AddAPhoto) {
                    showCreateSheet = false
                    navController.navigate(Routes.CREATE_POST)
                }
                CreateSheetItem(localizedString(R.string.create_new_ride), localizedString(R.string.create_new_ride_sub), Icons.Default.Route) {
                    showCreateSheet = false
                    navController.navigate(Routes.CREATE_RIDE)
                }
                CreateSheetItem(localizedString(R.string.create_new_travelogue), localizedString(R.string.create_new_travelogue_sub), Icons.Default.AutoStories) {
                    showCreateSheet = false
                    navController.navigate(Routes.travelogueEditor())
                }
                CreateSheetItem(localizedString(R.string.create_new_event), localizedString(R.string.create_new_event_sub), Icons.Default.EmojiEvents) {
                    showCreateSheet = false
                    navController.navigate(Routes.CREATE_EVENT)
                }
                CreateSheetItem(localizedString(R.string.create_new_listing), localizedString(R.string.create_new_listing_sub), Icons.Default.Sell) {
                    showCreateSheet = false
                    store.clearListingPrefill()
                    navController.navigate(Routes.CREATE_LISTING)
                }
                CreateSheetItem(localizedString(R.string.create_add_vehicle), localizedString(R.string.create_add_vehicle_sub), Icons.Default.TwoWheeler) {
                    showCreateSheet = false
                    navController.navigate(Routes.vehicleForm())
                }
                CreateSheetItem(localizedString(R.string.create_register_store), localizedString(R.string.create_register_store_sub), Icons.Default.Storefront) {
                    showCreateSheet = false
                    navController.navigate(Routes.partnerForm())
                }
            }
        }
    }
}

@Composable
private fun CreateSheetItem(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = ElevatedCard,
        border = BorderStroke(1.dp, SubtleBorder)
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(RideOrangeDim),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = RideOrange)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = TextMuted)
        }
    }
}

@Composable
private fun MissingEntityScaffold(message: String, onBack: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize().background(AsphaltBlack).padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        EmptyStateView(
            icon = Icons.Default.ErrorOutline,
            title = message,
            subtitle = "This item is unavailable.",
            actionLabel = "Go Back",
            onAction = onBack
        )
    }
}
