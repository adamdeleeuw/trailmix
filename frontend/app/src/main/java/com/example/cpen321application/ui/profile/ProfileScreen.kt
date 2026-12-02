package com.example.cpen321application.ui.profile

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.cpen321application.R
import com.example.cpen321application.data.GasPrice
import com.example.cpen321application.data.User
import com.example.cpen321application.data.Vehicle
import com.example.cpen321application.ui.CenteredColumn
import com.example.cpen321application.ui.commute.fareDescription
import com.example.cpen321application.ui.theme.tabular
import com.example.cpen321application.ui.theme.trailmixColors
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

// Locale.US so dates and numbers always look like "Oct 14, 2026" and "189.9", whatever the phone's language
private val SAVED_DATE_FORMAT = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US)

/** "7.2 L/100 km". */
fun fuelDescription(vehicle: Vehicle) = String.format(Locale.US, "%.1f L/100 km", vehicle.litresPer100km)

/** "189.9 ¢/L, updated Oct 14, 2026", with the date in the user's timezone. */
fun gasPriceDescription(price: GasPrice, timezone: String?): String {
    val zone = timezone?.let(ZoneId::of) ?: ZoneId.systemDefault()
    val date = SAVED_DATE_FORMAT.format(price.savedAt.atZone(zone))
    return String.format(Locale.US, "%.1f ¢/L, updated %s", price.centsPerLitre, date)
}

/**
 * The Profile tab: identity header, inset grouped commute settings (vehicle, transit,
 * gas price), and calm account actions.
 */
@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel,
    onEdit: (ProfileSection, User) -> Unit,
    onSignOut: () -> Unit,
    onDeleted: () -> Unit,
) {
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(Unit) { viewModel.loadIfNeeded(onSignOut) }
    LaunchedEffect(viewModel.showSavedMessage) {
        if (viewModel.showSavedMessage) {
            viewModel.savedMessageShown()
            snackbar.showSnackbar("Saved")
        }
    }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        when (val state = viewModel.state) {
            ProfileState.Loading -> CenteredColumn { CircularProgressIndicator() }
            ProfileState.Failed -> CenteredColumn {
                Text("Couldn't load your profile.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Button(onClick = { viewModel.load(onSignOut) }, shape = CircleShape) { Text("Retry") }
            }
            is ProfileState.Loaded -> ProfileContent(state.user, viewModel, onEdit)
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }

    ProfileDialogs(viewModel, onSignOut, onDeleted)
}

@Composable
private fun ProfileContent(user: User, viewModel: ProfileViewModel, onEdit: (ProfileSection, User) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Text("Profile", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
        IdentityCard(user)
        Text(
            "Commute settings",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, top = 2.dp),
        )
        CommuteSettingsCard(user, onEdit = { onEdit(it, user) }, onGasPrice = { viewModel.openDialog(ProfileDialog.GAS_PRICE) })
        Spacer(Modifier.height(4.dp))
        OutlinedButton(
            onClick = { viewModel.openDialog(ProfileDialog.SIGN_OUT) },
            shape = CircleShape,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth().height(48.dp),
        ) {
            Text("Sign out", color = MaterialTheme.colorScheme.onSurface)
        }
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            TextButton(onClick = { viewModel.openDialog(ProfileDialog.DELETE_ACCOUNT) }) {
                Text("Delete account", color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

// shows the user's Google photo, name and email
@Composable
private fun IdentityCard(user: User) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(Dp.Hairline, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ProfilePhoto(user.photoUrl, user.name)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(user.name, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                Text(user.email, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

// shows the vehicle and transit settings, and the last gas price for a user who drives, each with its action
@Composable
private fun CommuteSettingsCard(user: User, onEdit: (ProfileSection) -> Unit, onGasPrice: () -> Unit) {
    val tm = MaterialTheme.trailmixColors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(Dp.Hairline, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column {
            SettingsSection(
                iconRes = R.drawable.ic_mode_drive,
                iconTint = tm.drive,
                iconBg = tm.driveContainer,
                title = "Vehicle",
                action = "Edit",
                onAction = { onEdit(ProfileSection.VEHICLE) },
            ) {
                VehicleSummary(user.vehicle)
            }
            SettingsDivider()
            SettingsSection(
                iconRes = R.drawable.ic_mode_transit,
                iconTint = tm.transitFallback,
                iconBg = MaterialTheme.colorScheme.primaryContainer,
                title = "Transit",
                action = "Edit",
                onAction = { onEdit(ProfileSection.TRANSIT) },
            ) {
                Text(
                    fareDescription(user.transit) ?: "You don't take transit",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (user.vehicle != null) {
                SettingsDivider()
                SettingsSection(
                    iconRes = R.drawable.ic_fuel,
                    iconTint = tm.warning,
                    iconBg = tm.warningContainer,
                    title = "Last gas price",
                    action = "Update",
                    onAction = onGasPrice,
                ) {
                    Text(
                        user.lastGasPrice?.let { gasPriceDescription(it, user.timezone) } ?: "Not set",
                        style = MaterialTheme.typography.bodyMedium.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

// the vehicle's make and model over its colour and fuel use, or that the user doesn't drive
@Composable
private fun VehicleSummary(vehicle: Vehicle?) {
    if (vehicle == null) {
        Text("You don't drive", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    Text("${vehicle.make} ${vehicle.model}", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
    val meta = listOfNotNull(vehicle.colour, fuelDescription(vehicle)).joinToString(" · ")
    Text(meta, style = MaterialTheme.typography.bodySmall.tabular(), color = MaterialTheme.colorScheme.onSurfaceVariant)
}

// separates two settings, inset to line up with their text rather than their icons
@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 66.dp, end = 16.dp),
        thickness = Dp.Hairline,
        color = MaterialTheme.colorScheme.outlineVariant,
    )
}

@Composable
private fun SettingsSection(
    @DrawableRes iconRes: Int,
    iconTint: Color,
    iconBg: Color,
    title: String,
    action: String,
    onAction: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier.padding(top = 2.dp).size(36.dp).background(iconBg, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(19.dp),
            )
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                TextButton(onClick = onAction) { Text(action) }
            }
            content()
        }
    }
}
