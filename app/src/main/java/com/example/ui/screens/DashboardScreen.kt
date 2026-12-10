package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ProjectEntity
import com.example.domain.model.BuildStatus
import com.example.domain.model.EngineConnectionStatus
import com.example.domain.model.ProjectFormat
import com.example.ui.components.GlassCard
import com.example.ui.components.QuickMetricTile
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatByteSize
import com.example.ui.theme.LocalAppForgeColors
import com.example.ui.viewmodel.StudioUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
  state: StudioUiState,
  onNavigateCreate: () -> Unit,
  onTriggerImportZip: () -> Unit,
  onOpenProjectWorkspace: (String) -> Unit,
  onNavigateProjects: () -> Unit,
  onNavigateEngines: () -> Unit,
  onNavigateMarketplace: () -> Unit,
  onNavigateBuildCenter: () -> Unit,
  onCancelBuild: (String) -> Unit,
) {
  val ext = LocalAppForgeColors.current
  val recentProjects = state.projects.take(6)
  val successBuilds = state.buildHistory.count { it.statusName == BuildStatus.SUCCESS.name }
  val readyEngines =
    state.engines.count { it.connectionStatus != EngineConnectionStatus.NOT_CONNECTED }
  val totalStorage =
    state.storageStats.projectsBytes +
      state.storageStats.artifactsBytes +
      state.storageStats.backupsBytes

  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("dashboard_screen"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // 1. Welcome Panel with generated futuristic hero artwork
    item {
      GlassCard(
        highlighted = true,
        cornerRadius = 24.dp,
        contentPadding = PaddingValues(0.dp),
      ) {
        Box(modifier = Modifier.fillMaxWidth().height(186.dp)) {
          Image(
            painter = painterResource(id = R.drawable.img_forge_hero_1796853336325),
            contentDescription = "APPFORGE X architectural workspace backdrop",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
          Box(
            modifier =
              Modifier.fillMaxSize()
                .background(
                  Brush.verticalGradient(
                    colors = listOf(Color(0x66080C14), Color(0xEE090E18))
                  )
                )
          )
          Column(
            modifier = Modifier.fillMaxSize().padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              StatusPill(
                text = "STUDIO v1.0 • OFFLINE-FIRST",
                color = ext.neonPrimary,
                icon = Icons.Filled.Memory,
              )
              StatusPill(
                text = "$readyEngines/${state.engines.size} Engines Ready",
                color = ext.success,
              )
            }
            Column {
              Text(
                text = "APPFORGE X",
                style = MaterialTheme.typography.displaySmall,
                color = Color.White,
              )
              Text(
                text = "Universal Multi-Platform Mobile Development Studio",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFCBD5E1),
              )
              Spacer(Modifier.height(12.dp))
              Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                  onClick = onNavigateCreate,
                  modifier = Modifier.weight(1f).testTag("dash_create_button"),
                  colors =
                    ButtonDefaults.buttonColors(
                      containerColor = ext.neonPrimary,
                      contentColor = Color(0xFF061018),
                    ),
                  shape = RoundedCornerShape(14.dp),
                ) {
                  Icon(Icons.Filled.AddCircle, null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("New Project", maxLines = 1)
                }
                OutlinedButton(
                  onClick = onTriggerImportZip,
                  modifier = Modifier.weight(1f).testTag("dash_import_button"),
                  border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                  colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                  shape = RoundedCornerShape(14.dp),
                ) {
                  Icon(Icons.Filled.FileUpload, null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("Import", maxLines = 1)
                }
              }
            }
          }
        }
      }
    }

    // 2. Project Statistics
    item {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader(
          title = "Studio Telemetry",
          subtitle = "Workspace metrics & compilation summary",
          actionText = "Build Center",
          onAction = onNavigateBuildCenter,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          QuickMetricTile(
            label = "Projects",
            value = state.projects.size.toString(),
            icon = Icons.Filled.FolderCopy,
            accentColor = ext.neonPrimary,
            modifier = Modifier.weight(1f),
          )
          QuickMetricTile(
            label = "Successful Builds",
            value = successBuilds.toString(),
            icon = Icons.Filled.RocketLaunch,
            accentColor = ext.success,
            modifier = Modifier.weight(1f),
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          QuickMetricTile(
            label = "Tracked Files",
            value = state.storageStats.totalFileCount.toString(),
            icon = Icons.Filled.Code,
            accentColor = ext.neonSecondary,
            modifier = Modifier.weight(1f),
          )
          QuickMetricTile(
            label = "Disk Usage",
            value = formatByteSize(totalStorage),
            icon = Icons.Filled.Storage,
            accentColor = ext.neonTertiary,
            modifier = Modifier.weight(1f),
          )
        }
      }
    }

    // 3. Active Builds
    item {
      SectionHeader(
        title = "Active Builds",
        subtitle = "Live compilation & packaging queue",
        actionText = "Queue (${state.activeBuilds.size})",
        onAction = onNavigateBuildCenter,
      )
    }

    if (state.activeBuilds.isEmpty()) {
      item {
        GlassCard {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                "No builds currently running",
                style = MaterialTheme.typography.titleMedium,
              )
              Text(
                "Open a project and trigger a Web/PWA bundle or connected Gradle build.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Icon(
              Icons.Filled.Build,
              contentDescription = null,
              tint = ext.neonPrimary,
              modifier = Modifier.size(26.dp),
            )
          }
        }
      }
    } else {
      items(state.activeBuilds.take(3), key = { it.buildId }) { job ->
        GlassCard(highlighted = job.status == BuildStatus.RUNNING) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(job.projectName, style = MaterialTheme.typography.titleMedium)
              Text(
                "${job.engineName} • ${job.outputType.label} (${job.variant.label})",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            if (job.status == BuildStatus.RUNNING || job.status == BuildStatus.QUEUED) {
              IconButton(onClick = { onCancelBuild(job.buildId) }) {
                Icon(Icons.Filled.Cancel, "Cancel build", tint = ext.danger)
              }
            } else {
              StatusPill(
                text = job.status.label,
                color =
                  when (job.status) {
                    BuildStatus.SUCCESS -> ext.success
                    BuildStatus.ENGINE_REQUIRED -> ext.warning
                    BuildStatus.FAILED, BuildStatus.CANCELLED -> ext.danger
                    else -> ext.neonPrimary
                  },
              )
            }
          }
          Spacer(Modifier.height(8.dp))
          LinearProgressIndicator(
            progress = { job.progress },
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
            color = ext.neonPrimary,
          )
          Spacer(Modifier.height(6.dp))
          Text(
            job.currentStep,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
          )
        }
      }
    }

    // 4. Recent Projects
    item {
      SectionHeader(
        title = "Recent Projects",
        subtitle = "Tap any workspace to launch Code Studio & Designer",
        actionText = "All (${state.projects.size})",
        onAction = onNavigateProjects,
      )
    }

    if (recentProjects.isEmpty()) {
      item {
        GlassCard {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Image(
              painter = painterResource(id = R.drawable.img_studio_blueprint_1796853336175),
              contentDescription = "Empty studio workspace illustration",
              contentScale = ContentScale.Crop,
              modifier = Modifier.size(84.dp).clip(RoundedCornerShape(14.dp)),
            )
            Column(modifier = Modifier.weight(1f)) {
              Text("Your studio library is ready", style = MaterialTheme.typography.titleMedium)
              Spacer(Modifier.height(4.dp))
              Text(
                "Create a Kotlin, Java, App Inventor (.aia), React, or PWA workspace—or import an existing archive.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    } else {
      item {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
          items(recentProjects, key = { it.id }) { project ->
            RecentProjectCard(
              project = project,
              onClick = { onOpenProjectWorkspace(project.id) },
            )
          }
        }
      }
    }

    // 5. Templates Library & Development Engines & Storage Overview
    item {
      SectionHeader(
        title = "Templates Marketplace",
        subtitle = "Locally bundled UI kits, layouts & components",
        actionText = "Browse",
        onAction = onNavigateMarketplace,
      )
    }

    item {
      LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(state.marketplaceItems.take(5), key = { it.id }) { item ->
          GlassCard(
            modifier = Modifier.width(220.dp),
            onClick = onNavigateMarketplace,
          ) {
            StatusPill(text = item.category.displayName, color = ext.neonSecondary)
            Spacer(Modifier.height(8.dp))
            Text(
              item.title,
              style = MaterialTheme.typography.titleMedium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
              item.description,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }

    item {
      SectionHeader(
        title = "Development Engines",
        subtitle = "Modular local & remote toolchain adapters",
        actionText = "Configure",
        onAction = onNavigateEngines,
      )
    }

    item {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        state.engines.forEach { engine ->
          GlassCard(onClick = onNavigateEngines) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
              ) {
                Icon(
                  Icons.Filled.Dns,
                  contentDescription = null,
                  tint = ext.neonPrimary,
                  modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(10.dp))
                Column {
                  Text(engine.name, style = MaterialTheme.typography.titleSmall)
                  Text(
                    engine.buildCapability,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
              Spacer(Modifier.width(8.dp))
              StatusPill(
                text = engine.connectionStatus.label,
                color =
                  when (engine.connectionStatus) {
                    EngineConnectionStatus.LOCAL_READY -> ext.success
                    EngineConnectionStatus.REMOTE_CONFIGURED -> ext.neonPrimary
                    EngineConnectionStatus.NOT_CONNECTED -> ext.warning
                  },
              )
            }
          }
        }
      }
    }

    // 6. Build History & Storage Overview
    item {
      SectionHeader(
        title = "Recent Build History",
        subtitle = "Persistent local build logs & artifacts",
        actionText = "History",
        onAction = onNavigateBuildCenter,
      )
    }

    if (state.buildHistory.isEmpty()) {
      item {
        GlassCard {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.History, null, tint = ext.neonSecondary)
            Spacer(Modifier.width(10.dp))
            Text(
              "No builds recorded yet. Run a build from any project workspace.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    } else {
      items(state.buildHistory.take(3), key = { it.id }) { rec ->
        val fmt = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())
        GlassCard(onClick = onNavigateBuildCenter) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(rec.projectName, style = MaterialTheme.typography.titleSmall)
              Text(
                "${rec.outputTypeName} • ${fmt.format(Date(rec.timestamp))} • ${rec.durationMs}ms",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            StatusPill(
              text = rec.statusName,
              color =
                when (rec.statusName) {
                  BuildStatus.SUCCESS.name -> ext.success
                  BuildStatus.ENGINE_REQUIRED.name -> ext.warning
                  else -> ext.danger
                },
            )
          }
        }
      }
    }

    item {
      GlassCard {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Layers, null, tint = ext.neonTertiary)
            Spacer(Modifier.width(10.dp))
            Column {
              Text("Local Storage Overview", style = MaterialTheme.typography.titleSmall)
              Text(
                "Projects ${formatByteSize(state.storageStats.projectsBytes)} • Artifacts ${formatByteSize(state.storageStats.artifactsBytes)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          Surface(
            onClick = onNavigateMarketplace,
            shape = RoundedCornerShape(10.dp),
            color = ext.neonPrimary.copy(alpha = 0.14f),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(Icons.Filled.Storefront, null, tint = ext.neonPrimary, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Store", style = MaterialTheme.typography.labelMedium, color = ext.neonPrimary)
            }
          }
        }
      }
    }

    item { Spacer(Modifier.height(12.dp)) }
  }
}

@Composable
private fun RecentProjectCard(project: ProjectEntity, onClick: () -> Unit) {
  val ext = LocalAppForgeColors.current
  val format = ProjectFormat.fromName(project.formatName)
  GlassCard(
    modifier = Modifier.width(215.dp).testTag("recent_project_${project.id}"),
    onClick = onClick,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      StatusPill(text = format.shortTag, color = ext.neonPrimary)
      Text(
        text = "${project.fileCount} files",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Spacer(Modifier.height(10.dp))
    Text(
      text = project.name,
      style = MaterialTheme.typography.titleMedium,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Text(
      text = project.packageId,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      val diagColor = if (project.errorCount > 0) ext.danger else ext.success
      StatusPill(
        text = if (project.errorCount > 0) "${project.errorCount} Errors" else "Valid",
        color = diagColor,
      )
      Text(
        text = formatByteSize(project.totalSizeBytes),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.align(Alignment.CenterVertically),
      )
    }
  }
}
