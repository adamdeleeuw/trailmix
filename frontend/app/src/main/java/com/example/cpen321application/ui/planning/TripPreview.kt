package com.example.cpen321application.ui.planning

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.material3.rememberStandardBottomSheetState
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.cpen321application.data.PlanLeg
import com.example.cpen321application.data.RouteLabel
import com.example.cpen321application.data.RouteOption
import com.example.cpen321application.data.TripMode
import com.example.cpen321application.ui.main.LocalSnackbarLift
import com.example.cpen321application.ui.main.TripHistoryViewModel
import com.example.cpen321application.ui.map.COLLAPSED_HANDLE_HEIGHT
import com.example.cpen321application.ui.map.MapStatusBarScrim
import com.example.cpen321application.ui.map.SheetDragPill
import com.example.cpen321application.ui.map.rememberDestinationMarkerIcon
import com.example.cpen321application.ui.map.rememberOriginMarkerIcon
import com.example.cpen321application.ui.map.rememberParkingTransferMarkerIcon
import com.example.cpen321application.ui.map.rememberStopMarkerIcon
import com.example.cpen321application.ui.map.rememberTrailmixMapProperties
import com.example.cpen321application.ui.theme.tabular
import com.example.cpen321application.ui.theme.trailmixColors
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptor
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.Dot
import com.google.android.gms.maps.model.Gap
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import java.time.Instant
import kotlinx.coroutines.launch

private const val WALK_GAP_PX = 12f
private const val ROUTE_PADDING_PX = 120
private const val ROW_ZOOM = 16f // close enough to see the stop or the parkade
private val TIMELINE_MAX_HEIGHT = 310.dp
private val DOT_SIZE = 11.dp
private val ACTION_BUTTON_HEIGHT = 48.dp

/** What the Trip Preview sheet's drag handle is called, for accessibility and tests. */
const val PREVIEW_HANDLE_DESCRIPTION = "Drag to show or hide trip details"
private val PREVIEW_SHEET_SHAPE = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)

/**
 * Trip Preview for the route selected in Planning, with **Start** and **Save for later**.
 */
@Composable
fun TripPreview(planner: PlanningViewModel, trips: TripHistoryViewModel, onUnauthorized: () -> Unit, modifier: Modifier = Modifier) {
    val route = planner.selectedRoute ?: return
    val arriveBy = planner.arriveBy
    val haptics = LocalHapticFeedback.current
    RoutePreview(route, arriveBy, labelText(route.label), onBack = planner::closePreview, modifier) {
        Button(
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                trips.startRoute(route, arriveBy, onUnauthorized)
            },
            enabled = !trips.isChanging,
            shape = CircleShape,
            modifier = Modifier.weight(1f).height(ACTION_BUTTON_HEIGHT),
        ) { Text("Start") }
        OutlinedButton(
            onClick = { trips.save(route, arriveBy, onUnauthorized) },
            enabled = !trips.isChanging,
            shape = CircleShape,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.weight(1f).height(ACTION_BUTTON_HEIGHT),
        ) { Text("Save for later") }
    }
}

/**
 * One route in detail, for Planning's Trip Preview and a trip opened from History.
 * The details sit in a sheet that can be dragged down to just its handle, to see the whole map.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutePreview(
    route: RouteOption,
    arriveBy: Instant?,
    label: String?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    endLocation: LatLng? = null,
    buttons: @Composable RowScope.() -> Unit,
) {
    val camera = rememberCameraPositionState { position = CameraPosition.fromLatLngZoom(VANCOUVER, 12f) }
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    var panelPx by remember { mutableIntStateOf(0) }
    val sheet = rememberBottomSheetScaffoldState(
        rememberStandardBottomSheetState(initialValue = SheetValue.Expanded, skipHiddenState = true),
    )
    // collapsed, only the handle shows; the tab bar below already keeps clear of the navigation bar
    val peek = COLLAPSED_HANDLE_HEIGHT
    val isExpanded = sheet.bottomSheetState.targetValue == SheetValue.Expanded
    val isCollapsed = sheet.bottomSheetState.currentValue == SheetValue.PartiallyExpanded
    val bottom = if (isExpanded) with(density) { panelPx.toDp() } + COLLAPSED_HANDLE_HEIGHT else peek
    // trip messages show above the sheet, so they don't cover Start and Save for later
    val snackbarLift = LocalSnackbarLift.current
    LaunchedEffect(snackbarLift, bottom) { snackbarLift?.value = bottom }
    DisposableEffect(snackbarLift) { onDispose { snackbarLift?.value = 0.dp } }

    BottomSheetScaffold(
        scaffoldState = sheet,
        sheetPeekHeight = peek,
        sheetShape = PREVIEW_SHEET_SHAPE,
        sheetContainerColor = MaterialTheme.colorScheme.surface,
        sheetTonalElevation = 0.dp,
        sheetShadowElevation = 12.dp,
        sheetDragHandle = { SheetDragPill(Modifier.semantics { contentDescription = PREVIEW_HANDLE_DESCRIPTION }) },
        sheetContent = {
            PreviewPanel(
                route,
                arriveBy,
                label,
                onRow = { row ->
                    scope.launch { camera.animate(CameraUpdateFactory.newLatLngZoom(row.endAt ?: row.at, ROW_ZOOM)) }
                },
                buttons,
                // collapsed, the details sit behind the tab bar, so screen readers skip them
                modifier = Modifier
                    .onSizeChanged { panelPx = it.height }
                    .then(if (isCollapsed) Modifier.clearAndSetSemantics {} else Modifier),
            )
        },
        modifier = modifier,
    ) {
        PreviewOverlay(route, camera, bottom, endLocation, onBack)
    }
}

// the map with the back button and status bar scrim over it
@Composable
private fun PreviewOverlay(
    route: RouteOption,
    camera: com.google.maps.android.compose.CameraPositionState,
    bottom: Dp,
    endLocation: LatLng?,
    onBack: () -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        PreviewMap(route, camera, bottom, endLocation = endLocation)
        MapStatusBarScrim(Modifier.align(Alignment.TopCenter))
        Surface(
            onClick = onBack,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 4.dp,
            border = BorderStroke(Dp.Hairline, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.align(Alignment.TopStart).statusBarsPadding().padding(14.dp).size(44.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun PreviewMap(route: RouteOption, camera: com.google.maps.android.compose.CameraPositionState, bottom: Dp, endLocation: LatLng?) {
    var loaded by remember { mutableStateOf(false) }
    val mapProperties = rememberTrailmixMapProperties()
    LaunchedEffect(route, loaded, endLocation, bottom) {
        if (loaded) camera.showAll(routePoints(route) + listOfNotNull(endLocation), ROUTE_PADDING_PX)
    }
    GoogleMap(
        modifier = Modifier.fillMaxSize(),
        cameraPositionState = camera,
        properties = mapProperties,
        uiSettings = MapUiSettings(zoomControlsEnabled = false, mapToolbarEnabled = false),
        contentPadding = PaddingValues(bottom = bottom),
        onMapLoaded = { loaded = true },
    ) {
        route.legs.forEachIndexed { i, leg ->
            key(i) { LegLine(leg) }
        }
        PreviewMarkers(route)
        BicycleLegMarkers(route)
        endLocation?.let {
            Marker(
                state = remember(it) { MarkerState(it) },
                title = "Last known location when trip ended",
                icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE),
                zIndex = 3f,
            )
        }
    }
}

// one leg's cased line, using its routed geometry and mode-specific style
@Composable
private fun LegLine(leg: PlanLeg) {
    val points = remember(leg.polyline) { legPoints(leg) }
    if (points.size < 2) return
    val style = mapLegStyle(leg.mode, leg.transitLines.firstOrNull()?.colour)
    CasedPolyline(
        points = points,
        color = style.colour,
        width = style.width,
        pattern = if (style.dotted) listOf(Dot(), Gap(WALK_GAP_PX)) else null,
        zIndex = style.zIndex,
    )
}

@Composable
internal fun BicycleLegMarkers(route: RouteOption) {
    if (route.legs.none { it.mode == TripMode.BICYCLE }) return
    val icon = rememberBicycleMarkerIcon()
    route.legs.forEachIndexed { index, leg ->
        if (leg.mode == TripMode.BICYCLE) {
            val location = bicycleMarkerLocation(route, index) ?: return@forEachIndexed
            key(index) {
                Marker(
                    state = remember(index, location) { MarkerState(location) },
                    title = "Bicycle leg: ${leg.from.label} to ${leg.to.label}",
                    icon = icon,
                    anchor = Offset(0.5f, 0.5f),
                    zIndex = 2f,
                )
            }
        }
    }
}

@Composable
private fun rememberBicycleMarkerIcon(): BitmapDescriptor {
    val context = LocalContext.current
    return remember(context) { BitmapDescriptorFactory.fromBitmap(bicycleMarkerBitmap(context)) }
}

internal fun bicycleMarkerBitmap(context: Context): Bitmap {
    val size = 64
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bitmap)
    val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE }
    canvas.drawCircle(size / 2f, size / 2f, 31f, ring)
    val background = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = BICYCLE_GREEN.toArgb() }
    canvas.drawCircle(size / 2f, size / 2f, 27f, background)
    val drawable = checkNotNull(context.getDrawable(com.example.cpen321application.R.drawable.ic_bicycle)) {
        "Bicycle marker drawable is missing"
    }
    drawable.mutate()
    drawable.setTint(android.graphics.Color.WHITE)
    drawable.setBounds(16, 16, 48, 48)
    drawable.draw(canvas)
    return bitmap
}

// start, the parking spot (P), each boarding/alighting transit stop dot, and the destination pin
@Composable
private fun PreviewMarkers(route: RouteOption) {
    val first = route.legs.first().from
    val last = route.legs.last().to
    val originIcon = rememberOriginMarkerIcon(MaterialTheme.trailmixColors.drive)
    val parkingIcon = rememberParkingTransferMarkerIcon(MaterialTheme.trailmixColors.drive)
    val destinationIcon = rememberDestinationMarkerIcon(MaterialTheme.trailmixColors.destination)

    Marker(
        state = remember(first) { MarkerState(first.location) },
        title = first.label,
        icon = originIcon,
        anchor = Offset(0.5f, 0.5f),
    )
    route.transferPoints.forEach { spot ->
        key(spot) {
            Marker(
                state = remember(spot) { MarkerState(spot.location) },
                title = "P · ${spot.label}",
                icon = parkingIcon,
                anchor = Offset(0.5f, 0.5f),
                zIndex = 2f,
            )
        }
    }
    val transitStops = route.legs
        .filter { it.mode == TripMode.TRANSIT }
        .flatMap { leg ->
            val colour = lineColour(leg.transitLines.firstOrNull()?.colour)
            listOf(leg.from to colour, leg.to to colour)
        }
        .distinctBy { it.first }
    transitStops.forEach { (stop, colour) ->
        key(stop) {
            val stopIcon = rememberStopMarkerIcon(colour)
            Marker(
                state = remember(stop) { MarkerState(stop.location) },
                title = stop.label,
                icon = stopIcon,
                anchor = Offset(0.5f, 0.5f),
                zIndex = 1.5f,
            )
        }
    }
    Marker(
        state = remember(last) { MarkerState(last.location) },
        title = last.label,
        icon = destinationIcon,
        zIndex = 2.5f,
    )
}

// the summary, the connected vertical timeline, and the docked action bar
@Composable
private fun PreviewPanel(
    route: RouteOption,
    arriveBy: Instant?,
    label: String?,
    onRow: (TimelineRow) -> Unit,
    buttons: @Composable RowScope.() -> Unit,
    modifier: Modifier = Modifier,
) {
    val rows = remember(route, arriveBy) { timelineRows(route, arriveBy) }
    Column(modifier.fillMaxWidth().navigationBarsPadding().padding(top = 6.dp)) {
        Summary(route, arriveBy, label)
        HorizontalDivider(
            Modifier.padding(top = 14.dp),
            thickness = Dp.Hairline,
            color = MaterialTheme.colorScheme.outlineVariant,
        )
        LazyColumn(
            modifier = Modifier.heightIn(max = TIMELINE_MAX_HEIGHT),
            contentPadding = PaddingValues(vertical = 6.dp),
        ) {
            itemsIndexed(rows) { index, row ->
                val prev = rows.getOrNull(index - 1)
                val next = rows.getOrNull(index + 1)
                TimelineItem(
                    row = row,
                    showTopLine = prev != null,
                    showBottomLine = next != null,
                    topLineColor = prev?.let { connectorColor(it, row) },
                    bottomLineColor = next?.let { connectorColor(row, it) },
                    topDotted = prev?.kind == RowKind.WALK || (row.kind == RowKind.WALK && prev != null),
                    bottomDotted = row.kind == RowKind.WALK || next?.kind == RowKind.WALK,
                    onClick = { onRow(row) },
                )
            }
        }
        HorizontalDivider(thickness = Dp.Hairline, color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            content = buttons,
        )
    }
}

private fun connectorColor(from: TimelineRow, to: TimelineRow): Color = when {
    from.kind == RowKind.BOARD -> lineColour(from.colour)
    to.kind == RowKind.ALIGHT -> lineColour(to.colour)
    from.kind == RowKind.DRIVE || to.kind == RowKind.DRIVE -> DRIVE_BLUE
    from.kind == RowKind.BICYCLE || to.kind == RowKind.BICYCLE -> BICYCLE_GREEN
    from.kind == RowKind.WALK || to.kind == RowKind.WALK -> WALK_GREY
    else -> WALK_GREY
}

// "40 min · $3.58", semantic tag, arrival against deadline, cost breakdown, and savings badge
@Composable
private fun Summary(route: RouteOption, arriveBy: Instant?, label: String?) {
    val tm = MaterialTheme.trailmixColors
    Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.Bottom) {
                Text(
                    "${minutes(route.totalDurationSeconds)} min",
                    style = MaterialTheme.typography.headlineMedium.tabular(),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.alignByBaseline(),
                )
                Text(
                    "  \u00B7  ${costText(route.totalCostCents, route.costEstimated)}",
                    style = MaterialTheme.typography.titleMedium.tabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.alignByBaseline(),
                )
            }
            if (label != null) {
                val parsed = RouteLabel.entries.firstOrNull { labelText(it) == label }
                if (parsed != null) LabelTag(parsed) else {
                    Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        val late = route.lateByMinutes > 0 && arriveBy != null
        Text(
            arrivalSummaryText(route, arriveBy),
            style = MaterialTheme.typography.bodyMedium.tabular(),
            color = if (late) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
        )
        costSplitText(route)?.let {
            Text(it, style = MaterialTheme.typography.bodySmall.tabular(), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        savingsText(route)?.let { savings ->
            Surface(color = tm.savingsContainer, shape = CircleShape, modifier = Modifier.padding(top = 2.dp)) {
                Text(
                    savings,
                    style = MaterialTheme.typography.labelMedium.tabular(),
                    color = tm.onSavingsContainer,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
        bikeOnTransitNote(route)?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// One row of the connected vertical timeline: tabular clock time, continuous rail + marker, and step details
@Composable
internal fun TimelineItem(
    row: TimelineRow,
    showTopLine: Boolean = false,
    showBottomLine: Boolean = false,
    topLineColor: Color? = null,
    bottomLineColor: Color? = null,
    topDotted: Boolean = false,
    bottomDotted: Boolean = false,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            row.time.orEmpty(),
            style = MaterialTheme.typography.labelMedium.tabular(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(46.dp).padding(vertical = 11.dp),
        )
        Box(
            modifier = Modifier.width(24.dp).fillMaxHeight(),
            contentAlignment = Alignment.Center,
        ) {
            if (showTopLine || showBottomLine) {
                Canvas(Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    if (showTopLine) {
                        drawRailSegment(
                            x = cx,
                            startY = 0f,
                            endY = cy,
                            color = topLineColor ?: WALK_GREY,
                            dotted = topDotted,
                        )
                    }
                    if (showBottomLine) {
                        drawRailSegment(
                            x = cx,
                            startY = cy,
                            endY = size.height,
                            color = bottomLineColor ?: WALK_GREY,
                            dotted = bottomDotted,
                        )
                    }
                }
            }
            RowMarker(row)
        }
        Column(
            Modifier.weight(1f).padding(vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (row.kind == RowKind.BOARD) {
                LineBadge(row.title, lineColour(row.colour))
            } else {
                Text(
                    row.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (row.kind in BOLD_ROWS) FontWeight.SemiBold else FontWeight.Normal,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            row.detail?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall.tabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawRailSegment(
    x: Float,
    startY: Float,
    endY: Float,
    color: Color,
    dotted: Boolean,
) {
    if (dotted) {
        drawLine(
            color = color.copy(alpha = 0.7f),
            start = Offset(x, startY),
            end = Offset(x, endY),
            strokeWidth = 2.5.dp.toPx(),
            cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(2f, 10f), 0f),
        )
    } else {
        drawLine(
            color = color,
            start = Offset(x, startY),
            end = Offset(x, endY),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
}

private val BOLD_ROWS = setOf(RowKind.LEAVE, RowKind.ARRIVE, RowKind.PARK)

// A marker per step: ringed dot in the leg's colour, bicycle icon, or P badge for parking
@Composable
private fun RowMarker(row: TimelineRow) {
    val surfaceColor = MaterialTheme.colorScheme.surface
    Box(Modifier.size(22.dp), contentAlignment = Alignment.Center) {
        when (row.kind) {
            RowKind.BICYCLE, RowKind.BICYCLE_TRANSFER -> Box(
                Modifier.size(22.dp).background(surfaceColor, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(com.example.cpen321application.R.drawable.ic_bicycle),
                    contentDescription = if (row.kind == RowKind.BICYCLE) "Bicycle" else "Bicycle transfer",
                    tint = BICYCLE_GREEN,
                    modifier = Modifier.size(19.dp),
                )
            }
            RowKind.PARK -> Box(
                Modifier.size(20.dp).background(DRIVE_BLUE, RoundedCornerShape(5.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text("P", color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            }
            RowKind.ALIGHT -> Box(
                Modifier.size(13.dp).background(markerColour(row), CircleShape).padding(3.dp).background(surfaceColor, CircleShape),
            )
            else -> Box(
                Modifier.size(DOT_SIZE + 4.dp).background(surfaceColor, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.size(DOT_SIZE).background(markerColour(row), CircleShape))
            }
        }
    }
}

internal fun markerColour(row: TimelineRow): Color = when (row.kind) {
    RowKind.DRIVE -> DRIVE_BLUE
    RowKind.BICYCLE, RowKind.BICYCLE_TRANSFER -> BICYCLE_GREEN
    RowKind.BOARD, RowKind.ALIGHT -> lineColour(row.colour)
    RowKind.WALK -> WALK_GREY
    RowKind.ARRIVE -> Color(0xFFD93829)
    else -> Color(0xFF5B615E)
}
