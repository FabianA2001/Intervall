package com.intervall

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController


class TimeData {
    private var aufwaermen: Int = 0
    private var interval: Int = 0
    private var pause: Int = 0
    private var anzahl: Int = 0
    private var auslaufen: Int = 0

    fun aufwaermen(): Int {
        return aufwaermen
    }

    fun interval(): Int {
        return interval
    }

    fun pause(): Int {

        return pause
    }

    fun anzahl(): Int {
        return anzahl
    }

    fun auslaufen(): Int {
        return auslaufen
    }

    fun setAufwaermen(seconds: Int) {
        aufwaermen = seconds
        return
    }

    fun setInterval(seconds: Int) {
        interval = seconds
    }

    fun setPause(seconds: Int) {
        pause = seconds
    }

    fun setAnzahl(amount: Int) {
        anzahl = amount
    }

    fun setAuslaufen(seconds: Int) {
        auslaufen = seconds
    }

    fun getSecondsList(): List<Int> {
        val list = mutableListOf<Int>()
        if (aufwaermen > 0) {
            list.add(aufwaermen)
        }
        for (i in 1..anzahl) {
            if (interval > 0) {
                list.add(interval)
            }
            if (pause > 0 && i != anzahl) {
                list.add(pause)
            }
        }
        if (auslaufen > 0) {
            list.add(auslaufen)
        }
        println(list)
        return list
    }
}


@Composable
fun Home(navController: NavController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()


    val timeData = TimeData()


    Column(
        modifier = Modifier
            .fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(32.dp))
        TimeInput("Aufwärmen", defaultSec = timeData.aufwaermen()) {
            timeData.setAufwaermen(it)
        }
        TimeInput("Intervall", defaultSec = timeData.interval()) {
            timeData.setInterval(it)
        }
        TimeInput("Pause", defaultSec = timeData.pause()) {
            timeData.setPause(it)
        }
        AmountInput("Anzahl", defaultAmount = timeData.anzahl()) {
            timeData.setAnzahl(it)
        }
        TimeInput("Auslaufen", defaultSec = timeData.auslaufen()) {
            timeData.setAuslaufen(it)
        }
        Button(
            onClick = {
                val secondsList = timeData.getSecondsList()
                val listString = secondsList.joinToString(",")
                navController.navigate("timer/$listString")
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Text("Starte Timer", style = MaterialTheme.typography.bodyLarge)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                },
                modifier = Modifier
                    .weight(1f)
            ) {
                Text("Save Profile", style = MaterialTheme.typography.bodyMedium)
            }
            Button(
                onClick = {
                },
                modifier = Modifier
                    .weight(1f)
            ) {
                Text("Load Profile", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
fun AmountInput(
    name: String = "TimeInput",
    defaultAmount: Int = 0,
    onTimeChange: (totalSeconds: Int) -> Unit = {}
) {
    var amount by remember { mutableStateOf(defaultAmount.toString()) }

    // Update amount when defaultAmount changes
    LaunchedEffect(defaultAmount) {
        amount = defaultAmount.toString()
    }

    // Gesamtzeit in Sekunden berechnen und zurückgeben
    LaunchedEffect(amount) {
        onTimeChange(amount.toIntOrNull() ?: 0)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Text(
            text = name,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
            value = amount,
            onValueChange = { new: String ->
                if (new.length <= 3 && new.all { it.isDigit() }) {
                    amount = new
                }
            },
            label = { Text("Anzahl") },
            modifier = Modifier.width(100.dp),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )

        Spacer(modifier = Modifier.height(23.dp))
    }
}

@Composable
fun TimeInput(
    name: String = "TimeInput",
    defaultSec: Int = 0,
    defaultMin: Int = 0,
    onTimeChange: (totalSeconds: Int) -> Unit = {}
) {
    var minutes by remember { mutableStateOf(defaultMin.toString()) }
    var seconds by remember { mutableStateOf(defaultSec.toString()) }

    // Update seconds when defaultSec changes
    LaunchedEffect(defaultSec) {
        val totalSeconds = defaultSec
        minutes = (totalSeconds / 60).toString()
        seconds = (totalSeconds % 60).toString()
    }

    // Gesamtzeit in Sekunden berechnen und zurückgeben
    LaunchedEffect(minutes, seconds) {
        val min = minutes.toIntOrNull() ?: 0
        val sec = seconds.toIntOrNull() ?: 0
        onTimeChange(min * 60 + sec)
    }



    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Text(
            text = name,
            style = MaterialTheme.typography.titleMedium,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = minutes,
                onValueChange = { new: String ->
                    if (new.length <= 3 && new.all { it.isDigit() }) {
                        minutes = new
                    }
                },
                label = { Text("Minuten") },
                modifier = Modifier.width(100.dp),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )

            Text(":", style = MaterialTheme.typography.titleMedium)

            OutlinedTextField(
                value = seconds,
                onValueChange = { new ->
                    if (new.length <= 2 && new.all { it.isDigit() }) {
                        val intVal = new.toIntOrNull() ?: 0
                        // Sekunden maximal 59
                        if (intVal in 0..59) seconds = new
                    }
                },
                label = { Text("Sekunden") },
                modifier = Modifier.width(100.dp),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
        }
        Spacer(modifier = Modifier.height(23.dp))
    }
}