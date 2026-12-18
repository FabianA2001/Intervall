package de.fabian.intervall.service

import android.content.Context
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import de.fabian.intervall.MainActivity
import de.fabian.intervall.R
import de.fabian.intervall.data.AppPreferences
import de.fabian.intervall.data.ProfileRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/** Hält die App-Shortcuts (langes Drücken aufs Icon) aktuell: letztes Workout + bis zu 3 Favoriten. */
class ShortcutPublisher(
    private val context: Context,
    private val profiles: ProfileRepository,
    private val prefs: AppPreferences,
) {
    fun start(scope: CoroutineScope) {
        scope.launch {
            combine(prefs.lastWorkout, profiles.profiles) { last, all ->
                val favorites = all.filter { it.isFavorite }.take(MAX_FAVORITES).map { it.id to it.name }
                (last != null) to favorites
            }.distinctUntilChanged().collect { (hasLast, favorites) -> publish(hasLast, favorites) }
        }
    }

    private fun publish(hasLast: Boolean, favorites: List<Pair<Long, String>>) {
        val shortcuts = buildList {
            if (hasLast) {
                add(
                    ShortcutInfoCompat.Builder(context, ID_LAST)
                        .setShortLabel("Letztes Workout")
                        .setIcon(IconCompat.createWithResource(context, R.drawable.ic_shortcut_play))
                        .setIntent(intent().putExtra(EXTRA_LAST, true))
                        .setRank(0)
                        .build(),
                )
            }
            favorites.forEachIndexed { index, (id, name) ->
                add(
                    ShortcutInfoCompat.Builder(context, "profile_$id")
                        .setShortLabel(name.take(25))
                        .setLongLabel(name)
                        .setIcon(IconCompat.createWithResource(context, R.drawable.ic_shortcut_star))
                        .setIntent(intent().putExtra(EXTRA_PROFILE_ID, id))
                        .setRank(index + 1)
                        .build(),
                )
            }
        }
        try {
            ShortcutManagerCompat.setDynamicShortcuts(context, shortcuts)
        } catch (_: IllegalStateException) {
            // Gerät gesperrt oder Rate-Limit: beim nächsten Wechsel erneut versuchen.
        }
    }

    private fun intent() = Intent(context, MainActivity::class.java)
        .setAction(ACTION_QUICK_START)
        .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)

    companion object {
        const val ACTION_QUICK_START = "de.fabian.intervall.QUICK_START"
        const val EXTRA_LAST = "last"
        const val EXTRA_PROFILE_ID = "profileId"
        private const val ID_LAST = "last"
        private const val MAX_FAVORITES = 3
    }
}
