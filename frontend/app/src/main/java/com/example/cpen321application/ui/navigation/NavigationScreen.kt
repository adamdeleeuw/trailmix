package com.example.cpen321application.ui.navigation

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.cpen321application.R
import com.example.cpen321application.data.LOCATION_PERMISSIONS
import com.example.cpen321application.data.LiveAlert
import com.example.cpen321application.data.LiveUpdate
import com.example.cpen321application.data.PlanLeg
import com.example.cpen321application.data.RouteOption
import com.example.cpen321application.data.Trip
import com.example.cpen321application.data.CancellationProgress
import com.example.cpen321application.data.TripMode
import com.example.cpen321application.data.hasLocationPermission
import com.example.cpen321application.data.locationUpdates
import com.example.cpen321application.ui.main.TripHistoryViewModel
import com.example.cpen321application.ui.main.rememberTripSnackbar
import com.example.cpen321application.ui.map.MapStatusBarScrim
import com.example.cpen321application.ui.map.rememberDestinationMarkerIcon
import com.example.cpen321application.ui.map.rememberTrailmixMapProperties
import com.example.cpen321application.ui.planning.BICYCLE_GREEN
import com.example.cpen321application.ui.planning.CasedPolyline
import com.example.cpen321application.ui.planning.DRIVE_BLUE
import com.example.cpen321application.ui.planning.LineBadge
import com.example.cpen321application.ui.planning.VANCOUVER
import com.example.cpen321application.ui.planning.legPoints
import com.example.cpen321application.ui.planning.lineColour
import com.example.cpen321application.ui.planning.routePoints
import com.example.cpen321application.ui.planning.showAll
import com.example.cpen321application.ui.theme.tabular
import com.example.cpen321application.ui.theme.trailmixColors
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.CameraMoveStartedReason
import com.google.maps.android.compose.CameraPositionState
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import java.time.Instant

private const val FOLLOW_ZOOM = 17f
private const val FOLLOW_TILT = 45f // looking ahead down the road, like Google Maps
private const val ROUTE_PADDING_PX = 120
private const val CURRENT_WIDTH = 16f
private const val OTHER_WIDTH = 10f
private const val UPCOMING_ALPHA = 0.5f // legs still to come are drawn faded
private val DONE_GREY = Color(0xFF8B918E)
private val CARD_SPACE = 190.dp // the leg card's height until it's measured, so the map keeps the user and compass clear of it
private val BAR_SPACE = 112.dp // the bottom bar's height
private val ARROW_SIZE = 34.dp
private const val ALERT_COLLAPSED_LINES = 2

/**
 * Navigation (#74), shown whenever the user has an active trip, so reopening the app mid-trip
 * comes back here. Every leg is navigated in the app, nothing hands off to another app.
 *
 * The map follows the user heading-up, with the current leg highlighted and finished legs grey.
 * Dragging the map stops following until **Re-centre**. On a drive or walk leg the top card shows
 * the next turn and how far away it is. On a transit leg it says what to board, then where to get
 * off once the user is riding. **Next leg** and **Prev leg** are there in case GPS is wrong. Reaching a
 * leg's end moves to the next leg, except right after **Prev leg** while the user is still at that leg's end,
 * and reaching the destination completes the trip. The map's compass sits just under the card and its alerts. The bottom bar shows
 * the arrival, the distance left and **End**, which asks first when the user is far from the
 * destination and cancels the trip if they confirm. After a completed trip, a summary shows
 * until **Done**.
 *
 * While the screen is open, [live] keeps a stream open for the TransLink live times the backend pushes (#87): a
 * transit leg's card shows when its bus or train really leaves and how late it is, the arrival moves with it, and service alerts
 * on the legs ahead show in a banner under the card. When the times aren't live, the card says "Scheduled times,
 * not live".
 *
 * Without location permission everything works except the turns and the automatic steps. The
 * screen stays on.
 *
 * @param onUnauthorized Called when the session is no longer valid.
 */
@Composable
fun NavigationScreen(trips: TripHistoryViewModel, live: LiveUpdatesViewModel, onUnauthorized: () -> Unit) {
    val snackbar = rememberTripSnackbar(trips)
    KeepScreenOn()
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        val active = trips.activeTrip
        val finished = trips.finishedTrip
        when {
            active != null -> ActiveTrip(trips, live, active, onUnauthorized)
            finished != null -> FinishedTrip(finished, onDone = trips::finishedShown)
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = BAR_SPACE))
    }
}

// the current leg's line, its length and where its turns are, worked out once per leg
private class LegLine(leg: PlanLeg) {
    val points = legPoints(leg)
    val length = lineLength(points)
    val turns = turnPositions(leg.steps, points)
    val ride = rideSpan(leg, points) // null unless transit
}

// the map, the current leg banner on top and the ETA bar below, following the user's location
@Composable
private fun ActiveTrip(trips: TripHistoryViewModel, live: LiveUpdatesViewModel, trip: Trip, onUnauthorized: () -> Unit) {
    val route = trip.route
    val haptics = LocalHapticFeedback.current
    var legIndex by rememberSaveable(trip.id) {
        mutableIntStateOf(route?.let { currentLegAt(it, trip.actualStart, Instant.now()) } ?: 0)
    }
    var here by remember { mutableStateOf<LatLng?>(null) }
    // the leg the user went back to with Prev leg, kept until they move away from its end
    var heldLeg by rememberSaveable(trip.id) { mutableStateOf<Int?>(null) }
    var cardHeight by remember { mutableStateOf(CARD_SPACE) }
    var confirmingEarly by remember { mutableStateOf(false) }
    // so arriving ends the trip once, even across rotation, and a failed end is left to End
    var arrived by rememberSaveable(trip.id) { mutableStateOf(false) }
    val end = { completed: Boolean -> trips.end(trip, completed, onUnauthorized) }
    val leg = route?.legs?.get(legIndex)
    val line = remember(leg) { leg?.let(::LegLine) }
    val position = line?.let { l -> here?.let { linePosition(l.points, it) } }
    StreamLiveUpdates(live, trip.id, legIndex, onUnauthorized)
    val update = live.update

    if (route != null && line != null) {
        FollowLocation { fix ->
            val next = legAfterFix(route, legIndex, fix, firstFix = here == null)
            heldLeg = heldLeg?.takeIf { it == legIndex && next != legIndex } // released once away from its end
            if (heldLeg == null) legIndex = next
            here = fix
            if (!arrived && hasArrived(route, legIndex, fix)) {
                arrived = true
                end(true)
            }
        }
        NavigationMap(route, legIndex, here, position?.bearing, cardHeight)
        MapStatusBarScrim()
        // Prev leg holds the leg it goes back to, so GPS at that leg's end doesn't move straight on again
        LegCards(route, legIndex, line, position?.alongMetres, update, onHeight = { cardHeight = it }) { step ->
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            legIndex += step
            heldLeg = legIndex.takeIf { step < 0 }
        }
    }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Bottom) {
        BottomBar(
            arrival = route?.let { etaText(it, trip.actualStart, trip.arriveBy, liveArrival = liveArrival(it, legIndex, update)) }
                ?: "Trip in progress",
            remaining = if (route != null && line != null && position != null) {
                remainingText(route, legIndex, line.length - position.alongMetres)
            } else {
                null
            },
            enabled = !trips.isChanging,
            onEnd = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                if (route != null && isFarFromDestination(route, here)) confirmingEarly = true else end(true)
            },
        )
    }
    if (confirmingEarly) {
        EndEarlyDialog(
            onConfirm = {
                confirmingEarly = false
                trips.end(trip, completed = false, onUnauthorized, CancellationProgress(legIndex, here))
            },
            onDismiss = { confirmingEarly = false },
        )
    }
}

// keeps the backend's live update stream open while the screen is started, from the current leg; a new leg reopens it
@Composable
private fun StreamLiveUpdates(live: LiveUpdatesViewModel, tripId: String, legIndex: Int, onUnauthorized: () -> Unit) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val latestOnUnauthorized by rememberUpdatedState(onUnauthorized)
    LaunchedEffect(live, tripId, legIndex, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) { live.stream(tripId, legIndex) { latestOnUnauthorized() } }
    }
}

@Composable
private fun FollowLocation(onFix: (LatLng) -> Unit) {
    val context = LocalContext.current.applicationContext
    var granted by remember { mutableStateOf(hasLocationPermission(context)) }
    val launcher = rememberLauncherForActivityResult(RequestMultiplePermissions()) { result ->
        granted = result.values.any { it }
    }
    val latestOnFix by rememberUpdatedState(onFix)
    LaunchedEffect(Unit) { if (!granted) launcher.launch(LOCATION_PERMISSIONS) }
    LaunchedEffect(granted) {
        if (granted) locationUpdates(context).collect { latestOnFix(it) }
    }
}

// the leg card and the alerts ahead under it, reporting their height so the map's compass sits below them
@Composable
private fun LegCards(
    route: RouteOption,
    legIndex: Int,
    line: LegLine,
    along: Double?,
    update: LiveUpdate?,
    onHeight: (Dp) -> Unit,
    onStep: (Int) -> Unit,
) {
    val density = LocalDensity.current
    Column(
        Modifier
            .onSizeChanged { onHeight(with(density) { it.height.toDp() }) }
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        LegCard(route, legIndex, line, along, update, onPrevious = { onStep(-1) }, onNext = { onStep(1) })
        alertsAhead(update, legIndex).takeIf { it.isNotEmpty() }?.let { AlertBanner(it) }
    }
}

@Composable
private fun NavigationMap(route: RouteOption, legIndex: Int, here: LatLng?, bearing: Float?, cardHeight: Dp) {
    val context = LocalContext.current.applicationContext
    val camera = rememberCameraPositionState { position = CameraPosition.fromLatLngZoom(VANCOUVER, FOLLOW_ZOOM) }
    var loaded by remember { mutableStateOf(false) }
    var following by rememberSaveable { mutableStateOf(true) }
    LaunchedEffect(camera.isMoving) {
        if (camera.isMoving && camera.cameraMoveStartedReason == CameraMoveStartedReason.GESTURE) following = false
    }
    FollowCamera(camera, route, here, bearing, active = loaded && following)
    val mapProperties = rememberTrailmixMapProperties(isMyLocationEnabled = hasLocationPermission(context))
    val destinationColor = MaterialTheme.trailmixColors.destination

    Box(Modifier.fillMaxSize()) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = camera,
            properties = mapProperties,
            uiSettings = MapUiSettings(
                myLocationButtonEnabled = false,
                zoomControlsEnabled = false,
                mapToolbarEnabled = false,
            ),
            contentPadding = PaddingValues(top = cardHeight, bottom = BAR_SPACE),
            onMapLoaded = { loaded = true },
        ) {
            route.legs.forEachIndexed { i, leg ->
                key(i) { NavigationLegLine(leg, done = i < legIndex, current = i == legIndex) }
            }
            val destination = route.legs.last().to
            val destinationIcon = rememberDestinationMarkerIcon(destinationColor)
            Marker(
                state = remember(destination) { MarkerState(destination.location) },
                title = destination.label,
                icon = destinationIcon,
            )
        }
        if (!following) {
            Surface(
                onClick = { following = true },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 5.dp,
                border = BorderStroke(Dp.Hairline, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .navigationBarsPadding()
                    .padding(start = 16.dp, bottom = BAR_SPACE + 14.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_recenter),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        "Re-centre",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun FollowCamera(camera: CameraPositionState, route: RouteOption, here: LatLng?, bearing: Float?, active: Boolean) {
    LaunchedEffect(active, here, bearing) {
        when {
            !active -> Unit
            here == null -> camera.showAll(routePoints(route), ROUTE_PADDING_PX)
            else -> {
                val facing = bearing ?: camera.position.bearing
                camera.animate(CameraUpdateFactory.newCameraPosition(CameraPosition(here, FOLLOW_ZOOM, FOLLOW_TILT, facing)))
            }
        }
    }
}

@Composable
private fun NavigationLegLine(leg: PlanLeg, done: Boolean, current: Boolean) {
    val points = remember(leg.polyline) { legPoints(leg) }
    if (points.size < 2) return
    val colour = when {
        done -> DONE_GREY
        leg.mode == TripMode.TRANSIT -> lineColour(leg.transitLines.firstOrNull()?.colour)
        leg.mode == TripMode.WALK -> DONE_GREY.copy(alpha = UPCOMING_ALPHA)
        leg.mode == TripMode.BICYCLE -> BICYCLE_GREEN
        else -> DRIVE_BLUE
    }
    CasedPolyline(
        points = points,
        color = if (current || done) colour else colour.copy(alpha = UPCOMING_ALPHA),
        width = if (current) CURRENT_WIDTH else OTHER_WIDTH,
        zIndex = if (current) 1f else 0f,
        casingAlpha = if (current) 0.9f else 0.45f,
    )
}

// High-glancability leg banner: deep Pacific Cedar gantry style for active turns, crisp mode-striped
// telemetry card for transit and overview legs, with segmented progress and Flighty-style live indicator.
@Composable
private fun LegCard(
    route: RouteOption,
    legIndex: Int,
    line: LegLine,
    along: Double?,
    update: LiveUpdate?,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    val leg = route.legs[legIndex]
    val turn = legTurn(leg.steps, line.turns, along, line.ride)
    val status = liveStatus(route, legIndex, update)
    val tm = MaterialTheme.trailmixColors
    val modeAccent = when (leg.mode) {
        TripMode.DRIVE -> tm.drive
        TripMode.BICYCLE -> tm.bicycle
        TripMode.TRANSIT -> lineColour(leg.transitLines.firstOrNull()?.colour)
        TripMode.WALK -> tm.walk
    }

    val isTurnBanner = turn != null
    val containerColor = if (isTurnBanner) tm.navBanner else MaterialTheme.colorScheme.surface
    val titleColor = if (isTurnBanner) tm.onNavBanner else MaterialTheme.colorScheme.onSurface
    val metaColor = if (isTurnBanner) tm.onNavBanner.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        shadowElevation = 6.dp,
        border = if (isTurnBanner) null else BorderStroke(Dp.Hairline, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            if (!isTurnBanner) {
                Box(Modifier.width(4.5.dp).fillMaxHeight().background(modeAccent))
            }
            Column(
                Modifier.weight(1f).padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        "Leg ${legIndex + 1} of ${route.legs.size}",
                        style = MaterialTheme.typography.labelMedium.tabular(),
                        color = metaColor,
                    )
                    LegProgressBar(
                        legCount = route.legs.size,
                        currentIndex = legIndex,
                        activeColor = if (isTurnBanner) Color.White else modeAccent,
                        trackColor = if (isTurnBanner) Color.White.copy(alpha = 0.24f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.weight(1f),
                    )
                    if (leg.mode == TripMode.TRANSIT) {
                        leg.transitLines.firstOrNull()?.badgeName?.let { badge ->
                            LineBadge(badge, modeAccent)
                        }
                    }
                }
                if (turn != null) {
                    TurnRow(turn, onBanner = tm.onNavBanner)
                } else {
                    Text(
                        cardTitle(
                            route, legIndex, along,
                            liveDepartAt = liveDeparture(update, legIndex),
                            boardAt = line.ride?.boardAt ?: 0.0,
                        ),
                        style = MaterialTheme.typography.titleLarge.tabular(),
                        color = titleColor,
                    )
                }
                LegCardFooter(
                    status,
                    canGoBack = legIndex > 0,
                    canGoOn = legIndex < route.legs.lastIndex,
                    onBanner = isTurnBanner,
                    onPrevious = onPrevious,
                    onNext = onNext,
                )
            }
        }
    }
}

// Prev leg on the left, the live status in the middle and Next leg on the right, each button only when there's a leg
@Composable
private fun LegCardFooter(
    status: LiveStatus?,
    canGoBack: Boolean,
    canGoOn: Boolean,
    onBanner: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (canGoBack) LegStepButton("Prev leg", onBanner, onPrevious)
        Box(Modifier.weight(1f)) {
            status?.let { LiveStatusBadge(it) }
        }
        if (canGoOn) LegStepButton("Next leg", onBanner, onNext)
    }
}

@Composable
private fun LegStepButton(label: String, onBanner: Boolean, onClick: () -> Unit) {
    FilledTonalButton(
        onClick = onClick,
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
        colors = if (onBanner) {
            ButtonDefaults.filledTonalButtonColors(
                containerColor = Color.White.copy(alpha = 0.16f),
                contentColor = Color.White,
            )
        } else {
            ButtonDefaults.filledTonalButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                contentColor = MaterialTheme.colorScheme.onSurface,
            )
        },
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun LegProgressBar(
    legCount: Int,
    currentIndex: Int,
    activeColor: Color,
    trackColor: Color,
    modifier: Modifier = Modifier,
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        repeat(legCount) { idx ->
            val color = when {
                idx < currentIndex -> activeColor.copy(alpha = 0.45f)
                idx == currentIndex -> activeColor
                else -> trackColor
            }
            Box(Modifier.weight(1f).height(4.dp).clip(CircleShape).background(color))
        }
    }
}

@Composable
private fun LiveStatusBadge(status: LiveStatus) {
    val tm = MaterialTheme.trailmixColors
    val pulse = rememberInfiniteTransition(label = "liveDot")
    val dotAlpha by pulse.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
        label = "liveDotAlpha",
    )
    val (dotColor, textColor) = when {
        status.cancelled -> MaterialTheme.colorScheme.error to MaterialTheme.colorScheme.error
        status.late -> tm.warning to MaterialTheme.colorScheme.error
        status.live -> tm.liveOnTime to tm.liveOnTime
        else -> tm.mutedInk to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        Box(
            Modifier
                .size(7.dp)
                .alpha(if (status.live && !status.cancelled) dotAlpha else 1f)
                .background(dotColor, CircleShape),
        )
        Text(
            status.text,
            style = MaterialTheme.typography.labelLarge.tabular(),
            color = textColor,
        )
    }
}

// Service alert banner: warm amber for detours/delays, crimson for no-service, smooth spring expand
@Composable
private fun AlertBanner(alerts: List<LiveAlert>) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val chevronAngle by animateFloatAsState(if (expanded) 180f else 0f, label = "alertChevron")
    val severe = alerts.any { it.effect == "NO_SERVICE" }
    val tm = MaterialTheme.trailmixColors
    val container = if (severe) MaterialTheme.colorScheme.errorContainer else tm.warningContainer
    val content = if (severe) MaterialTheme.colorScheme.onErrorContainer else tm.onWarningContainer
    val border = (if (severe) MaterialTheme.colorScheme.error else tm.warning).copy(alpha = 0.28f)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow))
            .clickable { expanded = !expanded },
        shape = RoundedCornerShape(16.dp),
        color = container,
        contentColor = content,
        shadowElevation = 4.dp,
        border = BorderStroke(Dp.Hairline, border),
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(Icons.Filled.Warning, contentDescription = "Service alert", modifier = Modifier.size(20.dp).padding(top = 1.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                (if (expanded) alerts else alerts.take(1)).forEach { alert ->
                    Text(effectLabel(alert.effect), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Text(
                        alert.header,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = if (expanded) Int.MAX_VALUE else ALERT_COLLAPSED_LINES,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (expanded) alert.description?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                }
                if (!expanded) moreAlertsText(alerts.size)?.let { Text(it, style = MaterialTheme.typography.labelMedium) }
            }
            Icon(
                Icons.Filled.KeyboardArrowDown,
                contentDescription = null,
                modifier = Modifier.size(20.dp).rotate(chevronAngle),
            )
        }
    }
}

@Composable
private fun TurnRow(turn: UpcomingTurn, onBanner: Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier.size(50.dp).background(Color.White.copy(alpha = 0.16f), RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Filled.KeyboardArrowUp,
                contentDescription = null,
                tint = onBanner,
                modifier = Modifier.size(ARROW_SIZE).rotate(maneuverAngle(turn.step.maneuver)),
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                turnDistanceText(turn.metres),
                style = MaterialTheme.typography.headlineMedium.tabular(),
                color = onBanner,
            )
            Text(
                turn.step.instruction,
                style = MaterialTheme.typography.titleMedium,
                color = onBanner.copy(alpha = 0.92f),
            )
        }
    }
}

// Docked bottom telemetry bar: tabular ETA, remaining distance, and calm crimson End pill
@Composable
private fun BottomBar(arrival: String, remaining: String?, enabled: Boolean, onEnd: () -> Unit) {
    Surface(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        shadowElevation = 12.dp,
        border = BorderStroke(Dp.Hairline, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            Modifier.navigationBarsPadding().padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    arrival,
                    style = MaterialTheme.typography.titleLarge.tabular(),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                remaining?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodyMedium.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Button(
                onClick = onEnd,
                enabled = enabled,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.error,
                ),
                contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
            ) {
                Text("End", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun EndEarlyDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("End trip early?") },
        text = { Text("You're not at your destination yet. The trip will be cancelled, so it won't count in your totals.") },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("End trip", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Keep going") } },
    )
}

// Calm celebratory arrival summary on the warm canvas
@Composable
private fun FinishedTrip(trip: Trip, onDone: () -> Unit) {
    val tm = MaterialTheme.trailmixColors
    Box(
        Modifier.fillMaxSize().padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 4.dp,
            border = BorderStroke(Dp.Hairline, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(
                Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier.size(56.dp).background(tm.savingsContainer, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Filled.Check,
                        contentDescription = null,
                        tint = tm.savings,
                        modifier = Modifier.size(28.dp),
                    )
                }
                Text("You've arrived", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
                Text(
                    "${trip.origin.label} \u2192 ${trip.destination.label}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(Modifier.padding(vertical = 14.dp, horizontal = 16.dp), contentAlignment = Alignment.Center) {
                        Text(
                            finishedText(trip),
                            style = MaterialTheme.typography.titleMedium.tabular(),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Button(
                    onClick = onDone,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                ) { Text("Done") }
            }
        }
    }
}

@Composable
private fun KeepScreenOn() {
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
}
