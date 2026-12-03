package com.example.cpen321application.ui.planning

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.material3.rememberStandardBottomSheetState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.cpen321application.R
import com.example.cpen321application.data.PlanPlace
import com.example.cpen321application.data.YOUR_LOCATION
import com.example.cpen321application.ui.main.TripHistoryViewModel
import com.example.cpen321application.ui.map.CollapsedSheetHandle
import com.example.cpen321application.ui.map.MapSearchBar
import com.example.cpen321application.ui.map.MapSearchViewModel
import com.example.cpen321application.ui.map.MapStatusBarScrim
import com.example.cpen321application.ui.map.SheetDragPill
import com.example.cpen321application.ui.map.rememberDestinationMarkerIcon
import com.example.cpen321application.ui.map.rememberOriginMarkerIcon
import com.example.cpen321application.ui.map.rememberTrailmixMapProperties
import com.example.cpen321application.ui.theme.trailmixColors
import com.google.android.gms.maps.model.CameraPosition
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import kotlinx.coroutines.launch

private val SELECTED_BLUE = DRIVE_BLUE
private val OTHER_GREY = Color(0xFF949B97)
private const val SELECTED_WIDTH = 14f
private const val OTHER_WIDTH = 10f
internal const val LOADING_ALPHA = 0.4f // old routes fade while a new plan loads
private const val ROUTE_PADDING_PX = 120 // space around a route when the map fits to it
private val SHEET_SHAPE = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)

/**
 * Planning mode: the trip bar at the top, routes in a draggable bottom sheet, and
 * every route on the map (selected route cased in cobalt, alternatives in muted slate).
 */
@Composable
fun PlanningScreen(
    planner: PlanningViewModel,
    search: MapSearchViewModel,
    trips: TripHistoryViewModel,
    onClose: () -> Unit,
    onUnauthorized: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(planner.sessionExpired) {
        if (planner.sessionExpired) {
            planner.sessionExpiredShown()
            onUnauthorized()
        }
    }
    if (planner.isPreviewing) {
        TripPreview(planner, trips, onUnauthorized, modifier)
        return
    }
    PlanningLayout(planner, search, onClose, modifier)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlanningLayout(planner: PlanningViewModel, search: MapSearchViewModel, onClose: () -> Unit, modifier: Modifier) {
    var topPx by remember { mutableIntStateOf(0) }
    var peekPx by remember { mutableIntStateOf(0) }
    var handlePx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val peek = with(density) { peekPx.toDp() }
    val scope = rememberCoroutineScope()
    // dragging down past the peek hides the sheet, leaving only its handle over the map
    val sheet = rememberBottomSheetScaffoldState(
        rememberStandardBottomSheetState(initialValue = SheetValue.PartiallyExpanded, skipHiddenState = false),
    )
    val collapsed = sheet.bottomSheetState.targetValue == SheetValue.Hidden
    val mapBottom = if (collapsed) with(density) { handlePx.toDp() } else peek
    BottomSheetScaffold(
        scaffoldState = sheet,
        sheetPeekHeight = peek,
        sheetShape = SHEET_SHAPE,
        sheetContainerColor = MaterialTheme.colorScheme.surface,
        sheetTonalElevation = 0.dp,
        sheetShadowElevation = 12.dp,
        sheetDragHandle = { SheetDragPill() },
        sheetContent = {
            // a hidden sheet still sits just under the map, behind the tab bar, so screen readers skip it
            val hidden = sheet.bottomSheetState.currentValue == SheetValue.Hidden
            Box(if (hidden) Modifier.clearAndSetSemantics {} else Modifier) {
                RoutesSheet(planner, onClose, onPeekHeight = { peekPx = it })
            }
        },
        modifier = modifier.clipToBounds(),
    ) {
        Box(Modifier.fillMaxSize()) {
            PlanningMap(planner, top = with(density) { topPx.toDp() }, bottom = mapBottom)
            if (collapsed) {
                CollapsedSheetHandle(
                    onExpand = { scope.launch { sheet.bottomSheetState.partialExpand() } },
                    modifier = Modifier.align(Alignment.BottomCenter).onSizeChanged { handlePx = it.height },
                )
            }
            MapStatusBarScrim(Modifier.align(Alignment.TopCenter))
            TripBar(
                planner,
                onClose,
                Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .onSizeChanged { topPx = it.height },
            )
            planner.editingEnd?.let { end -> EndSearch(planner, search, end) }
        }
    }
}

// the search box over Planning, for changing the start or the destination
@Composable
private fun EndSearch(planner: PlanningViewModel, search: MapSearchViewModel, end: TripEnd) {
    val close = {
        search.clear()
        planner.closeSearch()
    }
    val pickPlace = { place: PlanPlace ->
        search.clear()
        planner.pickPlace(place)
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f)),
    ) {
        Surface(
            modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(14.dp).fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 8.dp,
            border = BorderStroke(Dp.Hairline, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(Modifier.padding(bottom = 12.dp)) {
                Row(
                    Modifier.fillMaxWidth().padding(start = 4.dp, end = 12.dp, top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = close) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Close search",
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Text(
                        if (end == TripEnd.START) "Choose start point" else "Choose destination",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                planner.myLocation?.let { here ->
                    Row(
                        modifier = Modifier
                            .padding(horizontal = 14.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { pickPlace(here) }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            Modifier
                                .size(10.dp)
                                .background(MaterialTheme.trailmixColors.drive, CircleShape),
                        )
                        Text(
                            YOUR_LOCATION,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.trailmixColors.drive,
                        )
                    }
                }
                MapSearchBar(
                    search,
                    onPick = { suggestion ->
                        search.pick(suggestion) { picked -> pickPlace(PlanPlace(picked.name, picked.location, picked.placeId)) }
                    },
                    onClear = search::clear,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp).fillMaxWidth(),
                )
            }
        }
    }
}

// every route as a cased line, the selected one drawn cobalt on top, plus minimalist origin and destination markers
@Composable
private fun PlanningMap(planner: PlanningViewModel, top: Dp, bottom: Dp) {
    val camera = rememberCameraPositionState { position = CameraPosition.fromLatLngZoom(VANCOUVER, 12f) }
    var loaded by remember { mutableStateOf(false) }
    val selected = planner.selectedRoute
    val fade = if (planner.status == PlanStatus.LOADING) LOADING_ALPHA else 1f
    val mapProperties = rememberTrailmixMapProperties()
    val originColor = MaterialTheme.trailmixColors.drive
    val destinationColor = MaterialTheme.trailmixColors.destination

    // fits the map to the selected route once the map can measure itself,
    // and again when the sheet changes how much of the map it covers
    LaunchedEffect(selected, loaded, bottom) {
        if (loaded) camera.showAll(selected?.let(::routePoints).orEmpty(), ROUTE_PADDING_PX)
    }

    GoogleMap(
        modifier = Modifier.fillMaxSize(),
        cameraPositionState = camera,
        properties = mapProperties,
        uiSettings = MapUiSettings(
            zoomControlsEnabled = false,
            mapToolbarEnabled = false,
        ),
        contentPadding = PaddingValues(top = top, bottom = bottom),
        onMapLoaded = { loaded = true },
    ) {
        planner.options.forEachIndexed { index, route ->
            key(route) {
                val isSelected = index == planner.selectedIndex
                CasedPolyline(
                    points = remember(route) { routePoints(route) },
                    color = (if (isSelected) SELECTED_BLUE else OTHER_GREY).copy(alpha = fade),
                    width = if (isSelected) SELECTED_WIDTH else OTHER_WIDTH,
                    zIndex = if (isSelected) 1f else 0f,
                    casingAlpha = if (isSelected) 0.9f else 0.5f,
                    clickable = true,
                    onClick = { planner.select(index) },
                )
            }
        }
        planner.origin?.let {
            val originIcon = rememberOriginMarkerIcon(originColor)
            Marker(
                state = remember(it) { MarkerState(it.location) },
                title = it.label,
                icon = originIcon,
                anchor = Offset(0.5f, 0.5f),
            )
        }
        planner.destination?.let {
            val destinationIcon = rememberDestinationMarkerIcon(destinationColor)
            Marker(
                state = remember(it) { MarkerState(it.location) },
                title = it.label,
                icon = destinationIcon,
            )
        }
    }
}

// back, the selected route's places and modes top to bottom, and swap
@Composable
private fun TripBar(planner: PlanningViewModel, onClose: () -> Unit, modifier: Modifier) {
    val lines = topBarLines(
        origin = planner.origin?.label ?: "Choose start point",
        destination = planner.destination?.label ?: "Choose destination",
        route = planner.selectedRoute,
    )
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 5.dp,
        border = BorderStroke(Dp.Hairline, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onClose) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
            Column(
                Modifier.weight(1f).padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                lines.forEach { line ->
                    when (line) {
                        is TripLine.Stop -> StopLine(line, onClick = tapToSearch(planner, line.kind))
                        is TripLine.Connector -> ConnectorLine(line.text)
                    }
                }
            }
            IconButton(
                onClick = planner::swap,
                modifier = Modifier.semantics { contentDescription = "Swap start and destination" },
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_swap_vert),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

private val MARKER_SIZE = 18.dp

// the start and destination can be tapped to change them by search; a parking spot can't
private fun tapToSearch(planner: PlanningViewModel, kind: StopKind): (() -> Unit)? = when (kind) {
    StopKind.START -> { { planner.openSearch(TripEnd.START) } }
    StopKind.END -> { { planner.openSearch(TripEnd.DESTINATION) } }
    StopKind.TRANSFER -> null
}

@Composable
private fun StopLine(stop: TripLine.Stop, onClick: (() -> Unit)?) {
    val isEditable = onClick != null
    val rowModifier = if (isEditable) {
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
    } else {
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 3.dp)
    }
    Row(
        rowModifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.size(MARKER_SIZE), contentAlignment = Alignment.Center) {
            when (stop.kind) {
                StopKind.START -> Box(
                    Modifier
                        .size(10.dp)
                        .background(MaterialTheme.trailmixColors.drive, CircleShape),
                )
                StopKind.TRANSFER -> Box(
                    Modifier
                        .size(17.dp)
                        .background(MaterialTheme.trailmixColors.drive, RoundedCornerShape(4.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("P", color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
                StopKind.END -> Box(
                    Modifier
                        .size(10.dp)
                        .background(MaterialTheme.trailmixColors.destination, CircleShape),
                )
            }
        }
        Text(
            stop.label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isEditable) FontWeight.Medium else FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// clean vector dotted rail between two places, saying how that leg is travelled
@Composable
private fun ConnectorLine(text: String) {
    val dotColor = MaterialTheme.colorScheme.outline
    Row(
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 1.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Canvas(Modifier.width(MARKER_SIZE).height(16.dp)) {
            val x = size.width / 2f
            listOf(3f, 8f, 13f).forEach { yDp ->
                drawCircle(color = dotColor, radius = 1.3.dp.toPx(), center = Offset(x, yDp.dp.toPx()))
            }
        }
        Text(
            text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
