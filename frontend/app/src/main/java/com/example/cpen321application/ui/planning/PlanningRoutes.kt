package com.example.cpen321application.ui.planning

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.cpen321application.R
import com.example.cpen321application.data.PlanWarning
import com.example.cpen321application.data.RouteLabel
import com.example.cpen321application.data.RouteOption
import com.example.cpen321application.data.TripMode
import com.example.cpen321application.ui.theme.tabular
import com.example.cpen321application.ui.theme.trailmixColors
import java.time.Instant

/* Planning's bottom sheet: Leave now, Modes and Sort by, warnings, and the route comparison list. */

private const val SKELETON_ROWS = 3
private val LIST_MAX_HEIGHT = 480.dp // the sheet dragged up; more routes than fit scroll
private val TIME_COLUMN_WIDTH = 86.dp // fits "105 min" + cost cleanly
private val DRAG_HANDLE_HEIGHT = 24.dp // matches SheetDragPill height

/**
 * The contents of Planning's draggable sheet: Leave/Modes/Sort by, warnings, then the routes.
 */
@Composable
internal fun RoutesSheet(planner: PlanningViewModel, onClose: () -> Unit, onPeekHeight: (Int) -> Unit) {
    var headerPx by remember { mutableIntStateOf(0) }
    var firstPx by remember { mutableIntStateOf(0) }
    val handlePx = with(LocalDensity.current) { DRAG_HANDLE_HEIGHT.roundToPx() }
    LaunchedEffect(headerPx, firstPx) { onPeekHeight(handlePx + headerPx + firstPx) }
    Column(Modifier.navigationBarsPadding()) {
        Column(Modifier.onSizeChanged { headerPx = it.height }) {
            OptionsRow(planner)
            Banners(planner, onClose)
            HorizontalDivider(
                Modifier.padding(top = 8.dp),
                thickness = Dp.Hairline,
                color = MaterialTheme.colorScheme.outlineVariant,
            )
        }
        RouteList(planner, onFirstHeight = { firstPx = it })
    }
}

// [Leave now ▾] [Modes ▾] [Sort by ▾] [Walk ≤ N min ▾]
@Composable
private fun OptionsRow(planner: PlanningViewModel) {
    var pickingTime by remember { mutableStateOf(false) }
    Row(
        Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OptionChip(
            label = "${arriveByChipText(planner.arriveBy)} ▾",
            active = planner.arriveBy != null,
            onClick = { pickingTime = true },
        )
        ModesMenu(planner)
        SortMenu(planner)
        MaxWalkMenu(planner)
    }
    if (pickingTime) {
        ArriveByDialog(
            onSet = { time ->
                planner.changeArriveBy(time)
                pickingTime = false
            },
            onDismiss = { pickingTime = false },
        )
    }
}

@Composable
private fun OptionChip(label: String, active: Boolean, onClick: () -> Unit) {
    val container = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
    val content = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
    val borderColor = if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f) else MaterialTheme.colorScheme.outlineVariant
    AssistChip(
        onClick = onClick,
        label = { Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Medium) },
        shape = CircleShape,
        colors = AssistChipDefaults.assistChipColors(
            containerColor = container,
            labelColor = content,
        ),
        border = BorderStroke(1.dp, borderColor),
    )
}

@Composable
internal fun ModesMenu(planner: PlanningViewModel) {
    var open by remember { mutableStateOf(false) }
    Box {
        OptionChip(
            label = "Modes ▾",
            active = TripMode.BICYCLE in planner.modes || planner.modes.size == 1,
            onClick = { open = true },
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            ModeItem(planner, TripMode.DRIVE, "Drive")
            ModeItem(planner, TripMode.TRANSIT, "Transit")
            ModeItem(planner, TripMode.BICYCLE, "Bike")
        }
    }
}

// a mode with its checkbox; the menu stays open so several can be changed in one go
@Composable
private fun ModeItem(planner: PlanningViewModel, mode: TripMode, label: String) {
    DropdownMenuItem(
        text = { Text(label) },
        onClick = { planner.toggleMode(mode) },
        leadingIcon = { Checkbox(checked = mode in planner.modes, onCheckedChange = null) },
    )
}

@Composable
private fun SortMenu(planner: PlanningViewModel) {
    var open by remember { mutableStateOf(false) }
    val name = if (planner.sortBy == SortBy.COST) "Cost" else "Time"
    Box {
        OptionChip(label = "Sort by: $name ▾", active = false, onClick = { open = true })
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            listOf(SortBy.COST to "Cost", SortBy.TIME to "Time").forEach { (order, label) ->
                DropdownMenuItem(
                    text = { Text(label) },
                    onClick = {
                        planner.changeSort(order)
                        open = false
                    },
                    leadingIcon = { RadioButton(selected = planner.sortBy == order, onClick = null) },
                )
            }
        }
    }
}

// the longest single walk a route may have; the choice is saved as the user's default
@Composable
private fun MaxWalkMenu(planner: PlanningViewModel) {
    var open by remember { mutableStateOf(false) }
    val choices = (MAX_WALK_CHOICES + planner.maxWalkMinutes).distinct().sorted()
    Box {
        OptionChip(label = "Walk \u2264 ${planner.maxWalkMinutes} min \u25BE", active = false, onClick = { open = true })
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            Text(
                "Longest single walk",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
            choices.forEach { minutes ->
                DropdownMenuItem(
                    text = { Text("$minutes min") },
                    onClick = {
                        planner.changeMaxWalk(minutes)
                        open = false
                    },
                    leadingIcon = { RadioButton(selected = planner.maxWalkMinutes == minutes, onClick = null) },
                )
            }
        }
    }
}

// picks an arrive-by time today or tomorrow, or "Leave now" (`null`)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ArriveByDialog(onSet: (Instant?) -> Unit, onDismiss: () -> Unit) {
    val time = rememberTimePickerState(initialHour = 9, initialMinute = 0, is24Hour = false)
    var tomorrow by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Arrive by") },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = !tomorrow, onClick = { tomorrow = false }, label = { Text("Today") })
                    FilterChip(selected = tomorrow, onClick = { tomorrow = true }, label = { Text("Tomorrow") })
                }
                TimePicker(time, Modifier.padding(top = 12.dp))
            }
        },
        confirmButton = { TextButton(onClick = { onSet(arriveByInstant(time.hour, time.minute, tomorrow)) }) { Text("Set") } },
        dismissButton = { TextButton(onClick = { onSet(null) }) { Text("Leave now") } },
    )
}

@Composable
private fun RouteList(planner: PlanningViewModel, onFirstHeight: (Int) -> Unit) {
    val loading = planner.status == PlanStatus.LOADING
    val first = Modifier.onSizeChanged { onFirstHeight(it.height) }
    val haptics = LocalHapticFeedback.current
    when {
        planner.status == PlanStatus.NEEDS_ORIGIN -> Message("Choose a start point to see routes.", first)
        planner.status == PlanStatus.NO_ROUTES -> Message(noRoutesText(planner.modes, planner.maxWalkMinutes, planner.warnings), first)
        planner.status == PlanStatus.FAILED -> Row(
            first.padding(16.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                planner.failureMessage ?: ROUTE_SERVICE_DOWN,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.weight(1f),
            )
            Button(onClick = planner::retry, shape = CircleShape) { Text("Retry") }
        }
        loading && planner.options.isEmpty() -> Column { repeat(SKELETON_ROWS) { SkeletonRow(if (it == 0) first else Modifier) } }
        else -> Column {
            if (loading) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainer,
                )
            }
            LazyColumn(Modifier.heightIn(max = LIST_MAX_HEIGHT).alpha(if (loading) LOADING_ALPHA else 1f)) {
                // keyed by place in the list, since a transit-only plan can repeat a label (two Alternatives)
                itemsIndexed(planner.options, key = { index, _ -> index }) { index, route ->
                    Column(if (index == 0) first else Modifier) {
                        RouteRow(route, planner.arriveBy, isSelected = index == planner.selectedIndex) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            planner.select(index)
                        }
                        if (index < planner.options.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                thickness = Dp.Hairline,
                                color = MaterialTheme.colorScheme.outlineVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Message(text: String, modifier: Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(horizontal = 20.dp, vertical = 18.dp),
    )
}

// One route option: leading selection rail, dominant tabular time & cost on the left;
// time range, semantic tag, mode strip, and proportional journey bar on the right.
@Composable
private fun RouteRow(route: RouteOption, arriveBy: Instant?, isSelected: Boolean, onClick: () -> Unit) {
    val bgColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.surfaceContainerLow else Color.Transparent,
        label = "routeRowBg",
    )
    val accentColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
        label = "routeRowRail",
    )
    Row(
        Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .padding(vertical = 10.dp)
                .width(3.5.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(topEnd = 3.dp, bottomEnd = 3.dp))
                .background(accentColor),
        )
        Row(
            Modifier.weight(1f).padding(start = 12.5.dp, top = 12.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            RouteTimeAndCost(route)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        timeRangeText(route),
                        style = MaterialTheme.typography.titleSmall.tabular(),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    LabelTag(route.label)
                }
                punctualityText(route, arriveBy)?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall.tabular(), color = MaterialTheme.trailmixColors.savings)
                }
                lateText(route, arriveBy)?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall.tabular(), color = MaterialTheme.colorScheme.error)
                }
                ModeStripRow(route)
                JourneyProportionBar(route)
            }
        }
    }
}

// shows a route's total minutes over its cost, with the cost in green when it's the cheapest route
@Composable
private fun RouteTimeAndCost(route: RouteOption) {
    Column(Modifier.width(TIME_COLUMN_WIDTH), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row {
            Text(
                "${minutes(route.totalDurationSeconds)}",
                style = MaterialTheme.typography.headlineMedium.tabular(),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.alignByBaseline(),
            )
            Text(
                " min",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.alignByBaseline(),
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                costText(route.totalCostCents),
                style = MaterialTheme.typography.titleSmall.tabular(),
                color = if (route.label == RouteLabel.CHEAPEST) {
                    MaterialTheme.trailmixColors.savings
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            )
            if (route.costEstimated) {
                Text(
                    "est.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
internal fun LabelTag(label: RouteLabel) {
    val tm = MaterialTheme.trailmixColors
    val (bg, fg) = when (label) {
        RouteLabel.CHEAPEST -> tm.savingsContainer to tm.onSavingsContainer
        RouteLabel.FASTEST -> tm.driveContainer to tm.onDriveContainer
        RouteLabel.BALANCED,
        RouteLabel.FEWER_TRANSFERS,
        RouteLabel.LESS_WALKING,
        RouteLabel.ALTERNATIVE -> MaterialTheme.colorScheme.surfaceContainer to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(color = bg, shape = CircleShape) {
        Text(
            labelText(label),
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
        )
    }
}

// "[99 B-Line] › [Canada Line] › Walk 4", with crisp mode icons and auto-contrasted line badges
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ModeStripRow(route: RouteOption) {
    val items = modeStrip(route)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        val centred = Modifier.align(Alignment.CenterVertically)
        items.forEachIndexed { i, item ->
            if (i > 0) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.trailmixColors.mutedInk,
                    modifier = centred.size(15.dp),
                )
            }
            if (item.mode == TripMode.TRANSIT) {
                Box(centred) { LineBadge(item.text, lineColour(item.colour)) }
            } else {
                Row(
                    modifier = centred,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val (iconRes, tint) = when (item.mode) {
                        TripMode.DRIVE -> R.drawable.ic_mode_drive to MaterialTheme.trailmixColors.drive
                        TripMode.BICYCLE -> R.drawable.ic_bicycle to MaterialTheme.trailmixColors.bicycle
                        else -> R.drawable.ic_mode_walk to MaterialTheme.trailmixColors.walk
                    }
                    Icon(
                        painter = painterResource(iconRes),
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        item.text,
                        style = MaterialTheme.typography.bodySmall.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

// Compact 4dp segmented horizontal bar visualising relative leg durations by mode
@Composable
private fun JourneyProportionBar(route: RouteOption) {
    val totalSeconds = route.legs.sumOf { it.durationSeconds }.coerceAtLeast(1)
    if (route.legs.isEmpty()) return
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        route.legs.forEach { leg ->
            val weight = (leg.durationSeconds.toFloat() / totalSeconds).coerceAtLeast(0.06f)
            val color = when (leg.mode) {
                TripMode.DRIVE -> MaterialTheme.trailmixColors.drive
                TripMode.BICYCLE -> MaterialTheme.trailmixColors.bicycle
                TripMode.TRANSIT -> lineColour(leg.transitLines.firstOrNull()?.colour)
                TripMode.WALK -> MaterialTheme.trailmixColors.walk.copy(alpha = 0.55f)
            }
            Box(
                Modifier
                    .weight(weight)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(color),
            )
        }
    }
}

// Quiet pulsing stand-in row while the first plan loads
@Composable
private fun SkeletonRow(modifier: Modifier) {
    val transition = rememberInfiniteTransition(label = "skeletonPulse")
    val pulse by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.72f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "skeletonAlpha",
    )
    Row(
        modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp).alpha(pulse),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.width(TIME_COLUMN_WIDTH), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SkeletonBar(Modifier.fillMaxWidth(0.75f).height(24.dp))
            SkeletonBar(Modifier.fillMaxWidth(0.55f).height(14.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SkeletonBar(Modifier.fillMaxWidth(0.55f).height(16.dp))
            SkeletonBar(Modifier.fillMaxWidth(0.88f).height(14.dp))
            SkeletonBar(Modifier.fillMaxWidth().height(4.dp))
        }
    }
}

@Composable
private fun SkeletonBar(modifier: Modifier) {
    Box(modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape))
}

// banners that never block the routes: no parking spots (with Drive on) and no gas price
@Composable
private fun Banners(planner: PlanningViewModel, onClose: () -> Unit) {
    if (PlanWarning.NO_PARKING_SPOTS in planner.warnings && TripMode.DRIVE in planner.modes) {
        Banner("Save a parking spot to plan driving trips", action = "Back to map", onAction = onClose)
    }
    if (PlanWarning.VEHICLE_MISSING in planner.warnings) {
        Banner("Add your car in Profile for accurate fuel costs")
    }
    if (PlanWarning.GAS_PRICE_MISSING in planner.warnings) {
        Banner("Set your gas price in Profile for accurate costs")
    }
}

@Composable
private fun Banner(text: String, action: String? = null, onAction: () -> Unit = {}) {
    val tm = MaterialTheme.trailmixColors
    Surface(
        color = tm.warningContainer,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(Dp.Hairline, tm.warning.copy(alpha = 0.25f)),
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp).fillMaxWidth(),
    ) {
        Row(Modifier.padding(start = 12.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text,
                style = MaterialTheme.typography.bodySmall,
                color = tm.onWarningContainer,
                modifier = Modifier.weight(1f).padding(vertical = 10.dp),
            )
            if (action != null) {
                TextButton(onClick = onAction) {
                    Text(action, color = tm.warning, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
