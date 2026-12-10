package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.BuildVariant
import com.example.domain.model.NeonAccent
import com.example.domain.model.StorageStats
import com.example.domain.model.StudioSettings
import com.example.domain.model.StudioThemeMode
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.components.formatByteSize
import com.example.ui.theme.LocalAppForgeColors
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
  settings: StudioSettings,
  storageStats: StorageStats,
  onThemeModeChange: (StudioThemeMode) -> Unit,
  onAccentChange: (NeonAccent) -> Unit,
  onEditorFontSizeChange: (Int) -> Unit,
  onAutosaveChange: (Boolean, Int?) -> Unit,
  onLineNumbersChange: (Boolean) -> Unit,
  onWordWrapChange: (Boolean) -> Unit,
  onDefaultBuildVariantChange: (BuildVariant) -> Unit,
  onSandboxWebJsChange: (Boolean) -> Unit,
  onBackupWorkspace: () -> Unit,
  onRestoreWorkspace: () -> Unit,
  onClearArtifacts: () -> Unit,
  onOpenEngines: () -> Unit,
  onResetPreferences: () -> Unit,
) {
  val ext = LocalAppForgeColors.current

  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("settings_screen"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Column {
        Text("Studio Settings", style = MaterialTheme.typography.headlineMedium)
        Text(
          "Theme, neon accents, editor behavior, storage & privacy",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    // 1. Theme & Accent Customization
    item {
      GlassCard(highlighted = true) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Filled.Palette, null, tint = ext.neonPrimary)
          Spacer(Modifier.width(8.dp))
          Text("Appearance & Neon Accent", style = MaterialTheme.typography.titleMedium)
        }
        Spacer(Modifier.height(10.dp))
        Text("Theme Mode", style = MaterialTheme.typography.labelMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          StudioThemeMode.entries.forEach { mode ->
            FilterChip(
              selected = settings.themeMode == mode,
              onClick = { onThemeModeChange(mode) },
              label = { Text(mode.displayName) },
            )
          }
        }
        Spacer(Modifier.height(10.dp))
        Text("Neon Accent Color", style = MaterialTheme.typography.labelMedium)
        Spacer(Modifier.height(8.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          NeonAccent.entries.forEach { accent ->
            val selected = settings.accent == accent
            val swatch = Color(accent.primaryHex)
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              modifier =
                Modifier.clip(RoundedCornerShape(10.dp))
                  .clickable { onAccentChange(accent) }
                  .padding(4.dp)
                  .testTag("accent_${accent.name}"),
            ) {
              Surface(
                modifier = Modifier.size(36.dp),
                shape = CircleShape,
                color = swatch,
                border =
                  if (selected) BorderStroke(3.dp, MaterialTheme.colorScheme.onSurface)
                  else BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
              ) {}
              Spacer(Modifier.height(4.dp))
              Text(
                accent.displayName.substringBefore(' '),
                style = MaterialTheme.typography.labelSmall,
              )
            }
          }
        }
      }
    }

    // 2. Code Editor Preferences
    item {
      GlassCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Filled.Tune, null, tint = ext.neonSecondary)
          Spacer(Modifier.width(8.dp))
          Text("Code Studio Preferences", style = MaterialTheme.typography.titleMedium)
        }
        Spacer(Modifier.height(10.dp))
        Text("Editor Font Size: ${settings.editorFontSizeSp} sp", style = MaterialTheme.typography.labelMedium)
        Slider(
          value = settings.editorFontSizeSp.toFloat(),
          onValueChange = { onEditorFontSizeChange(it.roundToInt()) },
          valueRange = 10f..22f,
        )
        SettingsSwitchRow(
          title = "Show Line Numbers",
          subtitle = "Display gutter indices with diagnostic error markers",
          checked = settings.showLineNumbers,
          onCheckedChange = onLineNumbersChange,
        )
        SettingsSwitchRow(
          title = "Word Wrap",
          subtitle = "Wrap long source lines inside the mobile viewport",
          checked = settings.wordWrap,
          onCheckedChange = onWordWrapChange,
        )
        SettingsSwitchRow(
          title = "Autosave Dirty Files",
          subtitle = "Saves every ${settings.autosaveIntervalSec}s while editing",
          checked = settings.autosaveEnabled,
          onCheckedChange = { onAutosaveChange(it, null) },
        )
        if (settings.autosaveEnabled) {
          Text(
            "Autosave Interval: ${settings.autosaveIntervalSec}s",
            style = MaterialTheme.typography.labelSmall,
          )
          Slider(
            value = settings.autosaveIntervalSec.toFloat(),
            onValueChange = { onAutosaveChange(true, it.roundToInt()) },
            valueRange = 2f..30f,
          )
        }
      }
    }

    // 3. Build & Engine Preferences
    item {
      GlassCard {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Dns, null, tint = ext.neonPrimary)
            Spacer(Modifier.width(8.dp))
            Text("Build & Engine Defaults", style = MaterialTheme.typography.titleMedium)
          }
          TextButton(onClick = onOpenEngines) { Text("Configure Engines") }
        }
        Spacer(Modifier.height(6.dp))
        Text("Default Build Variant", style = MaterialTheme.typography.labelMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          BuildVariant.entries.forEach { variant ->
            FilterChip(
              selected = settings.defaultBuildVariant == variant,
              onClick = { onDefaultBuildVariantChange(variant) },
              label = { Text(variant.label) },
            )
          }
        }
      }
    }

    // 4. Storage Management + Backup & Restore
    item {
      GlassCard {
        Text("Storage, Backup & Restore", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(6.dp))
        Text(
          "Projects: ${formatByteSize(storageStats.projectsBytes)} (${storageStats.totalProjectCount} workspaces)\nArtifacts: ${formatByteSize(storageStats.artifactsBytes)} • Cache/Backups: ${formatByteSize(storageStats.backupsBytes)}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Button(
            onClick = onBackupWorkspace,
            modifier = Modifier.weight(1f).testTag("backup_workspace_btn"),
            shape = RoundedCornerShape(12.dp),
          ) {
            Icon(Icons.Filled.Backup, null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Backup ZIP", maxLines = 1)
          }
          OutlinedButton(
            onClick = onRestoreWorkspace,
            modifier = Modifier.weight(1f).testTag("restore_workspace_btn"),
            shape = RoundedCornerShape(12.dp),
          ) {
            Icon(Icons.Filled.Restore, null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Restore", maxLines = 1)
          }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
          onClick = onClearArtifacts,
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(12.dp),
        ) {
          Icon(Icons.Filled.CleaningServices, null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("Clear Build Artifacts Cache")
        }
      }
    }

    // 5. Privacy & Security Controls
    item {
      GlassCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Filled.Security, null, tint = ext.success)
          Spacer(Modifier.width(8.dp))
          Text("Privacy & Sandbox Security", style = MaterialTheme.typography.titleMedium)
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          StatusPill(text = "Offline-First Storage", color = ext.success)
          StatusPill(text = "Zip-Slip Protected", color = ext.neonPrimary)
        }
        Spacer(Modifier.height(8.dp))
        SettingsSwitchRow(
          title = "Enable JS in Sandboxed Web Preview",
          subtitle = "File access & external navigation remain strictly blocked",
          checked = settings.sandboxWebPreviewJs,
          onCheckedChange = onSandboxWebJsChange,
        )
        Spacer(Modifier.height(6.dp))
        TextButton(onClick = onResetPreferences) {
          Text("Reset Studio Preferences", color = ext.danger)
        }
      }
    }

    item { Spacer(Modifier.height(12.dp)) }
  }
}

@Composable
private fun SettingsSwitchRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
      Text(title, style = MaterialTheme.typography.titleSmall)
      Text(
        subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Switch(checked = checked, onCheckedChange = onCheckedChange)
  }
}
