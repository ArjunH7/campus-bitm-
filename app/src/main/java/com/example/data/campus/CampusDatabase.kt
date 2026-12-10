package com.example.data.campus

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        CampusBuildingEntity::class,
        CampusRoomEntity::class,
        CampusPathwayEntity::class,
        CampusEventEntity::class,
        OrganizerQaEntity::class,
        LostFoundItemEntity::class,
        LostFoundContactRequestEntity::class,
        CampusAnnouncementEntity::class,
        EmergencyContactEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class CampusDatabase : RoomDatabase() {
    abstract fun campusDao(): CampusDao

    companion object {
        @Volatile
        private var INSTANCE: CampusDatabase? = null

        fun getInstance(context: Context): CampusDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CampusDatabase::class.java,
                    "campusvoice_campus_hub.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
