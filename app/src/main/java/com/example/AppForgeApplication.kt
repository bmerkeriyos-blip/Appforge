package com.example

import android.app.Application
import com.example.data.local.SettingsDataStore
import com.example.data.local.StudioDatabase
import com.example.data.repository.StudioRepository
import com.example.service.BuildOrchestrator
import com.example.service.DiagnosticsService
import com.example.service.EngineRegistry
import com.example.service.ProjectFileService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class AppForgeApplication : Application() {
  private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

  val database: StudioDatabase by lazy { StudioDatabase.getInstance(this) }
  val settingsDataStore: SettingsDataStore by lazy { SettingsDataStore(this) }
  val fileService: ProjectFileService by lazy { ProjectFileService(this) }
  val diagnosticsService: DiagnosticsService by lazy { DiagnosticsService() }
  val engineRegistry: EngineRegistry by lazy { EngineRegistry(fileService, diagnosticsService) }
  val buildOrchestrator: BuildOrchestrator by lazy {
    BuildOrchestrator(engineRegistry, database.buildRecordDao(), applicationScope)
  }
  val repository: StudioRepository by lazy {
    StudioRepository(
      projectDao = database.projectDao(),
      buildRecordDao = database.buildRecordDao(),
      customTemplateDao = database.customTemplateDao(),
      settingsDataStore = settingsDataStore,
      fileService = fileService,
      diagnosticsService = diagnosticsService,
      engineRegistry = engineRegistry,
      buildOrchestrator = buildOrchestrator,
    )
  }
}
