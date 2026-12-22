package com.qabsi.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [NoteEntity::class],
    version = 1,
    exportSchema = false
)
abstract class QabsiDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao

    companion object {
        @Volatile
        private var INSTANCE: QabsiDatabase? = null

        fun getInstance(context: Context): QabsiDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    QabsiDatabase::class.java,
                    "qabsi.db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
