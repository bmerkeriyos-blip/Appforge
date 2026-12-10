package com.example.data.repository

import android.net.Uri
import com.example.data.local.BuildRecordDao
import com.example.data.local.BuildRecordEntity
import com.example.data.local.CustomTemplateDao
import com.example.data.local.CustomTemplateEntity
import com.example.data.local.ProjectDao
import com.example.data.local.ProjectEntity
import com.example.data.local.SettingsDataStore
import com.example.domain.model.ActiveBuildJob
import com.example.domain.model.BuildOutputType
import com.example.domain.model.BuildVariant
import com.example.domain.model.DiagnosticIssue
import com.example.domain.model.DiagnosticSeverity
import com.example.domain.model.EngineAdapterInfo
import com.example.domain.model.MarketplaceItem
import com.example.domain.model.NeonAccent
import com.example.domain.model.ProjectFileNode
import com.example.domain.model.ProjectFormat
import com.example.domain.model.SearchHit
import com.example.domain.model.StorageStats
import com.example.domain.model.StudioSettings
import com.example.domain.model.StudioThemeMode
import com.example.domain.model.TemplateCategory
import com.example.domain.model.UiNode
import com.example.service.BuildOrchestrator
import com.example.service.BundledTemplates
import com.example.service.DiagnosticsService
import com.example.service.EngineRegistry
import com.example.service.ImportResult
import com.example.service.ProjectFileService
import java.io.File
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first

class StudioRepository(
  private val projectDao: ProjectDao,
  private val buildRecordDao: BuildRecordDao,
  private val customTemplateDao: CustomTemplateDao,
  private val settingsDataStore: SettingsDataStore,
  val fileService: ProjectFileService,
  private val diagnosticsService: DiagnosticsService,
  private val engineRegistry: EngineRegistry,
  private val buildOrchestrator: BuildOrchestrator,
) {
  val projectsFlow: Flow<List<ProjectEntity>> = projectDao.observeAllProjects()
  val buildHistoryFlow: Flow<List<BuildRecordEntity>> = buildRecordDao.observeBuildHistory()
  val settingsFlow: Flow<StudioSettings> = settingsDataStore.settingsFlow
  val activeBuildsFlow: StateFlow<List<ActiveBuildJob>> = buildOrchestrator.activeJobs

  val marketplaceFlow: Flow<List<MarketplaceItem>> =
    customTemplateDao.observeCustomTemplates().combine(settingsFlow) { customRows, _ ->
      val customItems =
        customRows.map { row ->
          MarketplaceItem(
            id = row.id,
            title = row.title,
            category =
              TemplateCategory.entries.firstOrNull { it.name == row.categoryName }
                ?: TemplateCategory.ANDROID_UI,
            description = row.description,
            targetFormat = ProjectFormat.fromName(row.targetFormatName),
            tags = row.tagsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() },
            isBundled = false,
            files = BundledTemplates.deserializeFilesMap(row.filesJson),
            designerNodes = BundledTemplates.deserializeUiNodes(row.designerJson),
            createdAt = row.createdAt,
          )
        }
      customItems + BundledTemplates.bundledMarketplaceItems
    }

  suspend fun createProject(
    name: String,
    format: ProjectFormat,
    packageId: String,
  ): ProjectEntity {
    val result = fileService.createProjectFromTemplate(name, format, packageId)
    return persistImportResult(result)
  }

  suspend fun importFromDocumentUri(uri: Uri): Result<ImportResult> {
    val result = fileService.importFromDocumentUri(uri)
    result.onSuccess { persistImportResult(it) }
    return result
  }

  suspend fun importFromDocumentTree(treeUri: Uri): Result<ImportResult> {
    val result = fileService.importFromDocumentTree(treeUri)
    result.onSuccess { persistImportResult(it) }
    return result
  }

  private suspend fun persistImportResult(res: ImportResult): ProjectEntity {
    val now = System.currentTimeMillis()
    val diagnostics =
      diagnosticsService.analyzeProject(
        res.rootPath,
        res.detectedFormat,
        res.detectedPackageId,
      )
    val errCount = diagnostics.count { it.severity == DiagnosticSeverity.ERROR }
    val warnCount = diagnostics.count { it.severity == DiagnosticSeverity.WARNING }
    val entity =
      ProjectEntity(
        id = res.projectId,
        name = res.projectName,
        folderName = res.folderName,
        formatName = res.detectedFormat.name,
        packageId = res.detectedPackageId,
        rootPath = res.rootPath,
        isFavorite = false,
        createdAt = now,
        updatedAt = now,
        lastOpenedAt = now,
        fileCount = res.fileCount,
        totalSizeBytes = res.totalBytes,
        errorCount = errCount,
        warningCount = warnCount,
      )
    projectDao.insertProject(entity)
    return entity
  }

  suspend fun getProject(id: String): ProjectEntity? = projectDao.getProjectById(id)

  suspend fun touchProjectOpened(id: String) {
    projectDao.touchLastOpened(id, System.currentTimeMillis())
  }

  suspend fun toggleFavorite(id: String, current: Boolean) {
    projectDao.setFavorite(id, !current)
  }

  suspend fun renameProject(project: ProjectEntity, newName: String) {
    val trimmed = newName.trim()
    if (trimmed.isEmpty()) return
    projectDao.updateProject(project.copy(name = trimmed, updatedAt = System.currentTimeMillis()))
  }

  suspend fun updatePackageId(project: ProjectEntity, newPackageId: String) {
    val trimmed = newPackageId.trim()
    if (trimmed.isEmpty()) return
    projectDao.updateProject(
      project.copy(packageId = trimmed, updatedAt = System.currentTimeMillis())
    )
  }

  suspend fun duplicateProject(project: ProjectEntity): ProjectEntity {
    val dupResult = fileService.duplicateProjectFiles(project.rootPath, "${project.name} Copy")
    return persistImportResult(dupResult)
  }

  suspend fun deleteProject(project: ProjectEntity) {
    fileService.deleteProjectDirectory(project.id, project.rootPath)
    projectDao.deleteProjectById(project.id)
  }

  suspend fun refreshProjectStats(project: ProjectEntity): ProjectEntity {
    val stats = fileService.computeFolderStats(File(project.rootPath))
    val format = ProjectFormat.fromName(project.formatName)
    val diag = diagnosticsService.analyzeProject(project.rootPath, format, project.packageId)
    val updated =
      project.copy(
        fileCount = stats.first,
        totalSizeBytes = stats.second,
        errorCount = diag.count { it.severity == DiagnosticSeverity.ERROR },
        warningCount = diag.count { it.severity == DiagnosticSeverity.WARNING },
        updatedAt = System.currentTimeMillis(),
      )
    projectDao.updateProject(updated)
    return updated
  }

  suspend fun listFiles(rootPath: String): List<ProjectFileNode> =
    fileService.listFileTree(rootPath)

  suspend fun readFile(rootPath: String, relPath: String): String =
    fileService.readFileText(rootPath, relPath)

  suspend fun writeFile(project: ProjectEntity, relPath: String, content: String): Boolean {
    val ok = fileService.writeFileText(project.rootPath, relPath, content)
    if (ok) refreshProjectStats(project)
    return ok
  }

  suspend fun createFileOrFolder(
    project: ProjectEntity,
    relPath: String,
    isDirectory: Boolean,
    initialContent: String = "",
  ): Boolean {
    val ok = fileService.createFileOrFolder(project.rootPath, relPath, isDirectory, initialContent)
    if (ok) refreshProjectStats(project)
    return ok
  }

  suspend fun deleteFile(project: ProjectEntity, relPath: String): Boolean {
    val ok = fileService.deleteRelativePath(project.rootPath, relPath)
    if (ok) refreshProjectStats(project)
    return ok
  }

  suspend fun searchProject(rootPath: String, query: String): List<SearchHit> =
    fileService.searchInProject(rootPath, query)

  suspend fun runDiagnostics(project: ProjectEntity): List<DiagnosticIssue> {
    val format = ProjectFormat.fromName(project.formatName)
    val issues = diagnosticsService.analyzeProject(project.rootPath, format, project.packageId)
    projectDao.updateProject(
      project.copy(
        errorCount = issues.count { it.severity == DiagnosticSeverity.ERROR },
        warningCount = issues.count { it.severity == DiagnosticSeverity.WARNING },
      )
    )
    return issues
  }

  fun listEngines(settings: StudioSettings): List<EngineAdapterInfo> =
    engineRegistry.listEngines(settings)

  suspend fun testRemoteBuildServer(url: String, token: String): Result<String> =
    engineRegistry.testRemoteEndpoint(url, token)

  suspend fun startBuild(
    project: ProjectEntity,
    variant: BuildVariant,
    outputType: BuildOutputType,
  ): String {
    val settings = settingsFlow.first()
    return buildOrchestrator.enqueueBuild(project, variant, outputType, settings)
  }

  fun cancelBuild(buildId: String) = buildOrchestrator.cancelBuild(buildId)

  fun dismissCompletedJob(buildId: String) = buildOrchestrator.dismissCompletedJob(buildId)

  suspend fun clearBuildHistory() = buildRecordDao.clearBuildHistory()

  suspend fun applyMarketplaceItemToProject(
    project: ProjectEntity,
    item: MarketplaceItem,
  ): Int {
    var written = 0
    item.files.forEach { (relPath, content) ->
      if (fileService.writeFileText(project.rootPath, relPath, content)) {
        written++
      }
    }
    if (written > 0) refreshProjectStats(project)
    return written
  }

  suspend fun saveCustomTemplate(
    title: String,
    category: TemplateCategory,
    description: String,
    targetFormat: ProjectFormat,
    tags: List<String>,
    files: Map<String, String>,
    designerNodes: List<UiNode>,
  ) {
    val entity =
      CustomTemplateEntity(
        id = "custom_${UUID.randomUUID().toString().take(8)}",
        title = title.trim(),
        categoryName = category.name,
        description = description.trim(),
        targetFormatName = targetFormat.name,
        tagsCsv = tags.joinToString(","),
        filesJson = BundledTemplates.serializeFilesMap(files),
        designerJson = BundledTemplates.serializeUiNodes(designerNodes),
        createdAt = System.currentTimeMillis(),
      )
    customTemplateDao.insertTemplate(entity)
  }

  suspend fun deleteCustomTemplate(id: String) {
    customTemplateDao.deleteTemplateById(id)
  }

  suspend fun computeStorageStats(projectCount: Int): StorageStats =
    fileService.computeStorageStats(projectCount)

  suspend fun clearArtifactsCache() = fileService.clearArtifactsCache()

  suspend fun backupWorkspace(destinationUri: Uri): Result<Long> =
    fileService.createWorkspaceBackup(destinationUri)

  suspend fun restoreWorkspace(sourceUri: Uri): Result<Int> {
    val res = fileService.restoreWorkspaceBackup(sourceUri)
    return res.map { list ->
      list.forEach { persistImportResult(it) }
      list.size
    }
  }

  suspend fun updateThemeMode(mode: StudioThemeMode) = settingsDataStore.updateThemeMode(mode)
  suspend fun updateAccent(accent: NeonAccent) = settingsDataStore.updateAccent(accent)
  suspend fun updateEditorFontSize(sizeSp: Int) = settingsDataStore.updateEditorFontSize(sizeSp)
  suspend fun updateAutosave(enabled: Boolean, intervalSec: Int? = null) =
    settingsDataStore.updateAutosave(enabled, intervalSec)
  suspend fun updateLineNumbers(show: Boolean) = settingsDataStore.updateLineNumbers(show)
  suspend fun updateWordWrap(wrap: Boolean) = settingsDataStore.updateWordWrap(wrap)
  suspend fun updateDefaultBuildVariant(variant: BuildVariant) =
    settingsDataStore.updateDefaultBuildVariant(variant)
  suspend fun updateSandboxWebPreviewJs(enabled: Boolean) =
    settingsDataStore.updateSandboxWebPreviewJs(enabled)
  suspend fun updateRemoteBuildConfig(url: String, token: String, aiaUrl: String) =
    settingsDataStore.updateRemoteBuildConfig(url, token, aiaUrl)
  suspend fun resetPreferences() = settingsDataStore.resetPreferences()
}
