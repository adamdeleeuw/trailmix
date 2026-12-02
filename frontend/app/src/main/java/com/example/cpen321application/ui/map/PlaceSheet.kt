package com.example.cpen321application.ui.map

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.cpen321application.R
import com.example.cpen321application.data.ParkingSpot
import com.example.cpen321application.ui.theme.tabular
import com.example.cpen321application.ui.theme.trailmixColors

private val SHEET_SIDE_PADDING = 20.dp
private val SHEET_BOTTOM_PADDING = 24.dp
private val BUTTON_SPACING = 8.dp
private val SUMMARY_BOTTOM_PADDING = 18.dp
private val ACTION_HEIGHT = 44.dp

/** What the sheet's buttons do. */
class PlaceSheetActions(
    val onDirections: () -> Unit,
    val onSave: () -> Unit,
    val onEdit: () -> Unit,
    val onRemove: () -> Unit,
    val onClose: () -> Unit,
)

/**
 * The sheet for the selected place. The summary at the top (drag pill, title, first detail,
 * and primary actions) peeks cleanly; dragging up reveals full address and parking rules.
 */
@Composable
fun PlaceSheet(
    place: SelectedPlace,
    spot: ParkingSpot?,
    distance: String?,
    actions: PlaceSheetActions,
    onSummaryHeight: (Int) -> Unit,
) {
    val details = listOfNotNull(
        spot?.let { formatRate(it.details) },
        place.address,
        distance?.let { "$it away" },
        spot?.let { formatOvernight(it.details.overnightAllowed) },
    )
    Column(Modifier.fillMaxWidth()) {
        Column(
            Modifier.onSizeChanged { onSummaryHeight(it.height) }.padding(bottom = SUMMARY_BOTTOM_PADDING),
        ) {
            SheetDragPill(Modifier.align(Alignment.CenterHorizontally))
            SheetHeader(spot?.details?.label ?: place.name, isSavedSpot = spot != null, actions.onClose)
            details.firstOrNull()?.let { first ->
                Row(
                    modifier = Modifier.padding(horizontal = SHEET_SIDE_PADDING, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (spot != null) {
                        Surface(
                            color = MaterialTheme.trailmixColors.driveContainer,
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Text(
                                first,
                                style = MaterialTheme.typography.labelMedium.tabular(),
                                color = MaterialTheme.trailmixColors.onDriveContainer,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    } else {
                        Text(
                            first,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            SheetButtons(place, spot, actions)
        }
        val extraDetails = details.drop(1)
        if (extraDetails.isNotEmpty()) {
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = SHEET_SIDE_PADDING),
                thickness = Dp.Hairline,
                color = MaterialTheme.colorScheme.outlineVariant,
            )
            Column(
                Modifier.padding(
                    start = SHEET_SIDE_PADDING,
                    end = SHEET_SIDE_PADDING,
                    top = 14.dp,
                    bottom = SHEET_BOTTOM_PADDING,
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                extraDetails.forEach { line ->
                    Text(
                        line,
                        style = MaterialTheme.typography.bodyMedium.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

private val PILL_TOP_PADDING = 10.dp
private val PILL_BOTTOM_PADDING = 8.dp
private val PILL_HEIGHT = 4.dp
private val COLLAPSED_SHEET_SHAPE = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
private const val EXPAND_DRAG_THRESHOLD_PX = 24f // how far up the handle is dragged before the sheet comes back

/** What a sheet collapsed to its handle is called, for accessibility and tests. */
const val COLLAPSED_HANDLE_DESCRIPTION = "Show trip details"

/** The height [SheetDragPill] takes up, padding included: all that shows of a sheet collapsed to its handle. */
internal val COLLAPSED_HANDLE_HEIGHT = PILL_TOP_PADDING + PILL_HEIGHT + PILL_BOTTOM_PADDING

@Composable
internal fun SheetDragPill(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .padding(top = PILL_TOP_PADDING, bottom = PILL_BOTTOM_PADDING)
            .size(width = 36.dp, height = PILL_HEIGHT)
            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), CircleShape),
    )
}

/**
 * A sheet pushed down until only its handle shows, so the whole map is in view;
 * tapping it or dragging it up calls [onExpand] to bring the sheet back.
 */
@Composable
internal fun CollapsedSheetHandle(onExpand: () -> Unit, modifier: Modifier = Modifier) {
    var dragged by remember { mutableFloatStateOf(0f) }
    val drag = rememberDraggableState { delta ->
        dragged += delta
        if (dragged < -EXPAND_DRAG_THRESHOLD_PX) {
            dragged = 0f
            onExpand()
        }
    }
    Surface(
        onClick = onExpand,
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = COLLAPSED_HANDLE_DESCRIPTION }
            .draggable(drag, Orientation.Vertical, onDragStopped = { dragged = 0f }),
        shape = COLLAPSED_SHEET_SHAPE,
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 12.dp,
        border = BorderStroke(Dp.Hairline, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Box(Modifier.navigationBarsPadding(), contentAlignment = Alignment.TopCenter) { SheetDragPill() }
    }
}

@Composable
private fun SheetHeader(title: String, isSavedSpot: Boolean, onClose: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = SHEET_SIDE_PADDING, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (isSavedSpot) {
            Box(
                Modifier
                    .size(26.dp)
                    .background(MaterialTheme.trailmixColors.drive, RoundedCornerShape(7.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "P",
                    color = androidx.compose.ui.graphics.Color.White,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.size(34.dp),
        ) {
            IconButton(onClick = onClose) {
                Icon(
                    Icons.Filled.Close,
                    contentDescription = "Close",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

// Directions, then Save as parking spot, or Edit and Remove for a saved spot
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SheetButtons(place: SelectedPlace, spot: ParkingSpot?, actions: PlaceSheetActions) {
    val outline = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    val pill = CircleShape
    FlowRow(
        Modifier.padding(start = SHEET_SIDE_PADDING, end = SHEET_SIDE_PADDING, top = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(BUTTON_SPACING),
        verticalArrangement = Arrangement.spacedBy(BUTTON_SPACING),
    ) {
        Button(
            onClick = actions.onDirections,
            shape = pill,
            modifier = Modifier.height(ACTION_HEIGHT),
            contentPadding = PaddingValues(horizontal = 18.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_directions),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text("Directions")
        }
        if (spot == null) {
            OutlinedButton(
                onClick = actions.onSave,
                shape = pill,
                border = outline,
                modifier = Modifier.height(ACTION_HEIGHT),
                contentPadding = PaddingValues(horizontal = 16.dp),
            ) {
                Text("Save as parking spot")
            }
        } else {
            OutlinedButton(
                onClick = actions.onEdit,
                shape = pill,
                border = outline,
                modifier = Modifier.height(ACTION_HEIGHT),
                contentPadding = PaddingValues(horizontal = 16.dp),
            ) {
                Text("Edit")
            }
            // a P marker's sheet is about the spot; a searched place's sheet is about the place
            OutlinedButton(
                onClick = actions.onRemove,
                shape = pill,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.height(ACTION_HEIGHT),
                contentPadding = PaddingValues(horizontal = 16.dp),
            ) {
                Text(if (place.fromMarker) "Remove" else "Remove parking spot")
            }
        }
    }
}
