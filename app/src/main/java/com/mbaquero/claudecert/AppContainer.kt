package com.mbaquero.claudecert

import android.content.Context
import com.mbaquero.claudecert.data.BundledContentLoader
import com.mbaquero.claudecert.data.ContentRepository
import com.mbaquero.claudecert.data.ExportManager
import com.mbaquero.claudecert.data.SettingsRepository
import com.mbaquero.claudecert.data.StudyRepository
import com.mbaquero.claudecert.data.UserRepository
import com.mbaquero.claudecert.data.db.AppDatabase
import kotlinx.serialization.json.Json

/** Manual dependency container shared by all screens. */
class AppContainer(context: Context) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    val database: AppDatabase = AppDatabase.build(context)
    val settings = SettingsRepository(context)
    val content = ContentRepository(context, database, json)
    val study = StudyRepository(database, content, json)
    val user = UserRepository(database)
    val export = ExportManager(context, study)
    val bundledContent = BundledContentLoader(context, content)
}
