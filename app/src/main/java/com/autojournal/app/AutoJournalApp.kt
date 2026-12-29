package com.autojournal.app

import android.app.Application
import com.autojournal.app.data.AppDatabase
import com.autojournal.app.data.AutoJournalRepository
import com.autojournal.app.data.SettingsRepository

class AutoJournalApp : Application() {
    val repository: AutoJournalRepository by lazy {
        val db = AppDatabase.getInstance(this)
        val settings = SettingsRepository(this)
        AutoJournalRepository(db, settings)
    }
}
