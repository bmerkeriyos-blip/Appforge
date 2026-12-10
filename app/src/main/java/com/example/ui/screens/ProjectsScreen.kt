package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ProjectEntity
import com.example.domain.model.PlatformCategory
import com.example.domain.model.ProjectFormat
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.components.formatByteSize
import com.example.ui.theme.LocalAppForgeColors

enum class ProjectSortOrder(val label: String) {
  RECENT("Recent"),
  NAME("Name"),
  SIZE("Size"),
}

@Composable
fun ProjectsScreen(
  projects: List<ProjectEntity>,
  hasOriginalArchive: (String) -> Boolean,
  onOpenProject: (String) -> Unit,
  onToggleFavorite: (ProjectEntity) -> Unit,
  onRenameProject: (ProjectEntity, String) -> Unit,
  onDuplicateProject: (ProjectEntity) -> Unit,
  onDeleteProject: (ProjectEntity) -> Unit,
  onExportModifiedZip: (ProjectEntity) -> Unit,
  onExportOriginalArchive: (ProjectEntity) -> Unit,
  onNavigateCreate: () -> Unit,
  onTriggerImport: () -> Unit,
) {
  val ext = LocalAppForgeColors.current
  var query by remember { mutableStateOf("") }
  var onlyFavorites by remember { mutableStateOf(false) }
  var selectedCategory by remember { mutableStateOf<PlatformCategory?>(null) }
  var sortOrder by remember { mutableStateOf(ProjectSortOrder.RECENT) }

  var renameTarget by remember { mutableStateOf<ProjectEntity?>(null) }
  var renameText by remember { mutableStateOf("") }
  var deleteTarget by remember { mutableStateOf<ProjectEntity?>(null) }

  val filtered =
    remember(projects, query, onlyFavorites, selectedCategory, sortOrder) {
      projects
        .filter { p ->
          val fmt = ProjectFormat.fromName(p.formatName)
          val matchesQuery =
            query.isBlank() ||
              p.name.contains(query, ignoreCase = true) ||
              p.packageId.contains(query, ignoreCase = true) ||
              fmt.displayName.contains(query, ignoreCase = true)
          val matchesFav = !onlyFavorites || p.isFavorite
          val matchesCat = selectedCategory == null || fmt.category == selectedCategory
          matchesQuery && matchesFav && matchesCat
        }
        .let { list ->
          when (sortOrder) {
            ProjectSortOrder.RECENT -> list.sortedByDescending { it.lastOpenedAt }
            ProjectSortOrder.NAME -> list.sortedBy { it.name.lowercase() }
            ProjectSortOrder.SIZE -> list.sortedByDescending { it.totalSizeBytes }
          }
        }
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("projects_screen"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Project Library", style = MaterialTheme.typography.headlineMedium)
        OutlinedTextField(
          value = query,
          onValueChange = { query = it },
          placeholder = { Text("Search projects, package IDs, or formats...") },
          leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
          singleLine = true,
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth().testTag("projects_search_input"),
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          item {
            FilterChip(
              selected = onlyFavorites,
              onClick = { onlyFavorites = !onlyFavorites },
              label = { Text("Favorites") },
              leadingIcon = { Icon(Icons.Filled.Star, null, modifier = Modifier.size(16.dp)) },
            )
          }
          items(PlatformCategory.entries) { cat ->
            FilterChip(
              selected = selectedCategory == cat,
              onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
              label = { Text(cat.displayName) },
            )
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          ProjectSortOrder.entries.forEach { order ->
            FilterChip(
              selected = sortOrder == order,
              onClick = { sortOrder = order },
              label = { Text("Sort: ${order.label}") },
            )
          }
        }
      }
    }

    if (filtered.isEmpty()) {
      item {
        GlassCard {
          Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Image(
              painter = painterResource(id = R.drawable.img_studio_blueprint_1796853336175),
              contentDescription = "Empty projects library",
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(16.dp)),
            )
            Spacer(Modifier.height(12.dp))
            Text(
              if (projects.isEmpty()) "No Projects Stored Yet" else "No Matching Projects",
              style = MaterialTheme.typography.titleLarge,
            )
            Spacer(Modifier.height(6.dp))
            Text(
              "Create a multi-platform project or import a ZIP, .aia archive, folder, or source file.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              Button(onClick = onNavigateCreate) { Text("Create Project") }
              OutlinedButton(onClick = onTriggerImport) { Text("Import Archive") }
            }
          }
        }
      }
    } else {
      items(filtered, key = { it.id }) { project ->
        ProjectLibraryCard(
          project = project,
          hasOriginal = hasOriginalArchive(project.id),
          onOpen = { onOpenProject(project.id) },
          onToggleFavorite = { onToggleFavorite(project) },
          onRequestRename = {
            renameTarget = project
            renameText = project.name
          },
          onDuplicate = { onDuplicateProject(project) },
          onExportZip = { onExportModifiedZip(project) },
          onExportOriginal = { onExportOriginalArchive(project) },
          onRequestDelete = { deleteTarget = project },
        )
      }
    }
    item { Spacer(Modifier.height(12.dp)) }
  }

  renameTarget?.let { target ->
    AlertDialog(
      onDismissRequest = { renameTarget = null },
      title = { Text("Rename Project") },
      text = {
        OutlinedTextField(
          value = renameText,
          onValueChange = { renameText = it },
          label = { Text("Project Name") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onRenameProject(target, renameText)
            renameTarget = null
          }
        ) {
          Text("Save")
        }
      },
      dismissButton = { TextButton(onClick = { renameTarget = null }) { Text("Cancel") } },
    )
  }

  deleteTarget?.let { target ->
    AlertDialog(
      onDismissRequest = { deleteTarget = null },
      title = { Text("Delete '${target.name}'?") },
      text = {
        Text(
          "This permanently removes ${target.fileCount} local file(s) from APPFORGE X storage."
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onDeleteProject(target)
            deleteTarget = null
          }
        ) {
          Text("Delete")
        }
      },
      dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Cancel") } },
    )
  }
}

@Composable
private fun ProjectLibraryCard(
  project: ProjectEntity,
  hasOriginal: Boolean,
  onOpen: () -> Unit,
  onToggleFavorite: () -> Unit,
  onRequestRename: () -> Unit,
  onDuplicate: () -> Unit,
  onExportZip: () -> Unit,
  onExportOriginal: () -> Unit,
  onRequestDelete: () -> Unit,
) {
  val ext = LocalAppForgeColors.current
  val format = ProjectFormat.fromName(project.formatName)
  var menuOpen by remember { mutableStateOf(false) }

  GlassCard(onClick = onOpen, modifier = Modifier.testTag("project_card_${project.id}")) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        StatusPill(text = format.shortTag, color = ext.neonPrimary)
        StatusPill(
          text = if (project.errorCount > 0) "${project.errorCount} Err" else "Clean",
          color = if (project.errorCount > 0) ext.danger else ext.success,
        )
      }
      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onToggleFavorite) {
          Icon(
            imageVector = if (project.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
            contentDescription = "Toggle favorite",
            tint = if (project.isFavorite) ext.neonSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Box {
          IconButton(onClick = { menuOpen = true }) {
            Icon(Icons.Filled.MoreVert, contentDescription = "Project actions")
          }
          DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(
              text = { Text("Open in Studio") },
              leadingIcon = { Icon(Icons.Filled.FolderOpen, null) },
              onClick = {
                menuOpen = false
                onOpen()
              },
            )
            DropdownMenuItem(
              text = { Text("Rename") },
              leadingIcon = { Icon(Icons.Filled.Edit, null) },
              onClick = {
                menuOpen = false
                onRequestRename()
              },
            )
            DropdownMenuItem(
              text = { Text("Duplicate") },
              leadingIcon = { Icon(Icons.Filled.ContentCopy, null) },
              onClick = {
                menuOpen = false
                onDuplicate()
              },
            )
            DropdownMenuItem(
              text = { Text("Export Modified ZIP") },
              leadingIcon = { Icon(Icons.Filled.Archive, null) },
              onClick = {
                menuOpen = false
                onExportZip()
              },
            )
            if (hasOriginal) {
              DropdownMenuItem(
                text = { Text("Export Original Archive") },
                leadingIcon = { Icon(Icons.Filled.Archive, null) },
                onClick = {
                  menuOpen = false
                  onExportOriginal()
                },
              )
            }
            DropdownMenuItem(
              text = { Text("Delete") },
              leadingIcon = { Icon(Icons.Filled.Delete, null, tint = ext.danger) },
              onClick = {
                menuOpen = false
                onRequestDelete()
              },
            )
          }
        }
      }
    }
    Spacer(Modifier.height(6.dp))
    Text(
      project.name,
      style = MaterialTheme.typography.titleLarge,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Text(
      "${format.displayName} • ${project.packageId}",
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Spacer(Modifier.height(10.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        "${project.fileCount} files • ${formatByteSize(project.totalSizeBytes)}",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        "Open Studio →",
        style = MaterialTheme.typography.labelMedium,
        color = ext.neonPrimary,
        modifier = Modifier.clickable(onClick = onOpen),
      )
    }
  }
}
