package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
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
  version = 5,
  exportSchema = false,
)
abstract class FoundationDatabase : RoomDatabase() {
  abstract fun foundationDao(): FoundationDao

  companion object {
    @Volatile
    private var INSTANCE: FoundationDatabase? = null

    private val MIGRATION_4_5 =
      object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL("ALTER TABLE members ADD COLUMN bloodGroup TEXT NOT NULL DEFAULT ''")
          db.execSQL("ALTER TABLE members ADD COLUMN emergencyContact TEXT NOT NULL DEFAULT ''")
          db.execSQL("ALTER TABLE members ADD COLUMN joinDate TEXT NOT NULL DEFAULT ''")
        }
      }

    fun getInstance(context: Context): FoundationDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          FoundationDatabase::class.java,
          "hirapara_foundation.db",
        )
          .addMigrations(MIGRATION_4_5)
          .fallbackToDestructiveMigration(dropAllTables = true)
          .build()
          .also { INSTANCE = it }
      }
    }
  }
}
