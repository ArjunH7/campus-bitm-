package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ComplaintEntity::class,
        ComplaintStatusUpdateEntity::class,
        ComplaintInternalNoteEntity::class,
        FaqEntity::class,
        NotificationEntity::class,
        AuditLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class PortalDatabase : RoomDatabase() {
    abstract fun portalDao(): PortalDao

    companion object {
        @Volatile
        private var INSTANCE: PortalDatabase? = null

        fun getInstance(context: Context): PortalDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PortalDatabase::class.java,
                    "campusvoice_portal.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
