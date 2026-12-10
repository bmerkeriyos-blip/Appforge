package com.example.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.BuildRecordEntity
import com.example.data.local.ProjectEntity
import com.example.data.repository.StudioRepository
import com.example.domain.model.ActiveBuildJob
import com.example.domain.model.BuildOutputType
import com.example.domain.model.BuildVariant
import com.example.domain.model.EngineAdapterInfo
import com.example.domain.model.MarketplaceItem
import com.example.domain.model.NeonAccent
import com.example.domain.model.ProjectFormat
import com.example.domain.model.StorageStats
import com.example.domain.model.StudioSettings
import com.example.domain.model.StudioThemeMode
import com.example.domain.model.TemplateCategory
import com.example.domain.model.UiNode
import com.example.service.ImportResult
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class StudioUiState(
  val projects: List<ProjectEntity> = emptyList(),
  val buildHistory: List<BuildRecordEntity> = emptyList(),
  val activeBuilds: List<ActiveBuildJob> = emptyList(),
  val settings: StudioSettings = StudioSettings(),
  val marketplaceItems: List<MarketplaceItem> = emptyList(),
  val engines: List<EngineAdapterInfo> = emptyList(),
  val storageStats: StorageStats = StorageStats(0, 0, 0, 0, 0),
  val statusBanner: String? = null,
  val lastImportReport: ImportResult? = null,
  val remoteHealthResult: String? = null,
  val isTestingRemote: Boolean = false,
)

class StudioViewModel(private val repository: StudioRepository) : ViewModel() {

  private val _statusBanner = MutableStateFlow<String?>(null)
  private val _lastImportReport = MutableStateFlow<ImportResult?>(null)
  private val _remoteHealthResult = MutableStateFlow<String?>(null)
  private val _isTestingRemote = MutableStateFlow(false)
  private val _storageStats = MutableStateFlow(StorageStats(0, 0, 0, 0, 0))

  val uiState: StateFlow<StudioUiState> =
    combine(
        repository.projectsFlow,
        repository.buildHistoryFlow,
        repository.activeBuildsFlow,
        repository.settingsFlow,
        repository.marketplaceFlow,
      ) { projects, history, active, settings, market ->
        StudioUiState(
          projects = projects,
          buildHistory = history,
          activeBuilds = active,
          settings = settings,
          marketplaceItems = market,
          engines = repository.listEngines(settings),
          storageStats = _storageStats.value,
          statusBanner = _statusBanner.value,
          lastImportReport = _lastImportReport.value,
          remoteHealthResult = _remoteHealthResult.value,
          isTestingRemote = _isTestingRemote.value,
        )
      }
      .combine(_storageStats) { state, stats -> state.copy(storageStats = stats) }
      .combine(_statusBanner) { state, msg -> state.copy(statusBanner = msg) }
      .combine(_lastImportReport) { state, rep -> state.copy(lastImportReport = rep) }
      .combine(_remoteHealthResult) { state, health -> state.copy(remoteHealthResult = health) }
      .combine(_isTestingRemote) { state, testing -> state.copy(isTestingRemote = testing) }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = StudioUiState(),
      )

  init {
    refreshStorageStats()
  }

  fun clearBanner() {
    _statusBanner.value = null
  }

  fun clearImportReport() {
    _lastImportReport.value = null
  }

  fun refreshStorageStats() {
    viewModelScope.launch {
      val count = uiState.value.projects.size
      _storageStats.value = repository.computeStorageStats(count)
    }
  }

  fun createProject(
    name: String,
    format: ProjectFormat,
    packageId: String,
    onCreated: (ProjectEntity) -> Unit = {},
  ) {
    val cleanName = name.trim().ifBlank { "UntitledForgeApp" }
    val cleanPkg = packageId.trim().ifBlank { "com.appforge.sample" }
    viewModelScope.launch {
      val entity = repository.createProject(cleanName, format, cleanPkg)
      refreshStorageStats()
      _statusBanner.value = "Created ${entity.name} (${format.shortTag})"
      onCreated(entity)
    }
  }

  fun importDocument(uri: Uri, onImported: (String) -> Unit = {}) {
    viewModelScope.launch {
      repository
        .importFromDocumentUri(uri)
        .onSuccess { res ->
          _lastImportReport.value = res
          refreshStorageStats()
          _statusBanner.value =
            "Imported ${res.projectName} (${res.detectedFormat.displayName})"
          onImported(res.projectId)
        }
        .onFailure { err ->
          _statusBanner.value = "Import failed: ${err.message ?: "Unknown error"}"
        }
    }
  }

  fun importFolder(treeUri: Uri, onImported: (String) -> Unit = {}) {
    viewModelScope.launch {
      repository
        .importFromDocumentTree(treeUri)
        .onSuccess { res ->
          _lastImportReport.value = res
          refreshStorageStats()
          _statusBanner.value =
            "Imported folder ${res.projectName} (${res.fileCount} files)"
          onImported(res.projectId)
        }
        .onFailure { err ->
          _statusBanner.value = "Folder import failed: ${err.message ?: "Unknown error"}"
        }
    }
  }

  fun toggleFavorite(project: ProjectEntity) {
    viewModelScope.launch { repository.toggleFavorite(project.id, project.isFavorite) }
  }

  fun renameProject(project: ProjectEntity, newName: String) {
    viewModelScope.launch {
      repository.renameProject(project, newName)
      _statusBanner.value = "Renamed project to $newName"
    }
  }

  fun updatePackageId(project: ProjectEntity, pkgId: String) {
    viewModelScope.launch {
      repository.updatePackageId(project, pkgId)
      _statusBanner.value = "Updated package ID to $pkgId"
    }
  }

  fun duplicateProject(project: ProjectEntity) {
    viewModelScope.launch {
      val copy = repository.duplicateProject(project)
      refreshStorageStats()
      _statusBanner.value = "Duplicated as ${copy.name}"
    }
  }

  fun deleteProject(project: ProjectEntity) {
    viewModelScope.launch {
      repository.deleteProject(project)
      refreshStorageStats()
      _statusBanner.value = "Deleted ${project.name}"
    }
  }

  fun exportProjectZip(project: ProjectEntity, destUri: Uri) {
    viewModelScope.launch {
      repository.fileService
        .exportProjectToZipUri(project.rootPath, destUri)
        .onSuccess { bytes -> _statusBanner.value = "Exported ZIP ($bytes bytes source)" }
        .onFailure { _statusBanner.value = "Export failed: ${it.message}" }
    }
  }

  fun exportOriginalArchive(project: ProjectEntity, destUri: Uri) {
    viewModelScope.launch {
      repository.fileService
        .exportOriginalArchiveToUri(project.id, destUri)
        .onSuccess { bytes -> _statusBanner.value = "Exported original archive ($bytes bytes)" }
        .onFailure { _statusBanner.value = "Original archive unavailable: ${it.message}" }
    }
  }

  fun hasOriginalArchive(projectId: String): Boolean =
    repository.fileService.hasOriginalArchive(projectId) != null

  fun exportArtifactToUri(artifactPath: String, destUri: Uri) {
    viewModelScope.launch {
      repository.fileService
        .exportFileToUri(File(artifactPath), destUri)
        .onSuccess { bytes -> _statusBanner.value = "Exported artifact ($bytes bytes)" }
        .onFailure { _statusBanner.value = "Artifact export failed: ${it.message}" }
    }
  }

  fun startBuild(project: ProjectEntity, variant: BuildVariant, outputType: BuildOutputType) {
    viewModelScope.launch {
      repository.startBuild(project, variant, outputType)
      _statusBanner.value = "Queued ${outputType.label} (${variant.label}) for ${project.name}"
    }
  }

  fun cancelBuild(buildId: String) = repository.cancelBuild(buildId)

  fun dismissCompletedJob(buildId: String) = repository.dismissCompletedJob(buildId)

  fun clearBuildHistory() {
    viewModelScope.launch {
      repository.clearBuildHistory()
      _statusBanner.value = "Build history cleared"
    }
  }

  fun applyMarketplaceItem(project: ProjectEntity, item: MarketplaceItem) {
    viewModelScope.launch {
      val count = repository.applyMarketplaceItemToProject(project, item)
      refreshStorageStats()
      _statusBanner.value = "Added '${item.title}' ($count file(s)) to ${project.name}"
    }
  }

  fun saveCustomTemplate(
    title: String,
    category: TemplateCategory,
    description: String,
    targetFormat: ProjectFormat,
    tags: List<String>,
    files: Map<String, String>,
    designerNodes: List<UiNode> = emptyList(),
  ) {
    viewModelScope.launch {
      repository.saveCustomTemplate(
        title,
        category,
        description,
        targetFormat,
        tags,
        files,
        designerNodes,
      )
      _statusBanner.value = "Saved '$title' to local marketplace"
    }
  }

  fun deleteCustomTemplate(id: String) {
    viewModelScope.launch {
      repository.deleteCustomTemplate(id)
      _statusBanner.value = "Removed custom template"
    }
  }

  fun testRemoteBuildServer(url: String, token: String) {
    viewModelScope.launch {
      _isTestingRemote.value = true
      _remoteHealthResult.value = null
      val res = repository.testRemoteBuildServer(url, token)
      _isTestingRemote.value = false
      _remoteHealthResult.value =
        res.fold(
          onSuccess = { it },
          onFailure = { "Connection failed: ${it.message ?: "Unreachable"}" },
        )
    }
  }

  fun backupWorkspace(destUri: Uri) {
    viewModelScope.launch {
      repository
        .backupWorkspace(destUri)
        .onSuccess { bytes -> _statusBanner.value = "Workspace backed up ($bytes bytes source)" }
        .onFailure { _statusBanner.value = "Backup failed: ${it.message}" }
    }
  }

  fun restoreWorkspace(srcUri: Uri) {
    viewModelScope.launch {
      repository
        .restoreWorkspace(srcUri)
        .onSuccess { count ->
          refreshStorageStats()
          _statusBanner.value = "Restored $count project(s) from backup"
        }
        .onFailure { _statusBanner.value = "Restore failed: ${it.message}" }
    }
  }

  fun clearArtifactsCache() {
    viewModelScope.launch {
      repository.clearArtifactsCache()
      refreshStorageStats()
      _statusBanner.value = "Cleared build artifacts & temporary backup cache"
    }
  }

  fun updateThemeMode(mode: StudioThemeMode) =
    viewModelScope.launch { repository.updateThemeMode(mode) }

  fun updateAccent(accent: NeonAccent) =
    viewModelScope.launch { repository.updateAccent(accent) }

  fun updateEditorFontSize(sizeSp: Int) =
    viewModelScope.launch { repository.updateEditorFontSize(sizeSp) }

  fun updateAutosave(enabled: Boolean, intervalSec: Int? = null) =
    viewModelScope.launch { repository.updateAutosave(enabled, intervalSec) }

  fun updateLineNumbers(show: Boolean) =
    viewModelScope.launch { repository.updateLineNumbers(show) }

  fun updateWordWrap(wrap: Boolean) =
    viewModelScope.launch { repository.updateWordWrap(wrap) }

  fun updateDefaultBuildVariant(variant: BuildVariant) =
    viewModelScope.launch { repository.updateDefaultBuildVariant(variant) }

  fun updateSandboxWebPreviewJs(enabled: Boolean) =
    viewModelScope.launch { repository.updateSandboxWebPreviewJs(enabled) }

  fun updateRemoteBuildConfig(url: String, token: String, aiaUrl: String) =
    viewModelScope.launch {
      repository.updateRemoteBuildConfig(url, token, aiaUrl)
      _statusBanner.value = "Engine connection configuration saved"
    }

  fun resetPreferences() =
    viewModelScope.launch {
      repository.resetPreferences()
      _statusBanner.value = "Settings reset to defaults"
    }

  class Factory(private val repository: StudioRepository) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
      StudioViewModel(repository) as T
  }
}
