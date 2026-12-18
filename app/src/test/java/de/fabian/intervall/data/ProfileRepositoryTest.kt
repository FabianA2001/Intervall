package de.fabian.intervall.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.fabian.intervall.domain.ProfileNameError
import de.fabian.intervall.domain.WorkoutConfig
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class ProfileRepositoryTest {
    private lateinit var db: IntervallDatabase
    private lateinit var repo: ProfileRepository
    private var clock = 1_000L

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, IntervallDatabase::class.java).allowMainThreadQueries().build()
        repo = ProfileRepository(db.profileDao()) { clock++ }
    }

    @After
    fun tearDown() = db.close()

    private suspend fun create(name: String, config: WorkoutConfig = WorkoutConfig()) =
        (repo.create(name, config) as SaveResult.Saved).profile

    @Test
    fun speichernUndLaden() = runTest {
        val config = WorkoutConfig(warmupSec = 60, sets = 2, workLabel = "Sprint")
        val saved = create(" Tabata ", config)
        val loaded = repo.get(saved.id)!!
        assertEquals("Tabata", loaded.name)
        assertEquals(config, loaded.config)
    }

    @Test
    fun namenSindEindeutig() = runTest {
        create("Tabata")
        assertEquals(SaveResult.Invalid(ProfileNameError.DUPLICATE), repo.create("tabata", WorkoutConfig()))
        assertEquals(SaveResult.Invalid(ProfileNameError.EMPTY), repo.create("  ", WorkoutConfig()))
    }

    @Test
    fun umbenennenAufEigenenNamenErlaubt() = runTest {
        val p = create("Tabata")
        create("Laufen")
        assertTrue(repo.rename(p.id, "TABATA") is SaveResult.Saved)
        assertEquals(SaveResult.Invalid(ProfileNameError.DUPLICATE), repo.rename(p.id, "laufen"))
    }

    @Test
    fun sortierung() = runTest {
        val a = create("Alpha")
        val b = create("Beta")
        val c = create("Charlie")
        create("Delta")
        repo.markUsed(a.id)
        repo.markUsed(b.id) // b zuletzt benutzt
        repo.setFavorite(c.id, true)
        assertEquals(listOf("Charlie", "Beta", "Alpha", "Delta"), repo.profiles.first().map { it.name })
    }

    @Test
    fun loeschenUndWiederherstellen() = runTest {
        val p = create("Tabata")
        repo.setFavorite(p.id, true)
        val deleted = repo.delete(p.id)!!
        assertNull(repo.get(p.id))
        repo.restore(deleted)
        val restored = repo.get(p.id)!!
        assertEquals("Tabata", restored.name)
        assertTrue(restored.isFavorite)
    }

    @Test
    fun duplizieren() = runTest {
        val p = create("Tabata")
        assertEquals("Tabata (2)", repo.duplicate(p.id)!!.name)
        assertEquals("Tabata (3)", repo.duplicate(p.id)!!.name)
    }

    @Test
    fun konfigurationAktualisieren() = runTest {
        val p = create("Tabata")
        repo.updateConfig(p.id, WorkoutConfig(workSec = 45))
        assertEquals(45, repo.get(p.id)!!.config.workSec)
    }
}
