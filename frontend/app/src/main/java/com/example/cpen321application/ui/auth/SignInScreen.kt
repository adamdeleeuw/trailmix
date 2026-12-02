package com.example.cpen321application.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.cpen321application.R
import com.example.cpen321application.ui.theme.trailmixColors

/**
 * Calm editorial welcome screen: geometric Pacific Northwest transit-route motif,
 * Trailmix emblem and wordmark, and a crisp bottom-anchored "Continue with Google" CTA.
 */
@Composable
fun SignInScreen(isSigningIn: Boolean, error: String?, notice: String?, onSignIn: () -> Unit) {
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        RouteMotif()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Spacer(Modifier.height(12.dp))
            BrandHeader()
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                notice?.let {
                    SignInMessage(
                        it,
                        MaterialTheme.colorScheme.surface,
                        MaterialTheme.colorScheme.onSurfaceVariant,
                        BorderStroke(Dp.Hairline, MaterialTheme.colorScheme.outlineVariant),
                    )
                }
                error?.let {
                    SignInMessage(it, MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer)
                }
                GoogleSignInButton(isSigningIn, onSignIn)
            }
        }
    }
}

// draws the transit-line geometry behind the top of the sign-in screen
@Composable
private fun RouteMotif() {
    val tm = MaterialTheme.trailmixColors
    val bg = MaterialTheme.colorScheme.background
    val primary = MaterialTheme.colorScheme.primary
    val outline = MaterialTheme.colorScheme.outlineVariant

    // Subtle architectural transit-line geometry in the upper canvas — clean vector precision, zero clipart
    Canvas(Modifier.fillMaxWidth().height(340.dp)) {
        val w = size.width
        val h = size.height

        // Soft stone transit branch
        val stonePath = Path().apply {
            moveTo(-20f, h * 0.72f)
            cubicTo(w * 0.28f, h * 0.70f, w * 0.42f, h * 0.34f, w * 0.74f, h * 0.30f)
            lineTo(w + 20f, h * 0.24f)
        }
        drawPath(stonePath, color = outline.copy(alpha = 0.7f), style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))

        // Cobalt drive corridor converging cleanly into the cedar line
        val drivePath = Path().apply {
            moveTo(-20f, h * 0.36f)
            cubicTo(w * 0.24f, h * 0.36f, w * 0.38f, h * 0.56f, w * 0.58f, h * 0.56f)
            cubicTo(w * 0.74f, h * 0.56f, w * 0.84f, h * 0.44f, w + 20f, h * 0.44f)
        }
        drawPath(drivePath, color = tm.drive.copy(alpha = 0.22f), style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round))

        // Pacific Cedar main rail
        val cedarPath = Path().apply {
            moveTo(w * 0.16f, -20f)
            cubicTo(w * 0.20f, h * 0.32f, w * 0.44f, h * 0.56f, w * 0.58f, h * 0.56f)
            lineTo(w * 0.58f, h * 0.88f)
        }
        drawPath(cedarPath, color = primary.copy(alpha = 0.26f), style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round))

        // Transfer station ring where lines meet
        val node = Offset(w * 0.58f, h * 0.56f)
        drawCircle(color = bg, radius = 10.dp.toPx(), center = node)
        drawCircle(color = primary.copy(alpha = 0.55f), radius = 8.dp.toPx(), center = node, style = Stroke(width = 3.dp.toPx()))

        // Secondary quiet station dot
        val stop = Offset(w * 0.74f, h * 0.30f)
        drawCircle(color = bg, radius = 6.dp.toPx(), center = stop)
        drawCircle(color = tm.drive.copy(alpha = 0.45f), radius = 5.dp.toPx(), center = stop, style = Stroke(width = 2.5.dp.toPx()))
    }
}

// shows the emblem, app name, tagline and the three modes Trailmix plans
@Composable
private fun BrandHeader() {
    val tm = MaterialTheme.trailmixColors
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        TrailmixEmblem(Modifier.size(56.dp))
        Text(
            stringResource(R.string.app_name),
            style = MaterialTheme.typography.displayLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            "Multimodal commuting solved",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.padding(top = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ModeQuietTag(R.drawable.ic_mode_drive, "Drive", tm.drive)
            ModeQuietTag(R.drawable.ic_mode_transit, "Transit", tm.transitFallback)
            ModeQuietTag(R.drawable.ic_bicycle, "Bike", tm.bicycle)
        }
    }
}

// shows a notice or an error above the sign-in button, in the given colours
@Composable
private fun SignInMessage(message: String, container: Color, content: Color, border: BorderStroke? = null) {
    Surface(
        color = container,
        shape = RoundedCornerShape(14.dp),
        border = border,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            message,
            style = MaterialTheme.typography.bodySmall,
            color = content,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        )
    }
}

// the "Continue with Google" button, which shows a spinner instead of the logo while signing in
@Composable
private fun GoogleSignInButton(isSigningIn: Boolean, onSignIn: () -> Unit) {
    Surface(
        onClick = onSignIn,
        enabled = !isSigningIn,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().height(54.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isSigningIn) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary,
                )
            } else {
                Image(
                    painter = painterResource(R.drawable.ic_google_g),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
            }
            Text(
                "Continue with Google",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun TrailmixEmblem(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primary,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(30.dp)) {
                val w = size.width
                val h = size.height
                val stroke = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
                val left = Path().apply {
                    moveTo(w * 0.18f, h * 0.85f)
                    cubicTo(w * 0.18f, h * 0.62f, w * 0.34f, h * 0.52f, w * 0.50f, h * 0.52f)
                }
                val right = Path().apply {
                    moveTo(w * 0.82f, h * 0.85f)
                    cubicTo(w * 0.82f, h * 0.62f, w * 0.66f, h * 0.52f, w * 0.50f, h * 0.52f)
                }
                drawPath(left, color = Color.White, style = stroke)
                drawPath(right, color = Color.White, style = stroke)
                drawLine(Color.White, Offset(w * 0.50f, h * 0.52f), Offset(w * 0.50f, h * 0.18f), strokeWidth = 3.2.dp.toPx(), cap = StrokeCap.Round)
                drawCircle(Color.White, radius = 3.6.dp.toPx(), center = Offset(w * 0.50f, h * 0.16f))
            }
        }
    }
}

@Composable
private fun ModeQuietTag(iconRes: Int, label: String, tint: Color) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(Dp.Hairline, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painter = painterResource(iconRes), contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
