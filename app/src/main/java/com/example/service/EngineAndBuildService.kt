package com.example.service

import com.example.data.local.BuildRecordDao
import com.example.data.local.BuildRecordEntity
import com.example.data.local.ProjectEntity
import com.example.domain.model.ActiveBuildJob
import com.example.domain.model.BuildOutputType
import com.example.domain.model.BuildStatus
import com.example.domain.model.BuildVariant
import com.example.domain.model.DiagnosticSeverity
import com.example.domain.model.EngineAdapterInfo
import com.example.domain.model.EngineCompatibility
import com.example.domain.model.EngineConnectionStatus
import com.example.domain.model.PlatformCategory
import com.example.domain.model.ProjectFormat
import com.example.domain.model.StudioSettings
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.UUID
import java.util.concurrent.TimeUnit
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import org.json.JSONArray
import org.json.JSONObject

interface BuildEngineAdapter {
  val id: String
  fun describe(settings: StudioSettings, remoteHealthMap: Map<String, Boolean>): EngineAdapterInfo
  fun supports(format: ProjectFormat, outputType: BuildOutputType): Boolean
  suspend fun executeBuild(
    project: ProjectEntity,
    variant: BuildVariant,
    outputType: BuildOutputType,
    settings: StudioSettings,
    onProgress: (Float, String, String) -> Unit,
  ): BuildOutcome
}

data class BuildOutcome(
  val status: BuildStatus,
  val artifactPath: String? = null,
  val artifactSizeBytes: Long = 0L,
  val errorCount: Int = 0,
  val warningCount: Int = 0,
  val summaryLog: String,
)

class WebBundleEngineAdapter(
  private val fileService: ProjectFileService,
  private val diagnosticsService: DiagnosticsService,
) : BuildEngineAdapter {
  override val id: String = "engine_web_bundle"

  override fun describe(settings: StudioSettings, remoteHealthMap: Map<String, Boolean>) =
    EngineAdapterInfo(
      id = id,
      name = "Web & PWA Packager",
      category = PlatformCategory.WEB,
      description =
        "On-device HTML/CSS/JS/PWA packager with static validation, SHA-256 asset manifest generation, and production ZIP bundling.",
      compatibility = EngineCompatibility.COMPATIBLE,
      connectionStatus = EngineConnectionStatus.LOCAL_READY,
      supportedFormats =
        listOf(ProjectFormat.WEB_STATIC, ProjectFormat.WEB_PWA, ProjectFormat.WEB_REACT),
      buildCapability = "Web Live Preview + Production Website Bundle (.zip) + PWA Package (.zip)",
      diagnosticsSummary = "Local asset verifier, JSON manifest linter, and JS/CSS syntax check active.",
      setupInstructions = "Built-in on-device engine. No external connection required.",
      canExecuteLocally = true,
      remoteEndpointSupported = false,
    )

  override fun supports(format: ProjectFormat, outputType: BuildOutputType): Boolean =
    format.category == PlatformCategory.WEB &&
      (outputType == BuildOutputType.WEB_BUNDLE ||
        outputType == BuildOutputType.PWA_PACKAGE ||
        outputType == BuildOutputType.SOURCE_ZIP)

  override suspend fun executeBuild(
    project: ProjectEntity,
    variant: BuildVariant,
    outputType: BuildOutputType,
    settings: StudioSettings,
    onProgress: (Float, String, String) -> Unit,
  ): BuildOutcome =
    withContext(Dispatchers.IO) {
      val root = File(project.rootPath)
      if (!root.exists()) {
        return@withContext BuildOutcome(
          status = BuildStatus.FAILED,
          errorCount = 1,
          summaryLog = "Project directory not found at ${project.rootPath}",
        )
      }

      onProgress(0.15f, "Validating web assets", "[WEB] Running static diagnostics on ${project.name}...")
      val issues =
        diagnosticsService.analyzeProject(
          project.rootPath,
          ProjectFormat.fromName(project.formatName),
          project.packageId,
        )
      val errors = issues.filter { it.severity == DiagnosticSeverity.ERROR }
      val warnings = issues.filter { it.severity == DiagnosticSeverity.WARNING }

      errors.forEach { err ->
        onProgress(0.25f, "Validation error", "[ERROR] ${err.filePath}:${err.lineNumber} - ${err.message}")
      }
      if (errors.isNotEmpty()) {
        return@withContext BuildOutcome(
          status = BuildStatus.FAILED,
          errorCount = errors.size,
          warningCount = warnings.size,
          summaryLog =
            "Build aborted with ${errors.size} validation error(s). Inspect Testing Lab for line details.",
        )
      }

      onProgress(0.45f, "Hashing & bundling resources", "[WEB] Collecting source files for ${variant.label} bundle...")
      val files = root.walkTopDown().filter { it.isFile }.toList()
      val manifestEntries = JSONArray()
      val md = MessageDigest.getInstance("SHA-256")

      val artifactName =
        "${project.folderName}_${variant.name.lowercase()}_${outputType.name.lowercase()}.zip"
      val artifactFile = File(fileService.artifactsRoot, artifactName)

      ZipOutputStream(BufferedOutputStream(FileOutputStream(artifactFile))).use { zos ->
        val buffer = ByteArray(8192)
        files.forEachIndexed { idx, file ->
          kotlin.coroutines.coroutineContext.ensureActive()
          val rel = file.relativeTo(root).path.replace('\\', '/')
          val rawBytes = file.readBytes()
          val digest = md.digest(rawBytes).joinToString("") { "%02x".format(it) }
          manifestEntries.put(
            JSONObject()
              .put("path", rel)
              .put("bytes", rawBytes.size)
              .put("sha256", digest)
          )

          zos.putNextEntry(ZipEntry(rel))
          if (variant == BuildVariant.RELEASE && (rel.endsWith(".html") || rel.endsWith(".css"))) {
            // Safe whitespace/comment trim in release web bundle
            val compacted =
              String(rawBytes)
                .lines()
                .map { it.trimEnd() }
                .filter { it.isNotBlank() }
                .joinToString("\n")
                .toByteArray()
            zos.write(compacted)
          } else {
            FileInputStream(file).use { fis ->
              var len: Int
              while (fis.read(buffer).also { len = it } != -1) {
                zos.write(buffer, 0, len)
              }
            }
          }
          zos.closeEntry()

          val pct = 0.45f + 0.45f * ((idx + 1).toFloat() / files.size.coerceAtLeast(1))
          onProgress(pct, "Packaged $rel", "[PACK] $rel (${rawBytes.size} B)")
        }

        val buildManifest =
          JSONObject()
            .put("studio", "APPFORGE X")
            .put("project", project.name)
            .put("variant", variant.name)
            .put("outputType", outputType.name)
            .put("generatedAt", System.currentTimeMillis())
            .put("files", manifestEntries)
            .toString(2)
        zos.putNextEntry(ZipEntry("appforge-build-manifest.json"))
        zos.write(buildManifest.toByteArray())
        zos.closeEntry()
      }

      onProgress(1.0f, "Bundle ready", "[DONE] Created ${artifactFile.name} (${artifactFile.length()} bytes)")
      BuildOutcome(
        status = BuildStatus.SUCCESS,
        artifactPath = artifactFile.absolutePath,
        artifactSizeBytes = artifactFile.length(),
        errorCount = 0,
        warningCount = warnings.size,
        summaryLog =
          "Packaged ${files.size} files into ${artifactFile.name} (${artifactFile.length()} bytes).",
      )
    }
}

class RemoteAndroidGradleEngineAdapter(
  private val fileService: ProjectFileService,
  private val diagnosticsService: DiagnosticsService,
  private val httpClient: OkHttpClient,
) : BuildEngineAdapter {
  override val id: String = "engine_android_gradle"

  override fun describe(settings: StudioSettings, remoteHealthMap: Map<String, Boolean>): EngineAdapterInfo {
    val configured = settings.remoteBuildUrl.isNotBlank()
    val healthy = remoteHealthMap[id] == true
    val status =
      when {
        configured && healthy -> EngineConnectionStatus.REMOTE_CONFIGURED
        configured -> EngineConnectionStatus.REMOTE_CONFIGURED
        else -> EngineConnectionStatus.NOT_CONNECTED
      }
    return EngineAdapterInfo(
      id = id,
      name = "Native Android (Gradle / SDK / Kotlin / Java)",
      category = PlatformCategory.NATIVE_ANDROID,
      description =
        "Full Android SDK + Gradle + Kotlin/Java compilation engine for APK and AAB outputs via a connected Remote Build Server or CI Runner.",
      compatibility =
        if (configured) EngineCompatibility.COMPATIBLE else EngineCompatibility.EXTERNAL_REQUIRED,
      connectionStatus = status,
      supportedFormats =
        listOf(
          ProjectFormat.ANDROID_KOTLIN_GRADLE,
          ProjectFormat.ANDROID_JAVA_GRADLE,
          ProjectFormat.ANDROID_XML_LAYOUT,
          ProjectFormat.SKETCHWARE_PRO,
        ),
      buildCapability = "Signed/Unsigned APK & App Bundle (AAB) via Remote Gradle Runner",
      diagnosticsSummary =
        "On-device Manifest, Package ID, Resource XML, and Gradle script static diagnostics active.",
      setupInstructions =
        "Android devices cannot natively execute the desktop Android SDK/Gradle daemon in an unprivileged APK sandbox. Configure a Remote Cloud Build Server URL (POST /build multipart ZIP -> returns APK/AAB) in Engine Center or Settings, or export the project ZIP for Android Studio / GitHub Actions.",
      canExecuteLocally = false,
      remoteEndpointSupported = true,
    )
  }

  override fun supports(format: ProjectFormat, outputType: BuildOutputType): Boolean =
    format.category == PlatformCategory.NATIVE_ANDROID ||
      format == ProjectFormat.SKETCHWARE_PRO ||
      outputType == BuildOutputType.APK ||
      outputType == BuildOutputType.AAB

  override suspend fun executeBuild(
    project: ProjectEntity,
    variant: BuildVariant,
    outputType: BuildOutputType,
    settings: StudioSettings,
    onProgress: (Float, String, String) -> Unit,
  ): BuildOutcome =
    withContext(Dispatchers.IO) {
      onProgress(0.15f, "Running pre-flight checks", "[PREFLIGHT] Validating manifest, package ID, and Gradle config...")
      val issues =
        diagnosticsService.analyzeProject(
          project.rootPath,
          ProjectFormat.fromName(project.formatName),
          project.packageId,
        )
      val errors = issues.filter { it.severity == DiagnosticSeverity.ERROR }
      val warnings = issues.filter { it.severity == DiagnosticSeverity.WARNING }

      if (errors.isNotEmpty()) {
        errors.forEach {
          onProgress(0.25f, "Pre-flight failed", "[ERROR] ${it.filePath}:${it.lineNumber} ${it.message}")
        }
        return@withContext BuildOutcome(
          status = BuildStatus.FAILED,
          errorCount = errors.size,
          warningCount = warnings.size,
          summaryLog = "Pre-flight diagnostics failed (${errors.size} errors). Fix them in Testing Lab before compiling.",
        )
      }

      if (settings.remoteBuildUrl.isBlank()) {
        onProgress(
          1.0f,
          "Remote Gradle engine not connected",
          "[REQUIRED] No Remote Build Provider URL configured. Open Engines -> Native Android to connect your Gradle build server, or export project as ZIP.",
        )
        return@withContext BuildOutcome(
          status = BuildStatus.ENGINE_REQUIRED,
          warningCount = warnings.size,
          summaryLog =
            "Native Android ${outputType.label} compilation requires a connected Remote Gradle Build Server (not configured). Zero fake APKs generated.",
        )
      }

      // Real multipart HTTP upload to configured remote build server
      onProgress(0.35f, "Archiving project source", "[ZIP] Preparing project archive for remote build server...")
      val tempZip = File(fileService.artifactsRoot, "${project.folderName}_upload.zip")
      FileOutputStream(tempZip).use { os ->
        fileService.zipDirectoryToStream(File(project.rootPath), os)
      }

      onProgress(0.6f, "Uploading to remote builder", "[HTTP] POST ${settings.remoteBuildUrl.trimEnd('/')}/build")
      val multipart =
        MultipartBody.Builder()
          .setType(MultipartBody.FORM)
          .addFormDataPart("projectName", project.name)
          .addFormDataPart("variant", variant.name.lowercase())
          .addFormDataPart("outputType", outputType.name.lowercase())
          .addFormDataPart(
            "archive",
            tempZip.name,
            tempZip.asRequestBody("application/zip".toMediaType()),
          )
          .build()

      val reqBuilder = Request.Builder().url("${settings.remoteBuildUrl.trimEnd('/')}/build").post(multipart)
      if (settings.remoteBuildToken.isNotBlank()) {
        reqBuilder.header("Authorization", "Bearer ${settings.remoteBuildToken}")
      }

      val result =
        runCatching {
          httpClient.newCall(reqBuilder.build()).execute().use { resp ->
            if (!resp.isSuccessful) {
              val body = resp.body?.string()?.take(400) ?: ""
              return@runCatching BuildOutcome(
                status = BuildStatus.FAILED,
                errorCount = 1,
                warningCount = warnings.size,
                summaryLog = "Remote build server returned HTTP ${resp.code}: $body",
              )
            }
            val outExt = outputType.extension
            val artifact =
              File(
                fileService.artifactsRoot,
                "${project.folderName}_${variant.name.lowercase()}.$outExt",
              )
            resp.body?.byteStream()?.use { input ->
              FileOutputStream(artifact).use { output -> input.copyTo(output) }
            }
            BuildOutcome(
              status = BuildStatus.SUCCESS,
              artifactPath = artifact.absolutePath,
              artifactSizeBytes = artifact.length(),
              warningCount = warnings.size,
              summaryLog = "Remote build succeeded: ${artifact.name} (${artifact.length()} bytes).",
            )
          }
        }

      tempZip.delete()
      result.getOrElse { ex ->
        BuildOutcome(
          status = BuildStatus.FAILED,
          errorCount = 1,
          warningCount = warnings.size,
          summaryLog = "Remote build connection failed: ${ex.message}",
        )
      }
    }
}

class VisualAiaEngineAdapter(
  private val fileService: ProjectFileService,
  private val diagnosticsService: DiagnosticsService,
  private val httpClient: OkHttpClient,
) : BuildEngineAdapter {
  override val id: String = "engine_visual_aia"

  override fun describe(settings: StudioSettings, remoteHealthMap: Map<String, Boolean>): EngineAdapterInfo {
    val hasRemote = settings.remoteAiaBuildUrl.isNotBlank()
    return EngineAdapterInfo(
      id = id,
      name = "Visual Studio Engine (AIA / Kodular / Sketchware)",
      category = PlatformCategory.VISUAL_DEV,
      description =
        "Validates and packages MIT App Inventor (.aia) and Kodular archives locally; connects to an external App Inventor BuildServer for APK output.",
      compatibility =
        if (hasRemote) EngineCompatibility.COMPATIBLE else EngineCompatibility.LIMITED,
      connectionStatus =
        if (hasRemote) EngineConnectionStatus.REMOTE_CONFIGURED else EngineConnectionStatus.LOCAL_READY,
      supportedFormats =
        listOf(
          ProjectFormat.MIT_APP_INVENTOR_AIA,
          ProjectFormat.KODULAR_PROJECT,
          ProjectFormat.SKETCHWARE_PRO,
        ),
      buildCapability = "Local .aia Package Export (Ready) • APK via Remote BuildServer",
      diagnosticsSummary = "Validates project.properties, Screen .scm JSON schemas, and Blockly XML.",
      setupInstructions =
        "Export validated .aia archives locally at any time. For direct APK generation, enter your self-hosted MIT App Inventor BuildServer URL in Engines or Settings.",
      canExecuteLocally = true,
      remoteEndpointSupported = true,
    )
  }

  override fun supports(format: ProjectFormat, outputType: BuildOutputType): Boolean =
    format.category == PlatformCategory.VISUAL_DEV

  override suspend fun executeBuild(
    project: ProjectEntity,
    variant: BuildVariant,
    outputType: BuildOutputType,
    settings: StudioSettings,
    onProgress: (Float, String, String) -> Unit,
  ): BuildOutcome =
    withContext(Dispatchers.IO) {
      val format = ProjectFormat.fromName(project.formatName)
      onProgress(0.2f, "Validating visual project", "[AIA] Inspecting screens and block definitions...")
      val issues = diagnosticsService.analyzeProject(project.rootPath, format, project.packageId)
      val errors = issues.filter { it.severity == DiagnosticSeverity.ERROR }
      if (errors.isNotEmpty()) {
        return@withContext BuildOutcome(
          status = BuildStatus.FAILED,
          errorCount = errors.size,
          summaryLog = "Visual project validation failed with ${errors.size} error(s).",
        )
      }

      if (outputType == BuildOutputType.APK || outputType == BuildOutputType.AAB) {
        if (settings.remoteAiaBuildUrl.isBlank()) {
          return@withContext BuildOutcome(
            status = BuildStatus.ENGINE_REQUIRED,
            summaryLog =
              "Compiling .aia to ${outputType.label} requires an external App Inventor BuildServer URL. Choose '.aia Archive' output for local packaging.",
          )
        }
        val tempAia = File(fileService.artifactsRoot, "${project.folderName}_build.aia")
        FileOutputStream(tempAia).use { os ->
          fileService.zipDirectoryToStream(File(project.rootPath), os)
        }
        onProgress(0.6f, "Submitting .aia to BuildServer", "[HTTP] POST ${settings.remoteAiaBuildUrl}")
        val body =
          MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("aia", tempAia.name, tempAia.asRequestBody("application/zip".toMediaType()))
            .build()
        val req = Request.Builder().url(settings.remoteAiaBuildUrl).post(body).build()
        val out =
          runCatching {
            httpClient.newCall(req).execute().use { resp ->
              if (!resp.isSuccessful) {
                BuildOutcome(
                  status = BuildStatus.FAILED,
                  errorCount = 1,
                  summaryLog = "BuildServer error HTTP ${resp.code}",
                )
              } else {
                val apkFile = File(fileService.artifactsRoot, "${project.folderName}.apk")
                resp.body?.byteStream()?.use { input ->
                  FileOutputStream(apkFile).use { output -> input.copyTo(output) }
                }
                BuildOutcome(
                  status = BuildStatus.SUCCESS,
                  artifactPath = apkFile.absolutePath,
                  artifactSizeBytes = apkFile.length(),
                  summaryLog = "BuildServer produced ${apkFile.name}.",
                )
              }
            }
          }
        tempAia.delete()
        return@withContext out.getOrElse {
          BuildOutcome(
            status = BuildStatus.FAILED,
            errorCount = 1,
            summaryLog = "BuildServer request failed: ${it.message}",
          )
        }
      }

      onProgress(0.75f, "Packaging .aia archive", "[PACK] Writing validated ${project.name}.aia...")
      val outFile = File(fileService.artifactsRoot, "${project.folderName}.aia")
      FileOutputStream(outFile).use { os ->
        fileService.zipDirectoryToStream(File(project.rootPath), os)
      }
      onProgress(1.0f, "AIA ready", "[DONE] Exported ${outFile.name} (${outFile.length()} bytes)")
      BuildOutcome(
        status = BuildStatus.SUCCESS,
        artifactPath = outFile.absolutePath,
        artifactSizeBytes = outFile.length(),
        summaryLog = "Packaged validated visual archive ${outFile.name}.",
      )
    }
}

class ExpansionToolchainAdapter(private val fileService: ProjectFileService) : BuildEngineAdapter {
  override val id: String = "engine_expansion_sdk"

  override fun describe(settings: StudioSettings, remoteHealthMap: Map<String, Boolean>) =
    EngineAdapterInfo(
      id = id,
      name = "Flutter & Desktop Toolchain",
      category = PlatformCategory.EXPANSION,
      description =
        "Adapter boundary for Flutter (Dart SDK) and Kotlin Multiplatform Desktop projects. Supports local editing, YAML/Dart syntax checks, and ZIP export.",
      compatibility = EngineCompatibility.EXTERNAL_REQUIRED,
      connectionStatus = EngineConnectionStatus.NOT_CONNECTED,
      supportedFormats =
        listOf(ProjectFormat.FLUTTER_DART, ProjectFormat.DESKTOP_KMP, ProjectFormat.GENERIC_SOURCE),
      buildCapability = "Source Archive (.zip) locally • Native Binary via Remote SDK",
      diagnosticsSummary = "YAML pubspec validation and Dart/Kotlin brace analysis active.",
      setupInstructions =
        "Flutter and JVM Desktop toolchains require a desktop/CI runner. Export your workspace as ZIP or connect a custom remote build runner.",
      canExecuteLocally = false,
      remoteEndpointSupported = true,
    )

  override fun supports(format: ProjectFormat, outputType: BuildOutputType): Boolean =
    format.category == PlatformCategory.EXPANSION

  override suspend fun executeBuild(
    project: ProjectEntity,
    variant: BuildVariant,
    outputType: BuildOutputType,
    settings: StudioSettings,
    onProgress: (Float, String, String) -> Unit,
  ): BuildOutcome =
    withContext(Dispatchers.IO) {
      if (outputType == BuildOutputType.SOURCE_ZIP) {
        val outFile = File(fileService.artifactsRoot, "${project.folderName}_source.zip")
        FileOutputStream(outFile).use { os ->
          fileService.zipDirectoryToStream(File(project.rootPath), os)
        }
        onProgress(1.0f, "Source archive packaged", "[DONE] ${outFile.name}")
        return@withContext BuildOutcome(
          status = BuildStatus.SUCCESS,
          artifactPath = outFile.absolutePath,
          artifactSizeBytes = outFile.length(),
          summaryLog = "Packaged source archive ${outFile.name}.",
        )
      }
      BuildOutcome(
        status = BuildStatus.ENGINE_REQUIRED,
        summaryLog =
          "External Flutter/Desktop SDK is not connected on this phone. Select 'Source Archive (.zip)' or configure a remote runner.",
      )
    }
}

class EngineRegistry(
  fileService: ProjectFileService,
  diagnosticsService: DiagnosticsService,
) {
  private val httpClient =
    OkHttpClient.Builder()
      .connectTimeout(8, TimeUnit.SECONDS)
      .readTimeout(30, TimeUnit.SECONDS)
      .build()

  val adapters: List<BuildEngineAdapter> =
    listOf(
      WebBundleEngineAdapter(fileService, diagnosticsService),
      RemoteAndroidGradleEngineAdapter(fileService, diagnosticsService, httpClient),
      VisualAiaEngineAdapter(fileService, diagnosticsService, httpClient),
      ExpansionToolchainAdapter(fileService),
    )

  private val _remoteHealth = MutableStateFlow<Map<String, Boolean>>(emptyMap())

  fun listEngines(settings: StudioSettings): List<EngineAdapterInfo> =
    adapters.map { it.describe(settings, _remoteHealth.value) }

  fun resolveAdapter(format: ProjectFormat, outputType: BuildOutputType): BuildEngineAdapter =
    adapters.firstOrNull { it.supports(format, outputType) } ?: adapters.last()

  suspend fun testRemoteEndpoint(url: String, token: String): Result<String> =
    withContext(Dispatchers.IO) {
      runCatching {
        require(url.startsWith("http://") || url.startsWith("https://")) {
          "URL must start with http:// or https://"
        }
        val healthUrl = "${url.trimEnd('/')}/health"
        val reqBuilder = Request.Builder().url(healthUrl).get()
        if (token.isNotBlank()) reqBuilder.header("Authorization", "Bearer $token")
        httpClient.newCall(reqBuilder.build()).execute().use { resp ->
          val ok = resp.isSuccessful
          _remoteHealth.update { it + ("engine_android_gradle" to ok) }
          if (ok) "Connected (HTTP ${resp.code})"
          else error("Endpoint responded with HTTP ${resp.code}")
        }
      }
    }
}

class BuildOrchestrator(
  private val engineRegistry: EngineRegistry,
  private val buildRecordDao: BuildRecordDao,
  private val scope: CoroutineScope,
) {
  private val _activeJobs = MutableStateFlow<List<ActiveBuildJob>>(emptyList())
  val activeJobs: StateFlow<List<ActiveBuildJob>> = _activeJobs.asStateFlow()

  private val runningCoroutines = mutableMapOf<String, Job>()

  fun enqueueBuild(
    project: ProjectEntity,
    variant: BuildVariant,
    outputType: BuildOutputType,
    settings: StudioSettings,
  ): String {
    val buildId = UUID.randomUUID().toString()
    val format = ProjectFormat.fromName(project.formatName)
    val adapter = engineRegistry.resolveAdapter(format, outputType)
    val info = adapter.describe(settings, emptyMap())

    val initialJob =
      ActiveBuildJob(
        buildId = buildId,
        projectId = project.id,
        projectName = project.name,
        engineName = info.name,
        variant = variant,
        outputType = outputType,
        status = BuildStatus.QUEUED,
        progress = 0.05f,
        currentStep = "Queued for ${info.name}",
        logs = listOf("[QUEUE] Scheduled ${project.name} (${variant.label} / ${outputType.label})"),
        startedAt = System.currentTimeMillis(),
      )
    _activeJobs.update { listOf(initialJob) + it }

    val coroutineJob =
      scope.launch(Dispatchers.IO) {
        val started = System.currentTimeMillis()
        try {
          updateJob(buildId) {
            it.copy(
              status = BuildStatus.RUNNING,
              progress = 0.1f,
              currentStep = "Initializing ${info.name}",
            )
          }
          delay(120)
          val outcome =
            adapter.executeBuild(project, variant, outputType, settings) { progress, step, logLine ->
              updateJob(buildId) { job ->
                job.copy(
                  progress = progress.coerceIn(0f, 1f),
                  currentStep = step,
                  logs = (job.logs + logLine).takeLast(120),
                )
              }
            }
          val duration = System.currentTimeMillis() - started
          updateJob(buildId) { job ->
            job.copy(
              status = outcome.status,
              progress = 1f,
              currentStep = outcome.summaryLog,
              logs = (job.logs + "[RESULT] ${outcome.summaryLog}").takeLast(120),
            )
          }
          val finalLogs =
            (_activeJobs.value.firstOrNull { it.buildId == buildId }?.logs ?: emptyList())
              .joinToString("\n")
          buildRecordDao.insertBuildRecord(
            BuildRecordEntity(
              id = buildId,
              projectId = project.id,
              projectName = project.name,
              engineId = adapter.id,
              engineName = info.name,
              variantName = variant.name,
              outputTypeName = outputType.name,
              statusName = outcome.status.name,
              durationMs = duration,
              artifactPath = outcome.artifactPath,
              artifactSizeBytes = outcome.artifactSizeBytes,
              errorCount = outcome.errorCount,
              warningCount = outcome.warningCount,
              logText = finalLogs,
              timestamp = System.currentTimeMillis(),
            )
          )
        } catch (_: CancellationException) {
          val duration = System.currentTimeMillis() - started
          updateJob(buildId) {
            it.copy(
              status = BuildStatus.CANCELLED,
              currentStep = "Build cancelled by user",
              logs = it.logs + "[CANCELLED] Stopped by developer.",
            )
          }
          val finalLogs =
            (_activeJobs.value.firstOrNull { it.buildId == buildId }?.logs ?: emptyList())
              .joinToString("\n")
          buildRecordDao.insertBuildRecord(
            BuildRecordEntity(
              id = buildId,
              projectId = project.id,
              projectName = project.name,
              engineId = adapter.id,
              engineName = info.name,
              variantName = variant.name,
              outputTypeName = outputType.name,
              statusName = BuildStatus.CANCELLED.name,
              durationMs = duration,
              logText = finalLogs,
              timestamp = System.currentTimeMillis(),
            )
          )
        } finally {
          runningCoroutines.remove(buildId)
        }
      }
    runningCoroutines[buildId] = coroutineJob
    return buildId
  }

  fun cancelBuild(buildId: String) {
    runningCoroutines[buildId]?.cancel()
  }

  fun dismissCompletedJob(buildId: String) {
    _activeJobs.update { list -> list.filterNot { it.buildId == buildId } }
  }

  private fun updateJob(buildId: String, transform: (ActiveBuildJob) -> ActiveBuildJob) {
    _activeJobs.update { list ->
      list.map { if (it.buildId == buildId) transform(it) else it }
    }
  }
}
