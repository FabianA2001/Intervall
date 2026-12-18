package de.fabian.intervall.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import de.fabian.intervall.AppContainer
import de.fabian.intervall.IntervallApp
import de.fabian.intervall.domain.formatDuration
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** ViewModel mit Zugriff auf den [AppContainer]. */
@Composable
inline fun <reified VM : ViewModel> appViewModel(crossinline create: (AppContainer) -> VM): VM {
    val container = (LocalContext.current.applicationContext as IntervallApp).container
    return viewModel(factory = viewModelFactory { initializer { create(container) } })
}

/** Ziffern mit fester Breite, damit Zeiten beim Herunterzählen nicht springen. */
const val TabularNumbers = "tnum"

/** Runder Button, der beim Gedrückthalten die Aktion wiederholt. */
@Composable
fun RepeatingIconButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onAction: () -> Unit,
) {
    val action by rememberUpdatedState(onAction)
    val tint = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier
            .size(48.dp)
            .semantics {
                this.contentDescription = contentDescription
                role = Role.Button
                if (enabled) onClick { action(); true }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                coroutineScope {
                    val outer = this
                    awaitEachGesture {
                        awaitFirstDown()
                        action()
                        val repeater = outer.launch {
                            delay(400)
                            while (true) {
                                action()
                                delay(80)
                            }
                        }
                        waitForUpOrCancellation()
                        repeater.cancel()
                    }
                }
            },
    ) {
        Box(contentAlignment = Alignment.Center) { Icon(icon, contentDescription = null, tint = tint) }
    }
}

/** Zeile mit Label, −, Wert, +. */
@Composable
fun StepperRow(
    label: String,
    valueText: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    canDecrement: Boolean,
    canIncrement: Boolean,
    modifier: Modifier = Modifier,
    onValueClick: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        RepeatingIconButton(Icons.Default.Remove, "$label verringern", canDecrement, onDecrement)
        Text(
            text = valueText,
            style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = TabularNumbers),
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .widthIn(min = 84.dp)
                .then(
                    if (onValueClick != null) Modifier.clickable(onClickLabel = "$label eingeben") { onValueClick() }
                    else Modifier,
                )
                .padding(vertical = 8.dp),
        )
        RepeatingIconButton(Icons.Default.Add, "$label erhöhen", canIncrement, onIncrement)
    }
}

/** Dialog zur direkten Eingabe von Minuten und Sekunden. */
@Composable
fun TimeInputDialog(
    title: String,
    initialSec: Int,
    minSec: Int,
    maxSec: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    var minutes by rememberSaveable { mutableStateOf((initialSec / 60).toString()) }
    var seconds by rememberSaveable { mutableStateOf((initialSec % 60).toString()) }
    val total = (minutes.toIntOrNull() ?: 0) * 60 + (seconds.toIntOrNull() ?: 0)
    val valid = total in minSec..maxSec

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = minutes,
                    onValueChange = { new -> if (new.length <= 2 && new.all(Char::isDigit)) minutes = new },
                    label = { Text("Min") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.width(96.dp),
                )
                Text(":", style = MaterialTheme.typography.headlineSmall)
                OutlinedTextField(
                    value = seconds,
                    onValueChange = { new ->
                        if (new.length <= 2 && new.all(Char::isDigit) && (new.toIntOrNull() ?: 0) <= 59) seconds = new
                    },
                    label = { Text("Sek") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.width(96.dp),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(total) }, enabled = valid) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Abbrechen") } },
    )
}
