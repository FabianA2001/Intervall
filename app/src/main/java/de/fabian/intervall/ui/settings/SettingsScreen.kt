package de.fabian.intervall.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.fabian.intervall.BuildConfig
import de.fabian.intervall.ui.SystemSettings
import androidx.compose.foundation.selection.toggleable

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(viewModel: SettingsViewModel, onBack: () -> Unit) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var batteryOk by remember { mutableStateOf(SystemSettings.isIgnoringBatteryOptimizations(context)) }
    var notificationsOk by remember { mutableStateOf(SystemSettings.notificationsAllowed(context)) }
    LifecycleResumeEffect(Unit) {
        batteryOk = SystemSettings.isIgnoringBatteryOptimizations(context)
        notificationsOk = SystemSettings.notificationsAllowed(context)
        onPauseOrDispose { }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Einstellungen") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Zurück")
                    }
                },
            )
        },
    ) { padding ->
        val s = settings ?: return@Scaffold
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState()),
        ) {
            ListItem(
                headlineContent = { Text("Ton bei Phasenwechsel") },
                supportingContent = { Text("Über die Medienlautstärke, Musik wird kurz leiser") },
                leadingContent = { Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null) },
                trailingContent = { Switch(checked = s.soundEnabled, onCheckedChange = null) },
                modifier = Modifier.toggleable(
                    value = s.soundEnabled,
                    role = Role.Switch,
                    onValueChange = viewModel::setSound,
                ),
            )
            HorizontalDivider(Modifier.padding(horizontal = 16.dp))
            ListItem(
                headlineContent = { Text("Akku-Optimierung") },
                supportingContent = {
                    Text(
                        if (batteryOk) "Deaktiviert – der Timer läuft zuverlässig im Hintergrund"
                        else "Aktiv – kann den Timer im Hintergrund stoppen. Tippen zum Deaktivieren.",
                    )
                },
                leadingContent = { Icon(Icons.Default.BatteryChargingFull, contentDescription = null) },
                trailingContent = {
                    if (batteryOk) Icon(Icons.Default.CheckCircle, contentDescription = "OK", tint = Color(0xFF16A34A))
                },
                modifier = Modifier.clickable(enabled = !batteryOk) {
                    SystemSettings.requestIgnoreBatteryOptimizations(context)
                },
            )
            ListItem(
                headlineContent = { Text("Autostart & Energiesparmodus") },
                supportingContent = {
                    Text("App-Infos öffnen: „Autostart“ erlauben, Energiesparmodus „Keine Einschränkungen“")
                },
                leadingContent = { Icon(Icons.Default.Tune, contentDescription = null) },
                modifier = Modifier.clickable { SystemSettings.openAppDetails(context) },
            )
            ListItem(
                headlineContent = { Text("Benachrichtigungen") },
                supportingContent = {
                    Text(if (notificationsOk) "Erlaubt" else "Aus – Timer ist nicht auf dem Sperrbildschirm sichtbar")
                },
                leadingContent = { Icon(Icons.Default.Notifications, contentDescription = null) },
                trailingContent = {
                    if (notificationsOk) Icon(Icons.Default.CheckCircle, contentDescription = "OK", tint = Color(0xFF16A34A))
                },
                modifier = Modifier.clickable { SystemSettings.openNotificationSettings(context) },
            )
            HorizontalDivider(Modifier.padding(horizontal = 16.dp))
            ListItem(
                headlineContent = { Text("Version") },
                supportingContent = { Text(BuildConfig.VERSION_NAME) },
                leadingContent = { Icon(Icons.Default.Info, contentDescription = null) },
            )
        }
    }
}
