package com.example

import android.app.Application
import com.example.database.SoninkeDatabase
import com.example.repository.DictionaryRepository
import com.example.repository.DocumentRepository
import com.example.repository.EcosystemRepository
import com.example.settings.SettingsRepository
import com.example.sync.CloudSyncProvider
import com.example.sync.LocalOnlyCloudSyncProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(application: Application) {
    val database: SoninkeDatabase by lazy { SoninkeDatabase.getInstance(application) }
    val documentRepository: DocumentRepository by lazy {
        DocumentRepository(
            database = database,
            documentDao = database.documentDao(),
            folderDao = database.folderDao(),
            versionDao = database.documentVersionDao()
        )
    }
    val dictionaryRepository: DictionaryRepository by lazy {
        DictionaryRepository(database.dictionaryDao(), database)
    }
    val ecosystemRepository: EcosystemRepository by lazy {
        EcosystemRepository(
            translationDao = database.translationHistoryDao(),
            learningDao = database.learningProgressDao(),
            communityDao = database.communityDao(),
            notificationDao = database.notificationDao(),
            adminRoleDao = database.adminRoleDao()
        )
    }
    val settingsRepository: SettingsRepository by lazy {
        SettingsRepository(application.applicationContext)
    }
    val cloudSyncProvider: CloudSyncProvider by lazy {
        LocalOnlyCloudSyncProvider()
    }
}

class SoninkeTextApp : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        appScope.launch {
            runCatching {
                container.dictionaryRepository.ensureBundledDictionarySeeded(this@SoninkeTextApp)
            }
        }
    }
}
