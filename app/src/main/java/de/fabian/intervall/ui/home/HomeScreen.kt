package de.fabian.intervall.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.fabian.intervall.data.EditorState
import de.fabian.intervall.data.LastWorkout
import de.fabian.intervall.domain.Profile
import de.fabian.intervall.domain.ProfileNameError
import de.fabian.intervall.domain.WorkoutConfig
import de.fabian.intervall.domain.decrementTime
import de.fabian.intervall.domain.describe
import de.fabian.intervall.domain.formatDuration
import de.fabian.intervall.domain.incrementTime
import de.fabian.intervall.domain.toPhases
import de.fabian.intervall.domain.totalDurationSec
import de.fabian.intervall.ui.StepperRow
import de.fabian.intervall.ui.TimeInputDialog
import de.fabian.intervall.ui.TabularNumbers
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onStarted: () -> Unit,
    onOpenProfiles: () -> Unit,
    onOpenSettings: () -> Unit,
    topBanner: @Composable () -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val editor = state.editor ?: return
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showSave by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        topBar = {
            HomeTopBar(
                profileName = editor.profileName,
                onDetach = viewModel::detachProfile,
                onOpenSettings = onOpenSettings,
            )
        },
        bottomBar = {
            BottomActions(
                onStart = { viewModel.start(); onStarted() },
                onSave = { showSave = true },
                onOpenProfiles = onOpenProfiles,
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            topBanner()
            QuickStart(
                last = state.lastWorkout,
                favorites = state.favorites,
                onStartLast = { viewModel.startLast(); onStarted() },
                onStartProfile = { viewModel.startProfile(it); onStarted() },
            )
            Editor(config = editor.config, onChange = viewModel::updateConfig)
            Summary(editor.config)
            Spacer(Modifier.height(8.dp))
        }
    }

    if (showSave) {
        SaveDialog(
            editor = editor,
            onDismiss = { showSave = false },
            onUpdate = {
                viewModel.updateLoadedProfile {
                    showSave = false
                    scope.launch { snackbar.showSnackbar("Profil „${editor.profileName}“ aktualisiert") }
                }
            },
            onSaveNew = { name, onError ->
                viewModel.saveAsNew(name) { error ->
                    if (error == null) {
                        showSave = false
                        scope.launch { snackbar.showSnackbar("Profil „${name.trim()}“ gespeichert") }
                    } else {
                        onError(error)
                    }
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeTopBar(profileName: String?, onDetach: () -> Unit, onOpenSettings: () -> Unit) {
    TopAppBar(
        title = {
            if (profileName == null) {
                Text("Intervall", fontWeight = FontWeight.SemiBold)
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(profileName, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, false))
                    IconButton(onClick = onDetach) {
                        Icon(Icons.Default.Close, contentDescription = "Profil schließen")
                    }
                }
            }
        },
        actions = {
            IconButton(onClick = onOpenSettings) { Icon(Icons.Default.Settings, contentDescription = "Einstellungen") }
        },
    )
}

@Composable
private fun BottomActions(onStart: () -> Unit, onSave: () -> Unit, onOpenProfiles: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, tonalElevation = 3.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Button(
                onClick = onStart,
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp),
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null)
                Spacer(Modifier.size(8.dp))
                Text("Start", style = MaterialTheme.typography.titleMedium)
            }
            FilledTonalIconButton(onClick = onSave, modifier = Modifier.size(56.dp)) {
                Icon(Icons.Default.Save, contentDescription = "Speichern")
            }
            FilledTonalIconButton(onClick = onOpenProfiles, modifier = Modifier.size(56.dp)) {
                Icon(Icons.AutoMirrored.Filled.List, contentDescription = "Profile")
            }
        }
    }
}

@Composable
private fun QuickStart(
    last: LastWorkout?,
    favorites: List<Profile>,
    onStartLast: () -> Unit,
    onStartProfile: (Profile) -> Unit,
) {
    if (last == null && favorites.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (last != null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Zuletzt", style = MaterialTheme.typography.labelMedium)
                        Text(
                            last.source.name ?: "Eigenes Workout",
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            "${last.config.describe()} · ${formatDuration(last.config.totalDurationSec())} gesamt",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    FilledIconButton(onClick = onStartLast, modifier = Modifier.size(56.dp)) {
                        Icon(Icons.Default.PlayArrow, contentDescription = "Letztes Workout starten")
                    }
                }
            }
        }
        if (favorites.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 2.dp)) {
                items(favorites, key = { it.id }) { profile ->
                    AssistChip(
                        onClick = { onStartProfile(profile) },
                        label = { Text(profile.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        leadingIcon = {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, Modifier.size(AssistChipDefaults.IconSize))
                        },
                    )
                }
            }
        }
    }
}

private enum class TimeField(val label: String, val min: Int) {
    WARMUP("Aufwärmen", 0), WORK("Intervall", 1), REST("Pause", 0), SET_REST("Satzpause", 0), COOLDOWN("Auslaufen", 0);

    fun get(c: WorkoutConfig) = when (this) {
        WARMUP -> c.warmupSec
        WORK -> c.workSec
        REST -> c.restSec
        SET_REST -> c.setRestSec
        COOLDOWN -> c.cooldownSec
    }

    fun set(c: WorkoutConfig, v: Int) = when (this) {
        WARMUP -> c.copy(warmupSec = v)
        WORK -> c.copy(workSec = v)
        REST -> c.copy(restSec = v)
        SET_REST -> c.copy(setRestSec = v)
        COOLDOWN -> c.copy(cooldownSec = v)
    }
}

@Composable
private fun Editor(config: WorkoutConfig, onChange: ((WorkoutConfig) -> WorkoutConfig) -> Unit) {
    var editing by rememberSaveable { mutableStateOf<TimeField?>(null) }
    var showLabels by rememberSaveable { mutableStateOf(config.workLabel != null || config.restLabel != null) }

    @Composable
    fun TimeRow(field: TimeField, label: String = field.label) {
        val value = field.get(config)
        StepperRow(
            label = label,
            valueText = formatDuration(value),
            onDecrement = { onChange { field.set(it, decrementTime(field.get(it), field.min)) } },
            onIncrement = { onChange { field.set(it, incrementTime(field.get(it))) } },
            canDecrement = value > field.min,
            canIncrement = value < WorkoutConfig.MAX_SEC,
            onValueClick = { editing = field },
        )
    }

    @Composable
    fun CountRow(label: String, value: Int, max: Int, update: (WorkoutConfig, Int) -> WorkoutConfig) {
        StepperRow(
            label = label,
            valueText = value.toString(),
            onDecrement = { onChange { c -> update(c, (value - 1).coerceAtLeast(1)) } },
            onIncrement = { onChange { c -> update(c, (value + 1).coerceAtMost(max)) } },
            canDecrement = value > 1,
            canIncrement = value < max,
        )
    }

    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
        Column(Modifier.padding(vertical = 8.dp)) {
            TimeRow(TimeField.WARMUP)
            HorizontalDivider(Modifier.padding(horizontal = 16.dp))
            TimeRow(TimeField.WORK, config.workLabel ?: TimeField.WORK.label)
            TimeRow(TimeField.REST, config.restLabel ?: TimeField.REST.label)
            CountRow("Anzahl", config.rounds, WorkoutConfig.MAX_ROUNDS) { c, v -> c.copy(rounds = v) }
            HorizontalDivider(Modifier.padding(horizontal = 16.dp))
            CountRow("Sätze", config.sets, WorkoutConfig.MAX_SETS) { c, v -> c.copy(sets = v) }
            AnimatedVisibility(config.sets > 1) { TimeRow(TimeField.SET_REST) }
            HorizontalDivider(Modifier.padding(horizontal = 16.dp))
            TimeRow(TimeField.COOLDOWN)
            HorizontalDivider(Modifier.padding(horizontal = 16.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showLabels = !showLabels }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Namen", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Icon(if (showLabels) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null)
            }
            AnimatedVisibility(showLabels) {
                Column(
                    Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LabelField("Name für Intervall", "Intervall", config.workLabel) { v -> onChange { it.copy(workLabel = v) } }
                    LabelField("Name für Pause", "Pause", config.restLabel) { v -> onChange { it.copy(restLabel = v) } }
                }
            }
        }
    }

    editing?.let { field ->
        TimeInputDialog(
            title = field.label,
            initialSec = field.get(config),
            minSec = field.min,
            maxSec = WorkoutConfig.MAX_SEC,
            onDismiss = { editing = null },
            onConfirm = { v -> onChange { field.set(it, v) }; editing = null },
        )
    }
}

@Composable
private fun LabelField(label: String, placeholder: String, value: String?, onChange: (String?) -> Unit) {
    OutlinedTextField(
        value = value.orEmpty(),
        onValueChange = { new -> if (new.length <= WorkoutConfig.MAX_LABEL) onChange(new.ifEmpty { null }) },
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun Summary(config: WorkoutConfig) {
    val phases = config.toPhases().size
    Text(
        text = "Gesamt ${formatDuration(config.totalDurationSec())} · $phases Phasen",
        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = TabularNumbers),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
    )
}

@Composable
private fun SaveDialog(
    editor: EditorState,
    onDismiss: () -> Unit,
    onUpdate: () -> Unit,
    onSaveNew: (String, (ProfileNameError) -> Unit) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf<ProfileNameError?>(null) }
    val loaded = editor.profileName
    val focus = remember { FocusRequester() }
    // Ohne geladenes Profil ist ein Name das Einzige, was fehlt: direkt fokussieren.
    LaunchedEffect(Unit) { if (loaded == null) focus.requestFocus() }
    val submit = { if (name.isNotBlank()) onSaveNew(name) { error = it } }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Profil speichern") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (loaded != null) {
                    OutlinedButton(onClick = onUpdate, modifier = Modifier.fillMaxWidth()) {
                        Text("„$loaded“ aktualisieren", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text("oder als neues Profil:", style = MaterialTheme.typography.bodyMedium)
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text("Profilname") },
                    singleLine = true,
                    isError = error != null,
                    supportingText = error?.let { { Text(it.message) } },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focus),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = submit, enabled = name.isNotBlank()) {
                Text(if (loaded != null) "Als neu speichern" else "Speichern")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Abbrechen") } },
    )
}
