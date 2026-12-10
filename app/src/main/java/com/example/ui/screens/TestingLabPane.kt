package com.example.ui.screens

import android.annotation.SuppressLint
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.local.ProjectEntity
import com.example.domain.model.BuildOutputType
import com.example.domain.model.BuildVariant
import com.example.domain.model.DiagnosticCategory
import com.example.domain.model.DiagnosticSeverity
import com.example.domain.model.PlatformCategory
import com.example.domain.model.ProjectFormat
import com.example.domain.model.StudioSettings
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalAppForgeColors
import com.example.ui.viewmodel.WorkspaceUiState
import java.io.File

@Composable
fun TestingLabPane(
  state: WorkspaceUiState,
  settings: StudioSettings,
  onRunDiagnostics: () -> Unit,
  onOpenDiagnosticFile: (String) -> Unit,
  onStartBuild: (ProjectEntity, BuildVariant, BuildOutputType) -> Unit,
  onOpenBuildCenter: () -> Unit,
) {
  val ext = LocalAppForgeColors.current
  val project = state.project ?: return
  val format = ProjectFormat.fromName(project.formatName)

  var selectedCategory by remember { mutableStateOf<DiagnosticCategory?>(null) }
  var selectedVariant by remember(settings.defaultBuildVariant) {
    mutableStateOf(settings.defaultBuildVariant)
  }
  val availableOutputs =
    remember(format) {
      when (format.category) {
        PlatformCategory.NATIVE_ANDROID ->
          listOf(BuildOutputType.APK, BuildOutputType.AAB, BuildOutputType.SOURCE_ZIP)
        PlatformCategory.WEB ->
          listOf(BuildOutputType.WEB_BUNDLE, BuildOutputType.PWA_PACKAGE, BuildOutputType.SOURCE_ZIP)
        PlatformCategory.VISUAL_DEV ->
          listOf(BuildOutputType.AIA_ARCHIVE, BuildOutputType.APK, BuildOutputType.SOURCE_ZIP)
        PlatformCategory.EXPANSION ->
          listOf(BuildOutputType.SOURCE_ZIP, BuildOutputType.APK)
      }
    }
  var selectedOutput by remember(availableOutputs) { mutableStateOf(availableOutputs.first()) }
  var showWebPreview by remember { mutableStateOf(false) }

  val filteredIssues =
    remember(state.diagnostics, selectedCategory) {
      if (selectedCategory == null) state.diagnostics
      else state.diagnostics.filter { it.category == selectedCategory }
    }

  val errCount = state.diagnostics.count { it.severity == DiagnosticSeverity.ERROR }
  val warnCount = state.diagnostics.count { it.severity == DiagnosticSeverity.WARNING }

  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("testing_lab_pane"),
    contentPadding = PaddingValues(14.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // 1. Build & Package Launcher
    item {
      GlassCard(highlighted = true) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Build, null, tint = ext.neonPrimary)
            Spacer(Modifier.width(8.dp))
            Text("Compile & Package", style = MaterialTheme.typography.titleMedium)
          }
          OutlinedButton(onClick = onOpenBuildCenter) { Text("Queue & Logs") }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          BuildVariant.entries.forEach { variant ->
            FilterChip(
              selected = selectedVariant == variant,
              onClick = { selectedVariant = variant },
              label = { Text(variant.label) },
            )
          }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(availableOutputs) { out ->
            FilterChip(
              selected = selectedOutput == out,
              onClick = { selectedOutput = out },
              label = { Text(out.label) },
            )
          }
        }
        Spacer(Modifier.height(10.dp))
        Button(
          onClick = { onStartBuild(project, selectedVariant, selectedOutput) },
          modifier = Modifier.fillMaxWidth().testTag("lab_start_build_btn"),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = ext.neonPrimary,
              contentColor = Color(0xFF05111A),
            ),
          shape = RoundedCornerShape(12.dp),
        ) {
          Icon(Icons.Filled.PlayArrow, null)
          Spacer(Modifier.width(6.dp))
          Text("Run ${selectedOutput.label} (${selectedVariant.label})")
        }
      }
    }

    // 2. Live Web Preview (Sandboxed WebView)
    if (format.category == PlatformCategory.WEB || File(project.rootPath, "index.html").exists()) {
      item {
        GlassCard {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Filled.Public, null, tint = ext.neonTertiary)
              Spacer(Modifier.width(8.dp))
              Column {
                Text("Sandboxed Web Preview", style = MaterialTheme.typography.titleMedium)
                Text(
                  if (settings.sandboxWebPreviewJs) "Local JS enabled • File access blocked"
                  else "Strict HTML/CSS only (JS disabled)",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            OutlinedButton(onClick = { showWebPreview = !showWebPreview }) {
              Text(if (showWebPreview) "Hide" else "Launch")
            }
          }
          if (showWebPreview) {
            Spacer(Modifier.height(10.dp))
            SandboxedWebPreview(
              projectRoot = project.rootPath,
              jsEnabled = settings.sandboxWebPreviewJs,
            )
          }
        }
      }
    }

    // 3. Testing Lab Static Diagnostics Header
    item {
      GlassCard {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.BugReport, null, tint = ext.neonSecondary)
            Spacer(Modifier.width(8.dp))
            Text("Testing Lab Diagnostics", style = MaterialTheme.typography.titleMedium)
          }
          OutlinedButton(
            onClick = onRunDiagnostics,
            modifier = Modifier.testTag("run_diagnostics_btn"),
          ) {
            Icon(Icons.Filled.Refresh, null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Scan")
          }
        }
        if (state.isRunningDiagnostics) {
          Spacer(Modifier.height(8.dp))
          LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          StatusPill(
            text = "$errCount Error(s)",
            color = if (errCount > 0) ext.danger else ext.success,
          )
          StatusPill(
            text = "$warnCount Warning(s)",
            color = if (warnCount > 0) ext.warning else ext.neonPrimary,
          )
        }
        Spacer(Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(DiagnosticCategory.entries) { cat ->
            FilterChip(
              selected = selectedCategory == cat,
              onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
              label = { Text(cat.label) },
            )
          }
        }
      }
    }

    items(filteredIssues, key = { it.id }) { issue ->
      val color =
        when (issue.severity) {
          DiagnosticSeverity.ERROR -> ext.danger
          DiagnosticSeverity.WARNING -> ext.warning
          DiagnosticSeverity.INFO -> ext.success
        }
      val icon =
        when (issue.severity) {
          DiagnosticSeverity.ERROR -> Icons.Filled.Error
          DiagnosticSeverity.WARNING -> Icons.Filled.Warning
          DiagnosticSeverity.INFO -> Icons.Filled.CheckCircle
        }
      GlassCard(
        onClick = {
          if (issue.filePath != "Workspace" && issue.filePath != "Project Metadata") {
            onOpenDiagnosticFile(issue.filePath.replace('\\', '/'))
          }
        },
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          StatusPill(text = issue.category.label, color = color, icon = icon)
          Text(
            "${issue.filePath}:${issue.lineNumber}",
            style = MaterialTheme.typography.labelSmall,
            color = ext.neonPrimary,
          )
        }
        Spacer(Modifier.height(6.dp))
        Text(issue.message, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(4.dp))
        Text(
          "Fix: ${issue.suggestion}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    item { Spacer(Modifier.height(12.dp)) }
  }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun SandboxedWebPreview(projectRoot: String, jsEnabled: Boolean) {
  val htmlPayload =
    remember(projectRoot) {
      val root = File(projectRoot)
      val indexFile = File(root, "index.html")
      if (!indexFile.exists()) {
        "<html><body style='background:#0b0f17;color:#f1f5f9;font-family:sans-serif;padding:24px;'><h3>No index.html found</h3></body></html>"
      } else {
        var html = indexFile.readText()
        val cssFile = File(root, "styles.css")
        if (cssFile.exists()) {
          html = html.replace(
            Regex("""<link[^>]*styles\.css[^>]*>""", RegexOption.IGNORE_CASE),
            "<style>${cssFile.readText()}</style>",
          )
        }
        val jsFile = File(root, "app.js")
        if (jsFile.exists()) {
          html = html.replace(
            Regex("""<script[^>]*app\.js[^>]*></script>""", RegexOption.IGNORE_CASE),
            "<script>${jsFile.readText()}</script>",
          )
        }
        html
      }
    }

  AndroidView(
    factory = { ctx ->
      WebView(ctx).apply {
        settings.javaScriptEnabled = jsEnabled
        settings.allowFileAccess = false
        settings.allowContentAccess = false
        settings.domStorageEnabled = false
        webViewClient =
          object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
              view: WebView?,
              request: WebResourceRequest?,
            ): Boolean = true
          }
        loadDataWithBaseURL("https://appforge.local/", htmlPayload, "text/html", "UTF-8", null)
      }
    },
    update = { webView ->
      webView.settings.javaScriptEnabled = jsEnabled
      webView.loadDataWithBaseURL("https://appforge.local/", htmlPayload, "text/html", "UTF-8", null)
    },
    modifier = Modifier.fillMaxWidth().height(260.dp).clip(RoundedCornerShape(14.dp)),
  )
}
