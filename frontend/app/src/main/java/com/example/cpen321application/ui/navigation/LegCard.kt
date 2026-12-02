package com.example.cpen321application.ui.navigation

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.cpen321application.data.LiveUpdate
import com.example.cpen321application.data.RouteOption
import com.example.cpen321application.data.TripMode
import com.example.cpen321application.ui.planning.LineBadge
import com.example.cpen321application.ui.planning.lineColour
import com.example.cpen321application.ui.theme.tabular
import com.example.cpen321application.ui.theme.trailmixColors

private val ARROW_SIZE = 34.dp

// High-glancability leg banner: deep Pacific Cedar gantry style for active turns, crisp mode-striped
// telemetry card for transit and overview legs, with segmented progress and Flighty-style live indicator.
@Composable
internal fun LegCard(route: RouteOption, legIndex: Int, line: LegLine, along: Double?, update: LiveUpdate?, onNext: () -> Unit) {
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
                LegCardHeader(route, legIndex, modeAccent, isTurnBanner, metaColor)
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
                LegCardFooter(status, hasNextLeg = legIndex < route.legs.lastIndex, isTurnBanner, onNext)
            }
        }
    }
}

// shows which leg this is, a progress bar across the legs, and the transit line's badge
@Composable
private fun LegCardHeader(route: RouteOption, legIndex: Int, modeAccent: Color, isTurnBanner: Boolean, metaColor: Color) {
    val leg = route.legs[legIndex]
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
}

// shows the leg's live status, and a "Next leg" button unless this is the last leg
@Composable
private fun LegCardFooter(status: LiveStatus?, hasNextLeg: Boolean, isTurnBanner: Boolean, onNext: () -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(Modifier.weight(1f)) {
            status?.let { LiveStatusBadge(it) }
        }
        if (hasNextLeg) {
            FilledTonalButton(
                onClick = onNext,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                colors = if (isTurnBanner) {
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
                Text("Next leg", style = MaterialTheme.typography.labelMedium)
            }
        }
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
