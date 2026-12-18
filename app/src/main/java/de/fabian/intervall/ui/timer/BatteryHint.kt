package de.fabian.intervall.ui.timer

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.fabian.intervall.ui.SystemSettings
import de.fabian.intervall.ui.settings.SettingsViewModel

/** Einmaliger Hinweis zu den Akku-Einstellungen von HyperOS (Spec 7.5). */
@Composable
fun BatteryHint(viewModel: SettingsViewModel, enabled: Boolean) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    var dismissed by remember { mutableStateOf(false) }
    val s = settings ?: return
    if (!enabled || dismissed || s.batteryHintShown || SystemSettings.isIgnoringBatteryOptimizations(context)) return

    fun close() {
        dismissed = true
        viewModel.markBatteryHintShown()
    }

    AlertDialog(
        onDismissRequest = ::close,
        title = { Text("Timer im Hintergrund") },
        text = {
            Text(
                "Damit der Timer bei ausgeschaltetem Display zuverlässig weiterläuft, nimm Intervall von der " +
                    "Akku-Optimierung aus.\n\nZusätzlich in den App-Infos: „Autostart“ erlauben und unter " +
                    "„Energiesparmodus“ „Keine Einschränkungen“ wählen.",
            )
        },
        confirmButton = {
            TextButton(onClick = { close(); SystemSettings.requestIgnoreBatteryOptimizations(context) }) {
                Text("Einstellungen öffnen")
            }
        },
        dismissButton = { TextButton(onClick = ::close) { Text("Später") } },
    )
}
