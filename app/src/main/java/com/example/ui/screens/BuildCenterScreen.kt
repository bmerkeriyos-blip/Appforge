package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.data.local.BuildRecordEntity
import com.example.data.local.ProjectEntity
import com.example.domain.model.ActiveBuildJob
import com.example.domain.model.BuildOutputType
import com.example.domain.model.BuildStatus
import com.example.domain.model.BuildVariant
import com.example.domain.model.PlatformCategory
import com.example.domain.model.ProjectFormat
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatByteSize
import com.example.ui.theme.LocalAppForgeColors
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BuildCenterScreen(
  projects: List<ProjectEntity>,
  activeBuilds: List<ActiveBuildJob>,
  buildHistory: List<BuildRecordEntity>,
  defaultVariant: BuildVariant,
  onBack: () -> Unit,
  onStartBuild: (ProjectEntity, BuildVariant, BuildOutputType) -> Unit,
  onCancelBuild: (String) -> Unit,
  onDismissJob: (String) -> Unit,
  onExportArtifact: (artifactPath: String, suggestedName: String) -> Unit,
  onClearHistory: () -> Unit,
  onOpenEngines: () -> Unit,
) {
  BackHandler(onBack = onBack)
  val ext = LocalAppForgeColors.current
  var selectedProject by remember(projects) { mutableStateOf(projects.firstOrNull()) }
  var selectedVariant by remember(defaultVariant) { mutableStateOf(defaultVariant) }
  var expandedLogId by remember { mutableStateOf<String?>(null) }

  val targetFormat =
    selectedProject?.let { ProjectFormat.fromName(it.formatName) } ?: ProjectFormat.WEB_STATIC
  val outputOptions =
    remember(targetFormat) {
      when (targetFormat.category) {
        PlatformCategory.WEB ->
          listOf(BuildOutputType.WEB_BUNDLE, BuildOutputType.PWA_PACKAGE, BuildOutputType.SOURCE_ZIP)
        PlatformCategory.NATIVE_ANDROID ->
          listOf(BuildOutputType.APK, BuildOutputType.AAB, BuildOutputType.SOURCE_ZIP)
        PlatformCategory.VISUAL_DEV ->
          listOf(BuildOutputType.AIA_ARCHIVE, BuildOutputType.APK, BuildOutputType.SOURCE_ZIP)
        PlatformCategory.EXPANSION ->
          listOf(BuildOutputType.SOURCE_ZIP, BuildOutputType.APK)
      }
    }
  var selectedOutput by remember(outputOptions) { mutableStateOf(outputOptions.first()) }

  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("build_center_screen"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
          }
          Text("Build & Artifact Center", style = MaterialTheme.typography.headlineSmall)
        }
        TextButton(onClick = onOpenEngines) { Text("Engines") }
      }
    }

    // Build Dispatcher
    item {
      GlassCard(highlighted = true) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Filled.Build, null, tint = ext.neonPrimary)
          Spacer(Modifier.width(8.dp))
          Text("Queue Compilation Job", style = MaterialTheme.typography.titleMedium)
        }
        Spacer(Modifier.height(10.dp))
        if (projects.isEmpty()) {
          Text(
            "Create or import a project to run builds.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        } else {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(projects, key = { it.id }) { proj ->
              FilterChip(
                selected = selectedProject?.id == proj.id,
                onClick = { selectedProject = proj },
                label = { Text(proj.name) },
              )
            }
          }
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
            items(outputOptions) { out ->
              FilterChip(
                selected = selectedOutput == out,
                onClick = { selectedOutput = out },
                label = { Text(out.label) },
              )
            }
          }
          Spacer(Modifier.height(10.dp))
          Button(
            onClick = { selectedProject?.let { onStartBuild(it, selectedVariant, selectedOutput) } },
            modifier = Modifier.fillMaxWidth().testTag("build_center_launch_btn"),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = ext.neonPrimary,
                contentColor = Color(0xFF05111A),
              ),
            shape = RoundedCornerShape(12.dp),
          ) {
            Icon(Icons.Filled.PlayArrow, null)
            Spacer(Modifier.width(6.dp))
            Text("Start ${selectedOutput.label} (${selectedVariant.label})")
          }
        }
      }
    }

    // Active Queue
    if (activeBuilds.isNotEmpty()) {
      item { SectionHeader(title = "Build Queue", subtitle = "Live progress & logs") }
      items(activeBuilds, key = { it.buildId }) { job ->
        GlassCard {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(job.projectName, style = MaterialTheme.typography.titleMedium)
              Text(
                "${job.engineName} • ${job.outputType.label}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            if (job.status == BuildStatus.RUNNING || job.status == BuildStatus.QUEUED) {
              IconButton(onClick = { onCancelBuild(job.buildId) }) {
                Icon(Icons.Filled.Cancel, "Cancel build", tint = ext.danger)
              }
            } else {
              TextButton(onClick = { onDismissJob(job.buildId) }) { Text("Dismiss") }
            }
          }
          Spacer(Modifier.height(8.dp))
          LinearProgressIndicator(
            progress = { job.progress },
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
            color = ext.neonPrimary,
          )
          Spacer(Modifier.height(6.dp))
          Text(job.currentStep, style = MaterialTheme.typography.bodySmall)
          Spacer(Modifier.height(6.dp))
          Surface(color = ext.codeSurface, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
            Text(
              job.logs.takeLast(6).joinToString("\n"),
              style = MaterialTheme.typography.labelSmall,
              modifier = Modifier.padding(10.dp),
            )
          }
        }
      }
    }

    // Build History & Artifacts
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        SectionHeader(
          title = "Build History & Artifacts",
          subtitle = "${buildHistory.size} recorded build(s)",
          modifier = Modifier.weight(1f),
        )
        if (buildHistory.isNotEmpty()) {
          IconButton(onClick = onClearHistory) {
            Icon(Icons.Filled.DeleteSweep, "Clear build history")
          }
        }
      }
    }

    if (buildHistory.isEmpty()) {
      item {
        GlassCard {
          Text(
            "No completed builds yet.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    } else {
      items(buildHistory, key = { it.id }) { rec ->
        val fmt = SimpleDateFormat("MMM d, HH:mm:ss", Locale.getDefault())
        val statusColor =
          when (rec.statusName) {
            BuildStatus.SUCCESS.name -> ext.success
            BuildStatus.ENGINE_REQUIRED.name -> ext.warning
            else -> ext.danger
          }
        val artifactExists = rec.artifactPath?.let { File(it).exists() } == true

        GlassCard {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(rec.projectName, style = MaterialTheme.typography.titleMedium)
              Text(
                "${rec.outputTypeName} (${rec.variantName}) • ${rec.durationMs}ms • ${fmt.format(Date(rec.timestamp))}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            StatusPill(text = rec.statusName, color = statusColor)
          }
          Spacer(Modifier.height(8.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedButton(
              onClick = {
                expandedLogId = if (expandedLogId == rec.id) null else rec.id
              },
              modifier = Modifier.weight(1f),
              shape = RoundedCornerShape(10.dp),
            ) {
              Text(if (expandedLogId == rec.id) "Hide Logs" else "Inspect Logs")
            }
            if (artifactExists && rec.artifactPath != null) {
              Button(
                onClick = {
                  val f = File(rec.artifactPath)
                  onExportArtifact(rec.artifactPath, f.name)
                },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp),
              ) {
                Icon(Icons.Filled.Archive, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Export (${formatByteSize(rec.artifactSizeBytes)})", maxLines = 1)
              }
            }
          }
          if (expandedLogId == rec.id) {
            Spacer(Modifier.height(8.dp))
            Surface(color = ext.codeSurface, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
              Text(
                rec.logText,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(10.dp),
              )
            }
          }
        }
      }
    }

    item { Spacer(Modifier.height(12.dp)) }
  }
}
