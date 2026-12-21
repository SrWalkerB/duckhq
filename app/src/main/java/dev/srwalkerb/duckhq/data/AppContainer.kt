package dev.srwalkerb.duckhq.data

import android.content.Context
import androidx.room.Room
import dev.srwalkerb.duckhq.data.archive.ArchiveOpener
import dev.srwalkerb.duckhq.data.db.AppDatabase
import dev.srwalkerb.duckhq.data.db.MIGRATION_1_2
import dev.srwalkerb.duckhq.data.scanner.LibraryScanner
import dev.srwalkerb.duckhq.data.settings.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Injeção de dependências manual: um objeto por app. */
class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val database: AppDatabase = Room.databaseBuilder(appContext, AppDatabase::class.java, "duckhq.db")
        .addMigrations(MIGRATION_1_2)
        .fallbackToDestructiveMigration(true)
        .build()
    val comics = database.comicDao()
    val settings = SettingsRepository(appContext)
    val archives = ArchiveOpener(appContext)
    val scanner = LibraryScanner(appContext, comics, settings, archives, appScope)

    fun onAppStart() {
        appScope.launch {
            val s = settings.settings.first()
            if (s.autoScan && (s.folders.isNotEmpty() || s.deviceScan)) scanner.scanAll()
        }
    }
}
