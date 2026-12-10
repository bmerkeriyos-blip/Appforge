package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.PlatformCategory
import com.example.domain.model.ProjectFormat
import com.example.service.ImportResult
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatByteSize
import com.example.ui.theme.LocalAppForgeColors

@Composable
fun CreateProjectScreen(
  lastImportReport: ImportResult?,
  onDismissImportReport: () -> Unit,
  onCreateProject: (name: String, format: ProjectFormat, packageId: String) -> Unit,
  onImportArchiveOrFile: () -> Unit,
  onImportFolder: () -> Unit,
  onOpenMarketplace: () -> Unit,
  onOpenImportedProject: (String) -> Unit,
) {
  val ext = LocalAppForgeColors.current
  var projectName by remember { mutableStateOf("PulseApp") }
  var packageId by remember { mutableStateOf("com.appforge.pulseapp") }
  var selectedCategory by remember { mutableStateOf(PlatformCategory.NATIVE_ANDROID) }
  var selectedFormat by remember { mutableStateOf(ProjectFormat.ANDROID_KOTLIN_GRADLE) }

  val categoryFormats =
    remember(selectedCategory) {
      ProjectFormat.entries.filter { it.category == selectedCategory }
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("create_screen"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item {
      Column {
        Text("Create & Import", style = MaterialTheme.typography.headlineMedium)
        Text(
          "Scaffold multi-platform workspaces or import existing archives & folders",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    // Import Report Card if user just imported a project
    if (lastImportReport != null) {
      item {
        GlassCard(highlighted = true) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            StatusPill(
              text = "IMPORTED • ${lastImportReport.detectedFormat.shortTag}",
              color = ext.success,
              icon = Icons.Filled.CheckCircle,
            )
            TextButton(onClick = onDismissImportReport) { Text("Dismiss") }
          }
          Spacer(Modifier.height(6.dp))
          Text(lastImportReport.projectName, style = MaterialTheme.typography.titleLarge)
          Text(
            "Detected Format: ${lastImportReport.detectedFormat.displayName}\nPackage ID: ${lastImportReport.detectedPackageId}\nFiles: ${lastImportReport.fileCount} (${formatByteSize(lastImportReport.totalBytes)})",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          if (lastImportReport.warnings.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            lastImportReport.warnings.forEach { w ->
              Text("• $w", style = MaterialTheme.typography.labelSmall, color = ext.warning)
            }
          }
          Spacer(Modifier.height(10.dp))
          Button(
            onClick = { onOpenImportedProject(lastImportReport.projectId) },
            colors =
              ButtonDefaults.buttonColors(
                containerColor = ext.neonPrimary,
                contentColor = Color(0xFF05111A),
              ),
          ) {
            Text("Open Imported Project")
          }
        }
      }
    }

    // Import Existing Project Card
    item {
      GlassCard {
        SectionHeader(
          title = "Import Existing Project",
          subtitle = "ZIP, MIT App Inventor .aia, Android folders, or source files",
        )
        Spacer(Modifier.height(12.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = onImportArchiveOrFile,
            modifier = Modifier.weight(1f).testTag("import_archive_btn"),
            shape = RoundedCornerShape(14.dp),
          ) {
            Icon(Icons.Filled.Archive, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("ZIP / AIA / File", maxLines = 1)
          }
          OutlinedButton(
            onClick = onImportFolder,
            modifier = Modifier.weight(1f).testTag("import_folder_btn"),
            shape = RoundedCornerShape(14.dp),
          ) {
            Icon(Icons.Filled.FolderOpen, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Project Folder", maxLines = 1)
          }
        }
        Spacer(Modifier.height(8.dp))
        Text(
          "Archives are extracted with Zip-Slip path traversal protection and original archives are preserved for lossless re-export.",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    // Create New Project Form
    item {
      GlassCard(highlighted = true) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Create New Project", style = MaterialTheme.typography.titleLarge)
          TextButton(onClick = onOpenMarketplace) {
            Icon(Icons.Filled.Storefront, null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Templates")
          }
        }
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
          value = projectName,
          onValueChange = {
            projectName = it
            val slug = it.lowercase().replace(Regex("[^a-z0-9]"), "").ifBlank { "app" }
            packageId = "com.appforge.$slug"
          },
          label = { Text("Project Name") },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().testTag("create_project_name_input"),
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
          value = packageId,
          onValueChange = { packageId = it },
          label = { Text("Package / Application ID") },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().testTag("create_package_id_input"),
        )
        Spacer(Modifier.height(14.dp))
        Text("Platform Category", style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(6.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(PlatformCategory.entries) { cat ->
            FilterChip(
              selected = selectedCategory == cat,
              onClick = {
                selectedCategory = cat
                selectedFormat = ProjectFormat.entries.first { it.category == cat }
              },
              label = { Text(cat.displayName) },
            )
          }
        }
        Spacer(Modifier.height(12.dp))
        Text("Project Format", style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          categoryFormats.forEach { format ->
            val isSelected = selectedFormat == format
            GlassCard(
              highlighted = isSelected,
              cornerRadius = 14.dp,
              contentPadding = PaddingValues(12.dp),
              onClick = { selectedFormat = format },
            ) {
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
                    Icons.Filled.Code,
                    null,
                    tint = if (isSelected) ext.neonPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(Modifier.width(8.dp))
                  Column {
                    Text(format.displayName, style = MaterialTheme.typography.titleSmall)
                    Text(
                      format.description,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
                Spacer(Modifier.width(8.dp))
                StatusPill(
                  text = if (format.supportsLocalBuild) "On-Device Build" else "Edit + Export",
                  color = if (format.supportsLocalBuild) ext.success else ext.neonSecondary,
                )
              }
            }
          }
        }
        Spacer(Modifier.height(16.dp))
        Button(
          onClick = { onCreateProject(projectName, selectedFormat, packageId) },
          modifier = Modifier.fillMaxWidth().height(50.dp).testTag("create_project_submit_btn"),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = ext.neonPrimary,
              contentColor = Color(0xFF05111A),
            ),
          shape = RoundedCornerShape(14.dp),
        ) {
          Icon(Icons.Filled.AddCircle, null)
          Spacer(Modifier.width(8.dp))
          Text("Create ${selectedFormat.shortTag} Workspace")
        }
      }
    }

    item { Spacer(Modifier.height(12.dp)) }
  }
}
