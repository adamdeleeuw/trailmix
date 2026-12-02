package com.example.cpen321application.ui.planning

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.cpen321application.data.PlanLeg
import com.example.cpen321application.data.RouteOption
import com.example.cpen321application.data.TripMode
import com.example.cpen321application.ui.route.decodePolyline
import com.example.cpen321application.ui.theme.LightOnSurface
import com.example.cpen321application.ui.theme.trailmixColors
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.JointType
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.android.gms.maps.model.PatternItem
import com.google.android.gms.maps.model.RoundCap
import com.google.maps.android.compose.CameraPositionState
import com.google.maps.android.compose.Polyline

/* Colours and pieces shared by Planning, Trip Preview, and Navigation. */

internal val DRIVE_BLUE = Color(0xFF1C64D9) // cobalt drive & parking blue
internal val BICYCLE_GREEN = Color(0xFF217A4B) // Pacific trail moss green
internal val WALK_GREY = Color(0xFF6E7471) // warm stone slate
internal val LINE_FALLBACK = Color(0xFF006B8F) // coastal transit teal fallback
internal val VANCOUVER = LatLng(49.2827, -123.1207)

private val BADGE_SHAPE = RoundedCornerShape(6.dp)
private const val LIGHT_BADGE_LUMINANCE = 0.45f
private const val CASING_EXTRA_WIDTH = 5f

/** Every point of a route, leg after leg. */
internal fun legPoints(leg: PlanLeg): List<LatLng> = decodePolyline(leg.polyline)

internal fun routePoints(route: RouteOption): List<LatLng> = route.legs.flatMap { leg ->
    legPoints(leg).takeIf { it.size >= 2 } ?: listOf(leg.from.location, leg.to.location)
}

internal data class MapLegStyle(
    val colour: Color,
    val width: Float,
    val dotted: Boolean = false,
    val zIndex: Float = 0f,
)

internal fun mapLegStyle(mode: TripMode, transitColour: String?): MapLegStyle = when (mode) {
    TripMode.DRIVE -> MapLegStyle(DRIVE_BLUE, 16f)
    TripMode.TRANSIT -> MapLegStyle(lineColour(transitColour), 13f, zIndex = 1f)
    TripMode.WALK -> MapLegStyle(WALK_GREY, 10f, dotted = true)
    TripMode.BICYCLE -> MapLegStyle(BICYCLE_GREEN, 13f, zIndex = 2f)
}

/**
 * Where the bike icon for bike leg [index] goes: where the bike meets transit when the next ride (walks skipped) is
 * transit, which is where it's locked or loaded aboard, else where the leg starts. `null` for a leg that isn't a bike leg.
 */
internal fun bicycleMarkerLocation(route: RouteOption, index: Int): LatLng? {
    val leg = route.legs.getOrNull(index)?.takeIf { it.mode == TripMode.BICYCLE } ?: return null
    return if (nextRide(route.legs, index)?.mode == TripMode.TRANSIT) leg.to.location else leg.from.location
}

/** Moves the map to show all of [points] with [paddingPx] around them. Does nothing when there are none. */
internal suspend fun CameraPositionState.showAll(points: List<LatLng>, paddingPx: Int) {
    if (points.isEmpty()) return
    val bounds = LatLngBounds.builder().apply { points.forEach { include(it) } }.build()
    animate(CameraUpdateFactory.newLatLngBounds(bounds, paddingPx))
}

/** A line's "#0060A9" colour, or coastal teal when it has none or it can't be read. */
internal fun lineColour(hex: String?): Color = try {
    if (hex == null) LINE_FALLBACK else Color(android.graphics.Color.parseColor(hex))
} catch (e: IllegalArgumentException) {
    LINE_FALLBACK
}

/**
 * Draws a route polyline with a subtle contrasting casing underneath and rounded caps/joins,
 * keeping routes crisp over roads, parks, and water bridges.
 */
@Composable
internal fun CasedPolyline(
    points: List<LatLng>,
    color: Color,
    width: Float,
    zIndex: Float = 0f,
    pattern: List<PatternItem>? = null,
    casingAlpha: Float = 0.85f,
    onClick: (() -> Unit)? = null, // null leaves the line untappable
) {
    if (points.size < 2) return
    val casingColor = MaterialTheme.trailmixColors.mapCasing.copy(alpha = casingAlpha * color.alpha)
    val clickable = onClick != null
    if (pattern == null) {
        Polyline(
            points = points,
            color = casingColor,
            width = width + CASING_EXTRA_WIDTH,
            startCap = RoundCap(),
            endCap = RoundCap(),
            jointType = JointType.ROUND,
            zIndex = zIndex - 0.1f,
            clickable = clickable,
            onClick = { onClick?.invoke() },
        )
    }
    Polyline(
        points = points,
        color = color,
        width = width,
        pattern = pattern,
        startCap = RoundCap(),
        endCap = RoundCap(),
        jointType = JointType.ROUND,
        zIndex = zIndex,
        clickable = clickable,
        onClick = { onClick?.invoke() },
    )
}

/**
 * A transit line's name on its own GTFS colour, with automatic foreground contrast
 * so light lines (like TransLink's yellow Millennium Line) remain crisp and legible.
 */
@Composable
internal fun LineBadge(name: String, colour: Color) {
    val isLight = colour.luminance() > LIGHT_BADGE_LUMINANCE
    val contentColor = if (isLight) LightOnSurface else Color.White
    val border = if (isLight) BorderStroke(0.5.dp, Color.Black.copy(alpha = 0.14f)) else null
    Surface(color = colour, shape = BADGE_SHAPE, border = border) {
        Text(
            name,
            color = contentColor,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp),
        )
    }
}
