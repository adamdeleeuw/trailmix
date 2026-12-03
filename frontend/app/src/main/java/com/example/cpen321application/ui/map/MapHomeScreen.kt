package com.example.cpen321application.ui.map

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.material3.rememberStandardBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cpen321application.R
import com.example.cpen321application.data.BackendApi
import com.example.cpen321application.data.DataStoreRecentSearchStore
import com.example.cpen321application.data.DataStoreSessionStore
import com.example.cpen321application.data.GooglePlaceSearch
import com.example.cpen321application.data.LOCATION_PERMISSIONS
import com.example.cpen321application.data.PlanPlace
import com.example.cpen321application.data.RouteOption
import com.example.cpen321application.data.TripMode
import com.example.cpen321application.data.YOUR_LOCATION
import com.example.cpen321application.data.currentLocation
import com.example.cpen321application.data.hasLocationPermission
import com.example.cpen321application.ui.main.TripHistoryViewModel
import com.example.cpen321application.ui.planning.PlanningScreen
import com.example.cpen321application.ui.planning.PlanningViewModel
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.CameraPositionState
import com.google.maps.android.compose.rememberCameraPositionState
import kotlin.math.max
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

private const val DOWNTOWN_LAT = 49.2827
private const val DOWNTOWN_LNG = -123.1207
private const val CITY_ZOOM = 12f
private const val STREET_ZOOM = 16f
private val SEARCH_BAR_SPACE = 88.dp // the search bar and its margins, so the compass shows below it
private val MAP_CONTROL_SIZE = 44.dp
private val SHEET_SHAPE = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)

/** The Map tab's view models, made once per tab so they survive switching tabs. */
private class MapModels(
    val search: MapSearchViewModel,
    val spots: ParkingSpotsViewModel,
    val planner: PlanningViewModel,
    val planningSearch: MapSearchViewModel, // Planning's own search box, apart from the tab's search bar
)

/**
 * The Map tab's home: a floating search pill, the user's parking spots as P markers,
 * a sheet for the chosen place, and calm Apple Maps-inspired map controls.
 */
@Composable
fun MapHomeScreen(
    trips: TripHistoryViewModel,
    planAgain: RouteOption?,
    onPlanAgainOpened: () -> Unit,
    onUnauthorized: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current.applicationContext
    val places = remember { GooglePlaceSearch(context) }
    val recents = remember { DataStoreRecentSearchStore(context) }
    val models = MapModels(
        search = viewModel { MapSearchViewModel(places, recents) },
        spots = viewModel { ParkingSpotsViewModel(BackendApi, places, DataStoreSessionStore(context)) },
        planner = viewModel { PlanningViewModel(BackendApi, BackendApi, DataStoreSessionStore(context)) },
        planningSearch = viewModel(key = "planning-search") { MapSearchViewModel(places, recents) },
    )
    var planning by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) { models.spots.loadSpots(onUnauthorized) }
    LaunchedEffect(planAgain) {
        planAgain?.let { route ->
            // walking alone isn't a mode the Planner takes, so a walk-only trip plans with the defaults
            val modes = route.legs.map { it.mode }.filter { it != TripMode.WALK }.toSet().ifEmpty { null }
            models.planner.start(to = route.legs.last().to, from = route.legs.first().from, tripModes = modes)
            planning = true
            onPlanAgainOpened()
        }
    }

    if (planning) {
        val planner = models.planner
        BackHandler {
            when {
                planner.editingEnd != null -> {
                    models.planningSearch.clear()
                    planner.closeSearch()
                }
                planner.isPreviewing -> planner.closePreview()
                else -> planning = false
            }
        }
        PlanningScreen(planner, models.planningSearch, trips, onClose = { planning = false }, onUnauthorized, modifier)
        return
    }
    val spots = models.spots
    BackHandler(enabled = spots.selected != null || models.search.isActive) {
        if (spots.selected != null) spots.closeSheet() else models.search.clear()
    }
    val openPlanning = { place: SelectedPlace, here: LatLng? ->
        models.planner.start(
            to = PlanPlace(place.name, place.location, place.placeId),
            from = here?.let { PlanPlace(YOUR_LOCATION, it) },
        )
        planning = true
    }
    MapHome(models, onDirections = openPlanning, modifier)
    spots.form?.let { ParkingSpotDialog(spots, it, onUnauthorized) }
    if (spots.isConfirmingRemove) RemoveSpotDialog(spots, onUnauthorized)
}

// the map with the sheet under it and the search bar and buttons over it
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MapHome(models: MapModels, onDirections: (SelectedPlace, LatLng?) -> Unit, modifier: Modifier) {
    val search = models.search
    val spots = models.spots
    val location = rememberLocationState()
    val haptics = LocalHapticFeedback.current
    val camera = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(DOWNTOWN_LAT, DOWNTOWN_LNG), CITY_ZOOM)
    }
    val sheetState = rememberBottomSheetScaffoldState(
        rememberStandardBottomSheetState(initialValue = SheetValue.Hidden, skipHiddenState = false),
    )
    val snackbar = remember { SnackbarHostState() }
    var summaryHeightPx by remember { mutableIntStateOf(0) }
    val isOpen = spots.selected != null
    val peekHeight = if (isOpen) with(LocalDensity.current) { summaryHeightPx.toDp() } else 0.dp

    CameraEffects(location, camera, spots)
    SheetEffects(sheetState.bottomSheetState, isOpen, spots::closeSheet)
    ShowMessage(snackbar, spots.message, spots::messageShown)

    val gestures = mapGestures(search, spots, LocalFocusManager.current, haptics)
    BottomSheetScaffold(
        scaffoldState = sheetState,
        sheetPeekHeight = peekHeight,
        sheetSwipeEnabled = isOpen,
        sheetDragHandle = null, // the sheet draws its own, so the handle counts in the peek height
        sheetShape = SHEET_SHAPE,
        sheetContainerColor = MaterialTheme.colorScheme.surface,
        sheetTonalElevation = 0.dp,
        sheetShadowElevation = 12.dp,
        sheetContent = { SheetContent(spots, location, onDirections, gestures.closePlace) { summaryHeightPx = it } },
        snackbarHost = { SnackbarHost(snackbar) },
        modifier = modifier,
    ) {
        Box(Modifier.fillMaxSize()) {
            val mapPadding = PaddingValues(top = SEARCH_BAR_SPACE, bottom = peekHeight)
            ParkingMap(camera, location.granted, spots, mapPadding, gestures.taps)
            MapStatusBarScrim(Modifier.align(Alignment.TopCenter))
            MapSearchBar(
                search,
                onPick = { suggestion -> search.pick(suggestion, spots::showPlace) },
                onClear = gestures.closePlace,
                modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp).fillMaxWidth(),
            )
            // the buttons ride above the sheet, clear of the Google logo
            MapButtons(location, camera, Modifier.align(Alignment.BottomEnd).padding(bottom = peekHeight))
        }
    }
}

/** How the selected place is closed, by the sheet's X or the search's clear button, and what taps on the map do. */
private class MapGestures(val closePlace: () -> Unit, val taps: MapTaps)

private fun mapGestures(
    search: MapSearchViewModel,
    spots: ParkingSpotsViewModel,
    focus: FocusManager,
    haptics: HapticFeedback,
): MapGestures {
    val startOver = {
        focus.clearFocus()
        search.clear()
    }
    val closePlace = {
        startOver()
        spots.closeSheet()
    }
    val taps = MapTaps(
        onPoi = { placeId, name, at ->
            startOver()
            spots.showPoi(placeId, name, at)
        },
        onEmpty = { if (spots.selected != null) closePlace() else focus.clearFocus() },
        onLongPress = {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            startOver()
            spots.dropPin(it)
        },
    )
    return MapGestures(closePlace, taps)
}

// the place sheet, or nothing while no place is selected
@Composable
private fun SheetContent(
    spots: ParkingSpotsViewModel,
    location: LocationState,
    onDirections: (SelectedPlace, LatLng?) -> Unit,
    onClose: () -> Unit,
    onSummaryHeight: (Int) -> Unit,
) {
    val selected = spots.selected
    if (selected == null) {
        Spacer(Modifier.height(1.dp)) // the sheet needs some content even while it's hidden
        return
    }
    val actions = PlaceSheetActions(
        { onDirections(selected, location.position) },
        spots::openSaveDialog,
        spots::openEditDialog,
        spots::askToRemove,
        onClose,
    )
    PlaceSheet(selected, spots.selectedSpot, location.distanceTo(selected.location), actions, onSummaryHeight)
}

// peeks the sheet when a place is selected and hides it when none is; a swipe down past the peek closes the place
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SheetEffects(sheet: SheetState, isOpen: Boolean, onSwipedAway: () -> Unit) {
    LaunchedEffect(isOpen) { if (isOpen) sheet.partialExpand() else sheet.hide() }
    LaunchedEffect(sheet) {
        // skips the starting value, so coming back to the tab doesn't close a place that's still open
        snapshotFlow { sheet.currentValue }.drop(1).collect { if (it == SheetValue.Hidden) onSwipedAway() }
    }
}

// pans to the user once, the first time location is allowed, and to each place opened from search or a tap
@Composable
private fun CameraEffects(location: LocationState, camera: CameraPositionState, spots: ParkingSpotsViewModel) {
    var startedAtUser by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(location.granted) {
        if (location.granted) {
            val here = location.refresh()
            if (here != null && !startedAtUser) camera.move(CameraUpdateFactory.newLatLngZoom(here, CITY_ZOOM))
            startedAtUser = startedAtUser || here != null
        }
    }
    LaunchedEffect(spots.focus) {
        spots.focus?.let {
            // zooms in to street level from further out, but never zooms out from closer in
            camera.animate(CameraUpdateFactory.newLatLngZoom(it, max(camera.position.zoom, STREET_ZOOM)))
        }
        spots.focusHandled()
    }
}

@Composable
private fun ShowMessage(snackbar: SnackbarHostState, message: String?, onShown: () -> Unit) {
    LaunchedEffect(message) {
        if (message != null) {
            snackbar.showSnackbar(message)
            onShown()
        }
    }
}

// Grouped +/- vertical pill and circular recenter control at the bottom right
@Composable
private fun MapButtons(location: LocationState, camera: CameraPositionState, modifier: Modifier) {
    val scope = rememberCoroutineScope()
    val border = BorderStroke(Dp.Hairline, MaterialTheme.colorScheme.outlineVariant)
    Column(
        modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 4.dp,
            border = border,
        ) {
            Column(Modifier.width(MAP_CONTROL_SIZE)) {
                ZoomControlCell("+", "Zoom in") { scope.launch { camera.animate(CameraUpdateFactory.zoomIn()) } }
                HorizontalDivider(thickness = Dp.Hairline, color = MaterialTheme.colorScheme.outlineVariant)
                ZoomControlCell("\u2212", "Zoom out") { scope.launch { camera.animate(CameraUpdateFactory.zoomOut()) } }
            }
        }
        Surface(
            onClick = {
                scope.launch {
                    location.recenter()?.let { camera.animate(CameraUpdateFactory.newLatLngZoom(it, STREET_ZOOM)) }
                }
            },
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 4.dp,
            border = border,
            modifier = Modifier.size(MAP_CONTROL_SIZE),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(R.drawable.ic_recenter),
                    contentDescription = "Recenter on my location",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun ZoomControlCell(symbol: String, description: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(MAP_CONTROL_SIZE)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            symbol,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 20.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

// asks for location the first time the tab opens, and shows the explanation when the recenter button asks for it
@Composable
private fun rememberLocationState(): LocationState {
    val context = LocalContext.current.applicationContext
    val check = { hasLocationPermission(context) }
    val locate: suspend () -> LatLng? = { currentLocation(context) }
    val state = rememberSaveable(saver = LocationState.saver(check, locate)) { LocationState(check, locate) }
    val launcher = rememberLauncherForActivityResult(RequestMultiplePermissions()) { result ->
        state.onPermissionResult(result.values.any { it })
    }
    state.request = { launcher.launch(LOCATION_PERMISSIONS) }

    LaunchedEffect(Unit) { state.askOnOpen() }
    if (state.showOffDialog) LocationOffDialog(onDismiss = state::dismissOffDialog)
    return state
}
