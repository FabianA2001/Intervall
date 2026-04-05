package com.intervall

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController

@Composable
fun ProfileScreen(navController: NavController) {
    val context = LocalContext.current.applicationContext
    var profiles by remember { mutableStateOf(emptyList<String>()) }
    var profileToDelete by remember { mutableStateOf<String?>(null) }

    fun reloadProfiles() {
        profiles = getAllProfileDataStrings(context)
    }

    LaunchedEffect(Unit) {
        reloadProfiles()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Spacer(modifier = Modifier.height(32.dp))
        Button(onClick = { navController.navigateUp() }) {
            Text("Zurück")
        }

        if (profiles.isEmpty()) {
            Text(
                text = "Keine Profile gefunden",
                style = MaterialTheme.typography.bodyLarge
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(profiles) { profileData ->
                    val profileName = profileData.substringBefore(";").ifBlank { "Unbenannt" }
                    val parsedProfile = ClassTimeData.fromStorableString(profileData)
                    val profileDetails = if (parsedProfile != null) {
                        "Aufwärmen: ${parsedProfile.aufwaermen()}s, Intervall: ${parsedProfile.interval()}s, Pause: ${parsedProfile.pause()}s, Anzahl: ${parsedProfile.anzahl()}, Auslaufen: ${parsedProfile.auslaufen()}s"
                    } else {
                        "Ungueltige Profildaten"
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (parsedProfile != null) {
                                    val secondsList = parsedProfile.getSecondsList()
                                    val listString = secondsList.joinToString(",")
                                    navController.navigate("timer/$listString")
                                }
                            }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = profileName,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = profileDetails,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        TextButton(onClick = { profileToDelete = profileData }) {
                            Text("X")
                        }
                    }
                }
            }
        }
    }

    if (profileToDelete != null) {
        val deletingProfileName = profileToDelete?.substringBefore(";").orEmpty()

        AlertDialog(
            onDismissRequest = { profileToDelete = null },
            title = { Text("Profil loeschen") },
            text = { Text("Willst du das Profil '$deletingProfileName' wirklich loeschen?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        deleteProfile(context, profileToDelete.orEmpty())
                        profileToDelete = null
                        reloadProfiles()
                    }
                ) {
                    Text("Loeschen")
                }
            },
            dismissButton = {
                TextButton(onClick = { profileToDelete = null }) {
                    Text("Abbrechen")
                }
            }
        )
    }

}