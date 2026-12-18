package de.fabian.intervall.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [ProfileEntity::class], version = 1, exportSchema = true)
abstract class IntervallDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao

    companion object {
        fun create(context: Context): IntervallDatabase =
            Room.databaseBuilder(context, IntervallDatabase::class.java, "intervall.db").build()
    }
}
