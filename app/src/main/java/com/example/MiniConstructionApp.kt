package com.example

import android.app.Application
import androidx.room.Room
import com.example.core.common.NetworkMonitor
import com.example.core.database.ZoneDatabase
import com.example.core.network.SupabaseClient
import com.example.core.security.SessionPreferences
import com.example.data.MiniZoneRepository

class AppContainer(app: Application) {
    val database: ZoneDatabase = Room.databaseBuilder(
        app,
        ZoneDatabase::class.java,
        "mini_construction_zone.db"
    ).fallbackToDestructiveMigration(true).build()

    val preferences = SessionPreferences(app)
    val networkMonitor = NetworkMonitor(app)
    val supabaseClient = SupabaseClient()

    val audioAlertManager = com.example.core.common.AudioAlertManager(app)

    val repository = MiniZoneRepository(
        api = supabaseClient,
        dao = database.zoneDao(),
        prefs = preferences,
        network = networkMonitor
    )
}

class MiniConstructionApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
