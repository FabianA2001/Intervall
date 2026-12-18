package de.fabian.intervall.ui.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import de.fabian.intervall.ui.SystemSettings

/** Dezenter Hinweis, falls Benachrichtigungen abgelehnt wurden (Spec 5.1). */
@Composable
fun NotificationsOffBanner() {
    val context = LocalContext.current
    var allowed by remember { mutableStateOf(true) }
    LifecycleResumeEffect(Unit) {
        allowed = SystemSettings.notificationsAllowed(context)
        onPauseOrDispose { }
    }
    if (allowed) return
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
        Column(Modifier.padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 4.dp)) {
            Text(
                "Benachrichtigungen sind aus. Der Timer läuft trotzdem, ist aber nicht auf dem Sperrbildschirm sichtbar.",
                style = MaterialTheme.typography.bodyMedium,
            )
            TextButton(onClick = { SystemSettings.openNotificationSettings(context) }) { Text("Einstellungen") }
        }
    }
}
