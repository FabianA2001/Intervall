package de.fabian.intervall.domain

enum class ProfileNameError(val message: String) {
    EMPTY("Bitte einen Namen eingeben"),
    TOO_LONG("Höchstens $MAX_PROFILE_NAME Zeichen"),
    DUPLICATE("Ein Profil mit diesem Namen gibt es schon"),
}

const val MAX_PROFILE_NAME = 40

/**
 * Prüft einen Profilnamen. [existingNames] sind die Namen aller anderen Profile
 * (das gerade bearbeitete Profil darf nicht enthalten sein).
 */
fun validateProfileName(name: String, existingNames: Collection<String>): ProfileNameError? {
    val trimmed = name.trim()
    return when {
        trimmed.isEmpty() -> ProfileNameError.EMPTY
        trimmed.length > MAX_PROFILE_NAME -> ProfileNameError.TOO_LONG
        existingNames.any { it.trim().equals(trimmed, ignoreCase = true) } -> ProfileNameError.DUPLICATE
        else -> null
    }
}
