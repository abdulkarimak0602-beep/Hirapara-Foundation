package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.AidCase
import com.example.data.model.AidContribution
import com.example.data.model.Donation
import com.example.data.model.Meeting
import com.example.data.model.MeetingMinute
import com.example.data.model.MeetingParticipant
import com.example.data.model.Member

@Database(
  entities = [
    Member::class,
    Donation::class,
    AidCase::class,
    AidContribution::class,
    Meeting::class,
    MeetingMinute::class,
    MeetingParticipant::class,
  ],
  version = 4,
  exportSchema = false,
)
abstract class FoundationDatabase : RoomDatabase() {
  abstract fun foundationDao(): FoundationDao

  companion object {
    @Volatile
    private var INSTANCE: FoundationDatabase? = null

    fun getInstance(context: Context): FoundationDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          FoundationDatabase::class.java,
          "hirapara_foundation.db",
        )
          .fallbackToDestructiveMigration(dropAllTables = true)
          .build()
          .also { INSTANCE = it }
      }
    }
  }
}
