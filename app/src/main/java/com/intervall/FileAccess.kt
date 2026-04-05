package com.intervall

import android.content.Context

private const val PROFILE_FILE_EXTENSION = ".profile"

fun saveProfile(context: Context, data: String) {
    val profileName = data.substringBefore(";").trim()
    if (profileName.isEmpty()) {
        return
    }

    context.openFileOutput("$profileName$PROFILE_FILE_EXTENSION", Context.MODE_PRIVATE)
        .use { outputStream ->
            outputStream.write(data.toByteArray())
        }
}

fun deleteProfile(context: Context, data: String) {
    val profileName = data.substringBefore(";").trim()
    if (profileName.isEmpty()) {
        return
    }

    context.deleteFile("$profileName$PROFILE_FILE_EXTENSION")
}

fun getAllProfiles(context: Context): List<ClassTimeData> {
    val profiles = mutableListOf<ClassTimeData>()

    context.filesDir.listFiles()
        ?.filter { it.isFile && it.name.endsWith(PROFILE_FILE_EXTENSION) }
        ?.forEach { file ->
            val storedData = file.readText()
            val profile = ClassTimeData.fromStorableString(storedData)
            if (profile != null) {
                profiles.add(profile)
            }
        }

    return profiles
}

fun getAllProfileDataStrings(context: Context): List<String> {
    return context.filesDir.listFiles()
        ?.asSequence()
        ?.filter { it.isFile && it.name.endsWith(PROFILE_FILE_EXTENSION) }
        ?.map { it.readText() }
        ?.filter { ClassTimeData.fromStorableString(it) != null }
        ?.toList()
        ?: emptyList()
}
