package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.foundationDataStore: DataStore<Preferences> by preferencesDataStore(
  name = "hirapara_admin_prefs"
)

class AdminPreferences(private val dataStore: DataStore<Preferences>) {

  constructor(context: Context) : this(context.applicationContext.foundationDataStore)

  val isAdminMode: Flow<Boolean> = dataStore.data.map { it[KEY_IS_ADMIN] ?: false }

  suspend fun getAdminPin(): String = dataStore.data.map { it[KEY_ADMIN_PIN] ?: DEFAULT_PIN }.first()

  suspend fun hasSeededCsv(): Boolean = dataStore.data.map { it[KEY_SEEDED_CSV] ?: false }.first()

  suspend fun setSeededCsv(seeded: Boolean) {
    dataStore.edit { it[KEY_SEEDED_CSV] = seeded }
  }

  suspend fun unlockAdmin(enteredPin: String): Boolean {
    val cleanPin = enteredPin.trim()
    val storedPin = getAdminPin()
    return if (cleanPin == storedPin && cleanPin.isNotEmpty()) {
      dataStore.edit { it[KEY_IS_ADMIN] = true }
      true
    } else {
      false
    }
  }

  suspend fun lockAdmin() {
    dataStore.edit { it[KEY_IS_ADMIN] = false }
  }

  suspend fun changeAdminPin(currentPin: String, newPin: String): Result<Unit> {
    val cleanCurrent = currentPin.trim()
    val cleanNew = newPin.trim()
    if (cleanNew.length < 4) {
      return Result.failure(IllegalArgumentException("নতুন পিন কমপক্ষে ৪ সংখ্যার হতে হবে।"))
    }
    val storedPin = getAdminPin()
    if (cleanCurrent != storedPin) {
      return Result.failure(IllegalArgumentException("বর্তমান এডমিন পিন সঠিক নয়।"))
    }
    dataStore.edit { it[KEY_ADMIN_PIN] = cleanNew }
    return Result.success(Unit)
  }

  companion object {
    const val DEFAULT_PIN = "2026"
    private val KEY_IS_ADMIN = booleanPreferencesKey("is_admin_mode")
    private val KEY_ADMIN_PIN = stringPreferencesKey("admin_pin")
    private val KEY_SEEDED_CSV = booleanPreferencesKey("seeded_csv_v1")
  }
}
