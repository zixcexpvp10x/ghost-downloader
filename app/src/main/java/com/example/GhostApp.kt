package com.example

import android.app.Application
import com.example.data.local.GhostDatabase
import com.example.data.local.SettingsDataStore
import com.example.data.repository.GhostRepository
import com.example.engine.DownloadEngine
import com.example.engine.LinkAnalyzerService
import com.example.engine.MediaConverterEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(application: Application) {
    val database = GhostDatabase.getInstance(application)
    val settingsStore = SettingsDataStore(application)
    val repository = GhostRepository(
        downloadDao = database.downloadDao(),
        bookmarkDao = database.bookmarkDao(),
        playlistDao = database.playlistDao(),
        conversionDao = database.conversionDao(),
        settingsStore = settingsStore
    )
    val analyzerService = LinkAnalyzerService()
    val converterEngine = MediaConverterEngine(application)
    val downloadEngine = DownloadEngine(application, repository, converterEngine)
}

class GhostApp : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        appScope.launch {
            container.repository.seedInitialDataIfEmpty()
        }
    }
}
