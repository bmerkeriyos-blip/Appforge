package com.example.service

import com.example.domain.model.DiagnosticCategory
import com.example.domain.model.DiagnosticIssue
import com.example.domain.model.DiagnosticSeverity
import com.example.domain.model.ProjectFormat
import java.io.File
import java.io.StringReader
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserException
import org.xmlpull.v1.XmlPullParserFactory

class DiagnosticsService {

  private val packageIdRegex = Regex("""^[a-z][a-z0-9_]*(\.[a-z][a-z0-9_]*)+$""")

  suspend fun analyzeProject(
    rootPath: String,
    format: ProjectFormat,
    packageId: String,
  ): List<DiagnosticIssue> =
    withContext(Dispatchers.IO) {
      val root = File(rootPath)
      if (!root.exists()) {
        return@withContext listOf(
          DiagnosticIssue(
            id = UUID.randomUUID().toString(),
            filePath = rootPath,
            lineNumber = 1,
            severity = DiagnosticSeverity.ERROR,
            category = DiagnosticCategory.FORMAT,
            message = "Project root folder is missing on local storage.",
            suggestion = "Restore from backup or re-import the project archive.",
          )
        )
      }

      val issues = mutableListOf<DiagnosticIssue>()
      val allFiles = root.walkTopDown().filter { it.isFile }.toList()

      // 1. Package ID validation (for Android / Visual / Desktop projects)
      if (
        format in
          listOf(
            ProjectFormat.ANDROID_KOTLIN_GRADLE,
            ProjectFormat.ANDROID_JAVA_GRADLE,
            ProjectFormat.ANDROID_XML_LAYOUT,
            ProjectFormat.MIT_APP_INVENTOR_AIA,
            ProjectFormat.KODULAR_PROJECT,
            ProjectFormat.SKETCHWARE_PRO,
            ProjectFormat.DESKTOP_KMP,
          )
      ) {
        if (!packageIdRegex.matches(packageId)) {
          issues.add(
            DiagnosticIssue(
              id = UUID.randomUUID().toString(),
              filePath = "Project Metadata",
              lineNumber = 1,
              severity = DiagnosticSeverity.ERROR,
              category = DiagnosticCategory.PACKAGE_ID,
              message = "Invalid application/package ID '$packageId'.",
              suggestion =
                "Use reverse-domain lowercase segments separated by dots (e.g. com.company.myapp).",
            )
          )
        }
      }

      // 2. Android Manifest & Gradle checks
      if (
        format == ProjectFormat.ANDROID_KOTLIN_GRADLE ||
          format == ProjectFormat.ANDROID_JAVA_GRADLE ||
          format == ProjectFormat.ANDROID_XML_LAYOUT
      ) {
        val manifestFile =
          allFiles.firstOrNull { it.name.equals("AndroidManifest.xml", ignoreCase = true) }
        if (manifestFile == null) {
          issues.add(
            DiagnosticIssue(
              id = UUID.randomUUID().toString(),
              filePath = "AndroidManifest.xml",
              lineNumber = 1,
              severity = DiagnosticSeverity.ERROR,
              category = DiagnosticCategory.MANIFEST,
              message = "Missing AndroidManifest.xml in project workspace.",
              suggestion = "Add app/src/main/AndroidManifest.xml with an <application> node.",
            )
          )
        } else {
          inspectManifest(manifestFile, manifestFile.relativeTo(root).path, issues)
        }

        if (format != ProjectFormat.ANDROID_XML_LAYOUT) {
          val appGradle =
            allFiles.firstOrNull {
              it.relativeTo(root).path.replace('\\', '/').endsWith("app/build.gradle.kts") ||
                it.relativeTo(root).path.replace('\\', '/').endsWith("app/build.gradle")
            } ?: allFiles.firstOrNull { it.name == "build.gradle.kts" || it.name == "build.gradle" }

          if (appGradle == null) {
            issues.add(
              DiagnosticIssue(
                id = UUID.randomUUID().toString(),
                filePath = "app/build.gradle.kts",
                lineNumber = 1,
                severity = DiagnosticSeverity.ERROR,
                category = DiagnosticCategory.DEPENDENCY,
                message = "No Gradle build script found for Android project.",
                suggestion = "Add app/build.gradle.kts with android { ... } and dependencies { ... }.",
              )
            )
          } else {
            inspectGradleFile(appGradle, appGradle.relativeTo(root).path, issues)
          }
        }
      }

      // 3. Web & PWA specific checks
      if (
        format == ProjectFormat.WEB_STATIC ||
          format == ProjectFormat.WEB_PWA ||
          format == ProjectFormat.WEB_REACT
      ) {
        val indexFile = allFiles.firstOrNull { it.name.equals("index.html", ignoreCase = true) }
        if (indexFile == null) {
          issues.add(
            DiagnosticIssue(
              id = UUID.randomUUID().toString(),
              filePath = "index.html",
              lineNumber = 1,
              severity = DiagnosticSeverity.ERROR,
              category = DiagnosticCategory.FORMAT,
              message = "Web workspace is missing an entry index.html file.",
              suggestion = "Create index.html in the project root for preview and bundle export.",
            )
          )
        }
        if (format == ProjectFormat.WEB_PWA) {
          val manifestJson =
            allFiles.firstOrNull {
              it.name == "manifest.json" || it.name == "manifest.webmanifest"
            }
          if (manifestJson == null) {
            issues.add(
              DiagnosticIssue(
                id = UUID.randomUUID().toString(),
                filePath = "manifest.json",
                lineNumber = 1,
                severity = DiagnosticSeverity.ERROR,
                category = DiagnosticCategory.FORMAT,
                message = "PWA project requires manifest.json or manifest.webmanifest.",
                suggestion = "Add a Web App Manifest defining name, start_url, display, and icons.",
              )
            )
          } else {
            runCatching {
              val obj = JSONObject(manifestJson.readText())
              if (!obj.has("start_url")) {
                issues.add(
                  DiagnosticIssue(
                    id = UUID.randomUUID().toString(),
                    filePath = manifestJson.relativeTo(root).path,
                    lineNumber = 1,
                    severity = DiagnosticSeverity.WARNING,
                    category = DiagnosticCategory.FORMAT,
                    message = "Web App Manifest is missing 'start_url'.",
                    suggestion = "Set \"start_url\": \"./index.html\".",
                  )
                )
              }
            }
          }
          val sw = allFiles.firstOrNull { it.name == "sw.js" || it.name == "service-worker.js" }
          if (sw == null) {
            issues.add(
              DiagnosticIssue(
                id = UUID.randomUUID().toString(),
                filePath = "sw.js",
                lineNumber = 1,
                severity = DiagnosticSeverity.WARNING,
                category = DiagnosticCategory.FORMAT,
                message = "No Service Worker (sw.js) detected for offline PWA caching.",
                suggestion = "Add sw.js and register it from app.js for offline support.",
              )
            )
          }
        }
      }

      // 4. MIT App Inventor / Kodular checks
      if (format == ProjectFormat.MIT_APP_INVENTOR_AIA || format == ProjectFormat.KODULAR_PROJECT) {
        val props = allFiles.firstOrNull { it.name == "project.properties" }
        if (props == null) {
          issues.add(
            DiagnosticIssue(
              id = UUID.randomUUID().toString(),
              filePath = "youngandroidproject/project.properties",
              lineNumber = 1,
              severity = DiagnosticSeverity.ERROR,
              category = DiagnosticCategory.FORMAT,
              message = "Missing youngandroidproject/project.properties descriptor.",
              suggestion = "Ensure the .aia archive includes youngandroidproject/project.properties.",
            )
          )
        }
        val scmFiles = allFiles.filter { it.extension.equals("scm", ignoreCase = true) }
        if (scmFiles.isEmpty()) {
          issues.add(
            DiagnosticIssue(
              id = UUID.randomUUID().toString(),
              filePath = "src/",
              lineNumber = 1,
              severity = DiagnosticSeverity.ERROR,
              category = DiagnosticCategory.FORMAT,
              message = "No screen layout (.scm) files found inside .aia workspace.",
              suggestion = "Add Screen1.scm under src/<package_path>/.",
            )
          )
        }
      }

      // 5. Per-file syntax, resource, and delimiter diagnostics with line numbers
      allFiles.take(150).forEach { file ->
        if (file.length() > 512 * 1024) return@forEach
        val rel = file.relativeTo(root).path.replace('\\', '/')
        val ext = file.extension.lowercase()
        val text = runCatching { file.readText() }.getOrDefault("")

        when (ext) {
          "xml" -> validateXmlFile(rel, text, issues)
          "json" -> validateJsonFile(rel, text, issues)
          "scm" -> validateScmFile(rel, text, issues)
          "yaml", "yml" -> validateYamlFile(rel, text, issues)
          "kt", "kts", "java", "js", "jsx", "css", "dart", "gradle" ->
            validateBraceBalance(rel, text, issues)
          "html", "htm" -> validateHtmlFile(rel, text, issues)
        }
      }

      if (issues.isEmpty()) {
        issues.add(
          DiagnosticIssue(
            id = UUID.randomUUID().toString(),
            filePath = "Workspace",
            lineNumber = 1,
            severity = DiagnosticSeverity.INFO,
            category = DiagnosticCategory.FORMAT,
            message = "All ${allFiles.size} project files passed static validation.",
            suggestion = "Ready for build packaging or export.",
          )
        )
      }

      issues.sortedBy { it.severity.ordinal }
    }

  private fun inspectManifest(
    file: File,
    relPath: String,
    issues: MutableList<DiagnosticIssue>,
  ) {
    val content = file.readText()
    val lines = content.lines()
    if (!content.contains("<application")) {
      issues.add(
        DiagnosticIssue(
          id = UUID.randomUUID().toString(),
          filePath = relPath,
          lineNumber = 1,
          severity = DiagnosticSeverity.ERROR,
          category = DiagnosticCategory.MANIFEST,
          message = "AndroidManifest.xml does not declare an <application> element.",
          suggestion = "Add <application android:label=\"@string/app_name\"> inside <manifest>.",
        )
      )
    }

    lines.forEachIndexed { idx, line ->
      if (
        line.contains("READ_EXTERNAL_STORAGE") ||
          line.contains("WRITE_EXTERNAL_STORAGE") ||
          line.contains("MANAGE_EXTERNAL_STORAGE")
      ) {
        issues.add(
          DiagnosticIssue(
            id = UUID.randomUUID().toString(),
            filePath = relPath,
            lineNumber = idx + 1,
            severity = DiagnosticSeverity.WARNING,
            category = DiagnosticCategory.MANIFEST,
            message = "Broad storage permission detected in manifest.",
            suggestion =
              "Prefer Android Photo Picker or Storage Access Framework (SAF) for Play compliance.",
          )
        )
      }
      if (line.contains("<activity") && !content.contains("android:exported")) {
        issues.add(
          DiagnosticIssue(
            id = UUID.randomUUID().toString(),
            filePath = relPath,
            lineNumber = idx + 1,
            severity = DiagnosticSeverity.WARNING,
            category = DiagnosticCategory.MANIFEST,
            message = "Activity declaration may be missing explicit android:exported attribute.",
            suggestion = "Target API 31+ requires android:exported=\"true\" or \"false\" on activities with intent-filters.",
          )
        )
      }
    }
  }

  private fun inspectGradleFile(
    file: File,
    relPath: String,
    issues: MutableList<DiagnosticIssue>,
  ) {
    val content = file.readText()
    val lines = content.lines()
    if (!content.contains("compileSdk")) {
      issues.add(
        DiagnosticIssue(
          id = UUID.randomUUID().toString(),
          filePath = relPath,
          lineNumber = 1,
          severity = DiagnosticSeverity.WARNING,
          category = DiagnosticCategory.DEPENDENCY,
          message = "compileSdk is not explicitly configured in ${file.name}.",
          suggestion = "Set compileSdk = 35 (or current target API) inside android { ... }.",
        )
      )
    }
    if (!content.contains("dependencies")) {
      issues.add(
        DiagnosticIssue(
          id = UUID.randomUUID().toString(),
          filePath = relPath,
          lineNumber = 1,
          severity = DiagnosticSeverity.WARNING,
          category = DiagnosticCategory.DEPENDENCY,
          message = "No dependencies { ... } block found.",
          suggestion = "Declare required AndroidX / library dependencies.",
        )
      )
    }
    lines.forEachIndexed { idx, line ->
      if (line.contains("+") && (line.contains("implementation") || line.contains("api("))) {
        issues.add(
          DiagnosticIssue(
            id = UUID.randomUUID().toString(),
            filePath = relPath,
            lineNumber = idx + 1,
            severity = DiagnosticSeverity.WARNING,
            category = DiagnosticCategory.DEPENDENCY,
            message = "Dynamic '+' dependency version makes builds non-deterministic.",
            suggestion = "Pin an explicit semantic version instead of '+'.",
          )
        )
      }
    }
  }

  private fun validateXmlFile(relPath: String, content: String, issues: MutableList<DiagnosticIssue>) {
    try {
      val factory = XmlPullParserFactory.newInstance()
      factory.isNamespaceAware = true
      val parser = factory.newPullParser()
      parser.setInput(StringReader(content))
      while (parser.next() != XmlPullParser.END_DOCUMENT) {
        // Walk full XML document to detect malformed tags/attributes
      }
    } catch (ex: XmlPullParserException) {
      issues.add(
        DiagnosticIssue(
          id = UUID.randomUUID().toString(),
          filePath = relPath,
          lineNumber = ex.lineNumber.coerceAtLeast(1),
          column = ex.columnNumber.coerceAtLeast(1),
          severity = DiagnosticSeverity.ERROR,
          category =
            if (relPath.contains("AndroidManifest", ignoreCase = true)) {
              DiagnosticCategory.MANIFEST
            } else {
              DiagnosticCategory.RESOURCE
            },
          message = "XML syntax error: ${ex.message?.substringBefore('\n') ?: "Malformed XML"}",
          suggestion = "Verify closing tags, attribute quotes, and XML entity escaping.",
        )
      )
    }
  }

  private fun validateJsonFile(relPath: String, content: String, issues: MutableList<DiagnosticIssue>) {
    val trimmed = content.trim()
    if (trimmed.isEmpty()) return
    try {
      if (trimmed.startsWith("[")) JSONArray(trimmed) else JSONObject(trimmed)
    } catch (ex: Exception) {
      val msg = ex.message ?: "Invalid JSON syntax"
      val charIdx = Regex("""character (\d+)""").find(msg)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
      val lineNum = content.take(charIdx.coerceAtMost(content.length)).count { it == '\n' } + 1
      issues.add(
        DiagnosticIssue(
          id = UUID.randomUUID().toString(),
          filePath = relPath,
          lineNumber = lineNum,
          severity = DiagnosticSeverity.ERROR,
          category = DiagnosticCategory.SYNTAX,
          message = "JSON error: $msg",
          suggestion = "Check for trailing commas, unquoted keys, or missing braces.",
        )
      )
    }
  }

  private fun validateScmFile(relPath: String, content: String, issues: MutableList<DiagnosticIssue>) {
    val jsonStart = content.indexOf('{')
    val jsonEnd = content.lastIndexOf('}')
    if (jsonStart == -1 || jsonEnd <= jsonStart) {
      issues.add(
        DiagnosticIssue(
          id = UUID.randomUUID().toString(),
          filePath = relPath,
          lineNumber = 1,
          severity = DiagnosticSeverity.ERROR,
          category = DiagnosticCategory.FORMAT,
          message = "Screen .scm descriptor does not contain a valid \$JSON component tree.",
          suggestion = "Ensure the .scm file contains a valid #| \$JSON {...} |# block.",
        )
      )
      return
    }
    validateJsonFile(relPath, content.substring(jsonStart, jsonEnd + 1), issues)
  }

  private fun validateYamlFile(relPath: String, content: String, issues: MutableList<DiagnosticIssue>) {
    content.lines().forEachIndexed { idx, line ->
      if (line.startsWith("\t")) {
        issues.add(
          DiagnosticIssue(
            id = UUID.randomUUID().toString(),
            filePath = relPath,
            lineNumber = idx + 1,
            severity = DiagnosticSeverity.ERROR,
            category = DiagnosticCategory.SYNTAX,
            message = "YAML indentation uses tab character instead of spaces.",
            suggestion = "Replace leading tabs with 2 spaces.",
          )
        )
      }
    }
  }

  private fun validateHtmlFile(relPath: String, content: String, issues: MutableList<DiagnosticIssue>) {
    if (!content.contains("<html", ignoreCase = true) && !relPath.contains("components/")) {
      issues.add(
        DiagnosticIssue(
          id = UUID.randomUUID().toString(),
          filePath = relPath,
          lineNumber = 1,
          severity = DiagnosticSeverity.WARNING,
          category = DiagnosticCategory.SYNTAX,
          message = "HTML document lacks root <html> element.",
          suggestion = "Wrap document in <!DOCTYPE html><html>...</html>.",
        )
      )
    }
  }

  private fun validateBraceBalance(
    relPath: String,
    content: String,
    issues: MutableList<DiagnosticIssue>,
  ) {
    val stack = ArrayDeque<Pair<Char, Int>>()
    var inSingleQuote = false
    var inDoubleQuote = false
    var inLineComment = false
    var inBlockComment = false
    var line = 1
    var i = 0
    while (i < content.length) {
      val c = content[i]
      val next = if (i + 1 < content.length) content[i + 1] else '\u0000'
      if (c == '\n') {
        line++
        inLineComment = false
        i++
        continue
      }
      if (inLineComment) {
        i++
        continue
      }
      if (inBlockComment) {
        if (c == '*' && next == '/') {
          inBlockComment = false
          i += 2
          continue
        }
        i++
        continue
      }
      if (!inSingleQuote && !inDoubleQuote) {
        if (c == '/' && next == '/') {
          inLineComment = true
          i += 2
          continue
        }
        if (c == '/' && next == '*') {
          inBlockComment = true
          i += 2
          continue
        }
      }
      if (c == '\\' && (inSingleQuote || inDoubleQuote)) {
        i += 2
        continue
      }
      if (c == '"' && !inSingleQuote) {
        inDoubleQuote = !inDoubleQuote
        i++
        continue
      }
      if (c == '\'' && !inDoubleQuote) {
        inSingleQuote = !inSingleQuote
        i++
        continue
      }
      if (!inSingleQuote && !inDoubleQuote) {
        when (c) {
          '{', '(', '[' -> stack.addLast(c to line)
          '}', ')', ']' -> {
            val expected =
              when (c) {
                '}' -> '{'
                ')' -> '('
                else -> '['
              }
            if (stack.isEmpty() || stack.last().first != expected) {
              issues.add(
                DiagnosticIssue(
                  id = UUID.randomUUID().toString(),
                  filePath = relPath,
                  lineNumber = line,
                  severity = DiagnosticSeverity.ERROR,
                  category = DiagnosticCategory.SYNTAX,
                  message = "Unexpected closing '$c' without matching '$expected'.",
                  suggestion = "Check delimiter pairing near line $line.",
                )
              )
              return
            } else {
              stack.removeLast()
            }
          }
        }
      }
      i++
    }
    if (stack.isNotEmpty()) {
      val (openChar, openLine) = stack.last()
      issues.add(
        DiagnosticIssue(
          id = UUID.randomUUID().toString(),
          filePath = relPath,
          lineNumber = openLine,
          severity = DiagnosticSeverity.ERROR,
          category = DiagnosticCategory.SYNTAX,
          message = "Unclosed '$openChar' opened at line $openLine.",
          suggestion = "Add the matching closing delimiter.",
        )
      )
    }
  }
}
