package com.example.service

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import com.example.domain.model.CodeLanguage
import com.example.domain.model.ProjectFileNode
import com.example.domain.model.ProjectFormat
import com.example.domain.model.SearchHit
import com.example.domain.model.StorageStats
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ImportResult(
  val projectId: String,
  val projectName: String,
  val folderName: String,
  val rootPath: String,
  val detectedFormat: ProjectFormat,
  val detectedPackageId: String,
  val fileCount: Int,
  val totalBytes: Long,
  val warnings: List<String>,
)

class ProjectFileService(private val context: Context) {

  val projectsRoot: File
    get() = File(context.filesDir, "projects").apply { mkdirs() }

  val originalsRoot: File
    get() = File(context.filesDir, "originals").apply { mkdirs() }

  val artifactsRoot: File
    get() = File(context.filesDir, "artifacts").apply { mkdirs() }

  val backupsRoot: File
    get() = File(context.filesDir, "backups").apply { mkdirs() }

  suspend fun createProjectFromTemplate(
    name: String,
    format: ProjectFormat,
    packageId: String,
  ): ImportResult =
    withContext(Dispatchers.IO) {
      val id = UUID.randomUUID().toString()
      val safeFolder = sanitizeFolderName(name, id)
      val projectDir = File(projectsRoot, safeFolder).apply { mkdirs() }
      val files = BundledTemplates.starterFilesForFormat(format, name, packageId)
      files.forEach { (relPath, content) ->
        val outFile = safeResolve(projectDir, relPath)
        outFile.parentFile?.mkdirs()
        outFile.writeText(content)
      }
      val stats = computeFolderStats(projectDir)
      ImportResult(
        projectId = id,
        projectName = name.trim(),
        folderName = safeFolder,
        rootPath = projectDir.absolutePath,
        detectedFormat = format,
        detectedPackageId = packageId.ifBlank { "com.appforge.sample" },
        fileCount = stats.first,
        totalBytes = stats.second,
        warnings = emptyList(),
      )
    }

  suspend fun importFromDocumentUri(uri: Uri): Result<ImportResult> =
    withContext(Dispatchers.IO) {
      runCatching {
        val displayName = resolveDisplayName(uri) ?: "imported_project"
        val lower = displayName.lowercase()
        val id = UUID.randomUUID().toString()
        val baseName = displayName.substringBeforeLast('.').ifBlank { "ImportedApp" }
        val safeFolder = sanitizeFolderName(baseName, id)
        val projectDir = File(projectsRoot, safeFolder).apply { mkdirs() }
        val warnings = mutableListOf<String>()

        if (lower.endsWith(".zip") || lower.endsWith(".aia")) {
          // Preserve original archive verbatim for "Export Original"
          val origArchive = File(originalsRoot, "${id}_${sanitizeFileName(displayName)}")
          context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(origArchive).use { output -> input.copyTo(output) }
          } ?: error("Unable to open selected archive stream.")

          FileInputStream(origArchive).use { fis ->
            val extractWarnings = extractZipSafely(fis, projectDir)
            warnings.addAll(extractWarnings)
          }
          flattenSingleTopFolderIfNeeded(projectDir)
        } else {
          // Single source code file import
          val safeFileName = sanitizeFileName(displayName)
          val targetFile = safeResolve(projectDir, safeFileName)
          context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(targetFile).use { output -> input.copyTo(output) }
          } ?: error("Unable to read selected file.")
        }

        val stats = computeFolderStats(projectDir)
        if (stats.first == 0) {
          projectDir.deleteRecursively()
          error("Archive contained no valid extractable files.")
        }

        val detectedFormat = detectProjectFormat(projectDir, displayName)
        val detectedPkg = detectPackageId(projectDir) ?: "com.appforge.imported"

        ImportResult(
          projectId = id,
          projectName = baseName,
          folderName = safeFolder,
          rootPath = projectDir.absolutePath,
          detectedFormat = detectedFormat,
          detectedPackageId = detectedPkg,
          fileCount = stats.first,
          totalBytes = stats.second,
          warnings = warnings,
        )
      }
    }

  suspend fun importFromDocumentTree(treeUri: Uri): Result<ImportResult> =
    withContext(Dispatchers.IO) {
      runCatching {
        val docId = DocumentsContract.getTreeDocumentId(treeUri)
        val folderTitle =
          docId.substringAfterLast('/').substringAfterLast(':').ifBlank { "ImportedFolder" }
        val id = UUID.randomUUID().toString()
        val safeFolder = sanitizeFolderName(folderTitle, id)
        val projectDir = File(projectsRoot, safeFolder).apply { mkdirs() }
        val warnings = mutableListOf<String>()
        var importedFiles = 0

        fun copyTreeNode(parentDocId: String, currentTargetDir: File, depth: Int) {
          if (depth > 16 || importedFiles > 2500) {
            warnings.add("Directory depth or file count cap reached at $depth")
            return
          }
          val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
          val projection =
            arrayOf(
              DocumentsContract.Document.COLUMN_DOCUMENT_ID,
              DocumentsContract.Document.COLUMN_DISPLAY_NAME,
              DocumentsContract.Document.COLUMN_MIME_TYPE,
            )
          context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
            while (cursor.moveToNext()) {
              val childDocId = cursor.getString(idIdx)
              val childName = cursor.getString(nameIdx) ?: continue
              val mime = cursor.getString(mimeIdx) ?: ""
              if (childName == ".git" || childName == "build" || childName == ".gradle") continue
              if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                val subDir = safeResolve(currentTargetDir, childName).apply { mkdirs() }
                copyTreeNode(childDocId, subDir, depth + 1)
              } else {
                val childUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childDocId)
                val dest = safeResolve(currentTargetDir, childName)
                dest.parentFile?.mkdirs()
                context.contentResolver.openInputStream(childUri)?.use { input ->
                  FileOutputStream(dest).use { out -> input.copyTo(out) }
                  importedFiles++
                }
              }
            }
          }
        }

        copyTreeNode(docId, projectDir, 0)
        val stats = computeFolderStats(projectDir)
        if (stats.first == 0) {
          projectDir.deleteRecursively()
          error("Selected folder contains no readable source files.")
        }
        val detectedFormat = detectProjectFormat(projectDir, folderTitle)
        val detectedPkg = detectPackageId(projectDir) ?: "com.appforge.imported"
        ImportResult(
          projectId = id,
          projectName = folderTitle,
          folderName = safeFolder,
          rootPath = projectDir.absolutePath,
          detectedFormat = detectedFormat,
          detectedPackageId = detectedPkg,
          fileCount = stats.first,
          totalBytes = stats.second,
          warnings = warnings,
        )
      }
    }

  private fun extractZipSafely(inputStream: InputStream, destDir: File): List<String> {
    val warnings = mutableListOf<String>()
    val canonicalDest = destDir.canonicalPath
    var entryCount = 0
    var totalUncompressed = 0L
    val maxEntries = 3000
    val maxTotalBytes = 80L * 1024L * 1024L

    ZipInputStream(BufferedInputStream(inputStream)).use { zis ->
      var entry: ZipEntry? = zis.nextEntry
      val buffer = ByteArray(8192)
      while (entry != null) {
        val rawName = entry.name.replace('\\', '/')
        if (rawName.contains("..") || rawName.startsWith("/")) {
          warnings.add("Blocked unsafe path traversal entry: $rawName")
          zis.closeEntry()
          entry = zis.nextEntry
          continue
        }
        val outFile = File(destDir, rawName)
        val canonicalOut = outFile.canonicalPath
        if (
          canonicalOut != canonicalDest && !canonicalOut.startsWith("$canonicalDest${File.separator}")
        ) {
          warnings.add("Blocked escaped zip path: $rawName")
          zis.closeEntry()
          entry = zis.nextEntry
          continue
        }
        if (entry.isDirectory) {
          outFile.mkdirs()
        } else {
          entryCount++
          if (entryCount > maxEntries) {
            warnings.add("Stopped extraction at safety limit ($maxEntries files).")
            break
          }
          outFile.parentFile?.mkdirs()
          FileOutputStream(outFile).use { fos ->
            BufferedOutputStream(fos).use { bos ->
              var len: Int
              while (zis.read(buffer).also { len = it } != -1) {
                totalUncompressed += len
                if (totalUncompressed > maxTotalBytes) {
                  warnings.add("Aborted extraction: uncompressed size limit exceeded.")
                  return warnings
                }
                bos.write(buffer, 0, len)
              }
            }
          }
        }
        zis.closeEntry()
        entry = zis.nextEntry
      }
    }
    return warnings
  }

  private fun flattenSingleTopFolderIfNeeded(projectDir: File) {
    val children = projectDir.listFiles()?.filter { it.name != "__MACOSX" } ?: return
    if (children.size == 1 && children[0].isDirectory) {
      val nested = children[0]
      val nestedFiles = nested.listFiles() ?: return
      nestedFiles.forEach { child ->
        val dest = File(projectDir, child.name)
        if (!dest.exists()) {
          child.renameTo(dest)
        }
      }
      nested.deleteRecursively()
    }
  }

  fun detectProjectFormat(projectDir: File, hintName: String = ""): ProjectFormat {
    val allPaths =
      projectDir
        .walkTopDown()
        .filter { it.isFile }
        .map { it.relativeTo(projectDir).path.replace('\\', '/') }
        .toList()
    val lowerPaths = allPaths.map { it.lowercase() }

    if (
      lowerPaths.any { it.endsWith("youngandroidproject/project.properties") } ||
        lowerPaths.any { it.endsWith(".scm") }
    ) {
      val propsText =
        allPaths
          .firstOrNull { it.lowercase().endsWith("project.properties") }
          ?.let { File(projectDir, it).readText() } ?: ""
      val scmText =
        allPaths
          .firstOrNull { it.lowercase().endsWith(".scm") }
          ?.let { File(projectDir, it).readText() } ?: ""
      if (
        propsText.contains("kodular", ignoreCase = true) ||
          scmText.contains("Kodular", ignoreCase = true) ||
          hintName.contains("kodular", ignoreCase = true)
      ) {
        return ProjectFormat.KODULAR_PROJECT
      }
      return ProjectFormat.MIT_APP_INVENTOR_AIA
    }

    if (
      lowerPaths.any { it.contains("sketchware") || it.endsWith("sketchware/project.json") } ||
        hintName.contains("sketchware", ignoreCase = true)
    ) {
      return ProjectFormat.SKETCHWARE_PRO
    }

    if (lowerPaths.any { it == "pubspec.yaml" || it.endsWith("/pubspec.yaml") }) {
      return ProjectFormat.FLUTTER_DART
    }

    val hasGradle =
      lowerPaths.any {
        it.endsWith("build.gradle.kts") || it.endsWith("build.gradle") || it.endsWith("settings.gradle.kts")
      }
    val hasManifest = lowerPaths.any { it.endsWith("androidmanifest.xml") }
    if (hasGradle && hasManifest) {
      val hasKt = lowerPaths.any { it.endsWith(".kt") }
      return if (hasKt) ProjectFormat.ANDROID_KOTLIN_GRADLE else ProjectFormat.ANDROID_JAVA_GRADLE
    }
    if (hasManifest || lowerPaths.any { it.contains("res/layout/") && it.endsWith(".xml") }) {
      return ProjectFormat.ANDROID_XML_LAYOUT
    }

    val pkgJsonPath = allPaths.firstOrNull { it.equals("package.json", ignoreCase = true) }
    if (pkgJsonPath != null) {
      val pkgText = File(projectDir, pkgJsonPath).readText()
      if (pkgText.contains("\"react\"", ignoreCase = true)) {
        return ProjectFormat.WEB_REACT
      }
    }

    val hasIndexHtml = lowerPaths.any { it == "index.html" || it.endsWith("/index.html") }
    val hasManifestJson = lowerPaths.any { it == "manifest.json" || it == "manifest.webmanifest" }
    val hasSw = lowerPaths.any { it.endsWith("sw.js") || it.endsWith("service-worker.js") }
    if (hasIndexHtml && (hasManifestJson || hasSw)) {
      return ProjectFormat.WEB_PWA
    }
    if (hasIndexHtml || lowerPaths.any { it.endsWith(".html") }) {
      return ProjectFormat.WEB_STATIC
    }

    if (hasGradle && lowerPaths.any { it.endsWith(".kt") }) {
      return ProjectFormat.DESKTOP_KMP
    }

    return ProjectFormat.GENERIC_SOURCE
  }

  fun detectPackageId(projectDir: File): String? {
    val files = projectDir.walkTopDown().filter { it.isFile }.take(120).toList()
    // 1. Check build.gradle(.kts)
    files
      .firstOrNull { it.name == "build.gradle.kts" || it.name == "build.gradle" }
      ?.let { gradle ->
        val txt = gradle.readText()
        Regex("""applicationId\s*[= ]\s*["']([a-zA-Z0-9_.]+)["']""")
          .find(txt)
          ?.groupValues
          ?.getOrNull(1)
          ?.let {
            return it
          }
        Regex("""namespace\s*[= ]\s*["']([a-zA-Z0-9_.]+)["']""")
          .find(txt)
          ?.groupValues
          ?.getOrNull(1)
          ?.let {
            return it
          }
      }
    // 2. Check AndroidManifest.xml
    files
      .firstOrNull { it.name.equals("AndroidManifest.xml", ignoreCase = true) }
      ?.let { manifest ->
        Regex("""package\s*=\s*["']([a-zA-Z0-9_.]+)["']""")
          .find(manifest.readText())
          ?.groupValues
          ?.getOrNull(1)
          ?.let {
            return it
          }
      }
    // 3. Check App Inventor project.properties
    files
      .firstOrNull { it.name == "project.properties" }
      ?.let { props ->
        Regex("""main=([a-zA-Z0-9_.]+)\.Screen1""")
          .find(props.readText())
          ?.groupValues
          ?.getOrNull(1)
          ?.let {
            return it
          }
      }
    return null
  }

  suspend fun listFileTree(rootPath: String): List<ProjectFileNode> =
    withContext(Dispatchers.IO) {
      val root = File(rootPath)
      if (!root.exists()) return@withContext emptyList()
      val nodes = mutableListOf<ProjectFileNode>()

      fun walk(dir: File, depth: Int) {
        val children =
          dir.listFiles()?.sortedWith(compareBy<File> { !it.isDirectory }.thenBy { it.name.lowercase() })
            ?: return
        for (child in children) {
          val rel = child.relativeTo(root).path.replace('\\', '/')
          nodes.add(
            ProjectFileNode(
              relativePath = rel,
              name = child.name,
              isDirectory = child.isDirectory,
              sizeBytes = if (child.isFile) child.length() else 0L,
              language =
                if (child.isDirectory) CodeLanguage.PLAINTEXT
                else CodeLanguage.fromFileName(child.name),
              lastModified = child.lastModified(),
              depth = depth,
            )
          )
          if (child.isDirectory) {
            walk(child, depth + 1)
          }
        }
      }

      walk(root, 0)
      nodes
    }

  suspend fun readFileText(rootPath: String, relativePath: String): String =
    withContext(Dispatchers.IO) {
      val root = File(rootPath)
      val target = safeResolve(root, relativePath)
      if (!target.exists() || !target.isFile) return@withContext ""
      if (target.length() > 2 * 1024 * 1024) {
        return@withContext "// File exceeds 2 MB preview limit (${target.length()} bytes)"
      }
      target.readText()
    }

  suspend fun writeFileText(rootPath: String, relativePath: String, content: String): Boolean =
    withContext(Dispatchers.IO) {
      runCatching {
          val root = File(rootPath)
          val target = safeResolve(root, relativePath)
          target.parentFile?.mkdirs()
          target.writeText(content)
          true
        }
        .getOrDefault(false)
    }

  suspend fun createFileOrFolder(
    rootPath: String,
    relativePath: String,
    isDirectory: Boolean,
    initialContent: String = "",
  ): Boolean =
    withContext(Dispatchers.IO) {
      runCatching {
          val root = File(rootPath)
          val target = safeResolve(root, relativePath)
          if (isDirectory) {
            target.mkdirs()
          } else {
            target.parentFile?.mkdirs()
            target.writeText(initialContent)
          }
          true
        }
        .getOrDefault(false)
    }

  suspend fun deleteRelativePath(rootPath: String, relativePath: String): Boolean =
    withContext(Dispatchers.IO) {
      runCatching {
          val root = File(rootPath)
          val target = safeResolve(root, relativePath)
          if (target.exists()) target.deleteRecursively() else false
        }
        .getOrDefault(false)
    }

  suspend fun searchInProject(rootPath: String, query: String): List<SearchHit> =
    withContext(Dispatchers.IO) {
      if (query.isBlank()) return@withContext emptyList()
      val root = File(rootPath)
      if (!root.exists()) return@withContext emptyList()
      val hits = mutableListOf<SearchHit>()
      root
        .walkTopDown()
        .filter { it.isFile && it.length() < 512 * 1024 }
        .forEach { file ->
          val rel = file.relativeTo(root).path.replace('\\', '/')
          val lines = runCatching { file.readLines() }.getOrDefault(emptyList())
          lines.forEachIndexed { idx, line ->
            if (line.contains(query, ignoreCase = true)) {
              hits.add(SearchHit(rel, idx + 1, line.trim().take(120)))
              if (hits.size >= 150) return@withContext hits
            }
          }
        }
      hits
    }

  suspend fun duplicateProjectFiles(
    sourceRootPath: String,
    newProjectName: String,
  ): ImportResult =
    withContext(Dispatchers.IO) {
      val sourceDir = File(sourceRootPath)
      val newId = UUID.randomUUID().toString()
      val newFolder = sanitizeFolderName(newProjectName, newId)
      val destDir = File(projectsRoot, newFolder).apply { mkdirs() }
      if (sourceDir.exists()) {
        sourceDir.copyRecursively(destDir, overwrite = true)
      }
      val stats = computeFolderStats(destDir)
      ImportResult(
        projectId = newId,
        projectName = newProjectName.trim(),
        folderName = newFolder,
        rootPath = destDir.absolutePath,
        detectedFormat = detectProjectFormat(destDir, newProjectName),
        detectedPackageId = detectPackageId(destDir) ?: "com.appforge.sample",
        fileCount = stats.first,
        totalBytes = stats.second,
        warnings = emptyList(),
      )
    }

  suspend fun deleteProjectDirectory(projectId: String, rootPath: String) =
    withContext(Dispatchers.IO) {
      File(rootPath).deleteRecursively()
      originalsRoot.listFiles()?.filter { it.name.startsWith("${projectId}_") }?.forEach {
        it.delete()
      }
    }

  fun hasOriginalArchive(projectId: String): File? =
    originalsRoot.listFiles()?.firstOrNull { it.name.startsWith("${projectId}_") }

  suspend fun exportProjectToZipUri(rootPath: String, destinationUri: Uri): Result<Long> =
    withContext(Dispatchers.IO) {
      runCatching {
        val dir = File(rootPath)
        require(dir.exists()) { "Project directory missing." }
        var bytesWritten = 0L
        context.contentResolver.openOutputStream(destinationUri)?.use { os ->
          bytesWritten = zipDirectoryToStream(dir, os)
        } ?: error("Unable to open destination file.")
        bytesWritten
      }
    }

  suspend fun exportOriginalArchiveToUri(projectId: String, destinationUri: Uri): Result<Long> =
    withContext(Dispatchers.IO) {
      runCatching {
        val orig = hasOriginalArchive(projectId) ?: error("No original imported archive on disk.")
        context.contentResolver.openOutputStream(destinationUri)?.use { os ->
          FileInputStream(orig).use { fis -> fis.copyTo(os) }
        } ?: error("Unable to open destination file.")
        orig.length()
      }
    }

  suspend fun exportFileToUri(sourceFile: File, destinationUri: Uri): Result<Long> =
    withContext(Dispatchers.IO) {
      runCatching {
        require(sourceFile.exists()) { "Artifact file not found." }
        context.contentResolver.openOutputStream(destinationUri)?.use { os ->
          FileInputStream(sourceFile).use { fis -> fis.copyTo(os) }
        } ?: error("Unable to write to destination.")
        sourceFile.length()
      }
    }

  suspend fun createWorkspaceBackup(destinationUri: Uri): Result<Long> =
    withContext(Dispatchers.IO) {
      runCatching {
        var bytes = 0L
        context.contentResolver.openOutputStream(destinationUri)?.use { os ->
          bytes = zipDirectoryToStream(projectsRoot, os)
        } ?: error("Unable to open backup destination.")
        bytes
      }
    }

  suspend fun restoreWorkspaceBackup(sourceUri: Uri): Result<List<ImportResult>> =
    withContext(Dispatchers.IO) {
      runCatching {
        val staging = File(backupsRoot, "restore_${System.currentTimeMillis()}").apply { mkdirs() }
        try {
          context.contentResolver.openInputStream(sourceUri)?.use { input ->
            extractZipSafely(input, staging)
          } ?: error("Cannot read backup archive.")

          val imported = mutableListOf<ImportResult>()
          val folders = staging.listFiles()?.filter { it.isDirectory } ?: emptyList()
          if (folders.isEmpty()) {
            // Single project archive fallback
            val id = UUID.randomUUID().toString()
            val folderName = sanitizeFolderName("restored_app", id)
            val dest = File(projectsRoot, folderName).apply { mkdirs() }
            staging.copyRecursively(dest, overwrite = true)
            val stats = computeFolderStats(dest)
            imported.add(
              ImportResult(
                projectId = id,
                projectName = "Restored Project",
                folderName = folderName,
                rootPath = dest.absolutePath,
                detectedFormat = detectProjectFormat(dest),
                detectedPackageId = detectPackageId(dest) ?: "com.appforge.restored",
                fileCount = stats.first,
                totalBytes = stats.second,
                warnings = emptyList(),
              )
            )
          } else {
            folders.forEach { folder ->
              val id = UUID.randomUUID().toString()
              val cleanTitle = folder.name.substringBefore('_').ifBlank { folder.name }
              val newFolder = sanitizeFolderName(cleanTitle, id)
              val dest = File(projectsRoot, newFolder).apply { mkdirs() }
              folder.copyRecursively(dest, overwrite = true)
              val stats = computeFolderStats(dest)
              if (stats.first > 0) {
                imported.add(
                  ImportResult(
                    projectId = id,
                    projectName = cleanTitle,
                    folderName = newFolder,
                    rootPath = dest.absolutePath,
                    detectedFormat = detectProjectFormat(dest, cleanTitle),
                    detectedPackageId = detectPackageId(dest) ?: "com.appforge.restored",
                    fileCount = stats.first,
                    totalBytes = stats.second,
                    warnings = emptyList(),
                  )
                )
              }
            }
          }
          imported
        } finally {
          staging.deleteRecursively()
        }
      }
    }

  suspend fun computeStorageStats(projectCount: Int): StorageStats =
    withContext(Dispatchers.IO) {
      val (fileCount, projBytes) = computeFolderStats(projectsRoot)
      val (_, origBytes) = computeFolderStats(originalsRoot)
      val (_, artBytes) = computeFolderStats(artifactsRoot)
      val (_, bakBytes) = computeFolderStats(backupsRoot)
      StorageStats(
        projectsBytes = projBytes + origBytes,
        artifactsBytes = artBytes,
        backupsBytes = bakBytes,
        totalProjectCount = projectCount,
        totalFileCount = fileCount,
      )
    }

  suspend fun clearArtifactsCache() =
    withContext(Dispatchers.IO) {
      artifactsRoot.listFiles()?.forEach { it.deleteRecursively() }
      backupsRoot.listFiles()?.forEach { it.deleteRecursively() }
    }

  fun computeFolderStats(dir: File): Pair<Int, Long> {
    if (!dir.exists()) return 0 to 0L
    var count = 0
    var bytes = 0L
    dir.walkTopDown().filter { it.isFile }.forEach {
      count++
      bytes += it.length()
    }
    return count to bytes
  }

  fun zipDirectoryToStream(sourceDir: File, outputStream: OutputStream): Long {
    ZipOutputStream(BufferedOutputStream(outputStream)).use { zos ->
      val buffer = ByteArray(8192)
      sourceDir
        .walkTopDown()
        .filter { it.isFile }
        .forEach { file ->
          val entryName = file.relativeTo(sourceDir).path.replace('\\', '/')
          val entry = ZipEntry(entryName)
          zos.putNextEntry(entry)
          FileInputStream(file).use { fis ->
            var len: Int
            while (fis.read(buffer).also { len = it } != -1) {
              zos.write(buffer, 0, len)
            }
          }
          zos.closeEntry()
        }
    }
    return computeFolderStats(sourceDir).second
  }

  fun safeResolve(root: File, relativePath: String): File {
    val cleanRel = relativePath.trimStart('/', '\\')
    val candidate = File(root, cleanRel)
    val rootCanon = root.canonicalPath
    val candCanon = candidate.canonicalPath
    require(candCanon == rootCanon || candCanon.startsWith("$rootCanon${File.separator}")) {
      "Unsafe path rejected: $relativePath"
    }
    return candidate
  }

  private fun sanitizeFolderName(name: String, id: String): String {
    val slug = name.trim().replace(Regex("[^A-Za-z0-9_-]"), "_").take(28).ifBlank { "project" }
    return "${slug}_${id.take(8)}"
  }

  private fun sanitizeFileName(name: String): String =
    name.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "file.txt" }

  private fun resolveDisplayName(uri: Uri): String? {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
      if (it.moveToFirst()) {
        val idx = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (idx >= 0) return it.getString(idx)
      }
    }
    return uri.lastPathSegment?.substringAfterLast('/')
  }
}
