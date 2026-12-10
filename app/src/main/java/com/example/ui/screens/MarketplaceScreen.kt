package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.ProjectEntity
import com.example.domain.model.MarketplaceItem
import com.example.domain.model.TemplateCategory
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalAppForgeColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MarketplaceScreen(
  items: List<MarketplaceItem>,
  projects: List<ProjectEntity>,
  onBack: () -> Unit,
  onAddToProject: (ProjectEntity, MarketplaceItem) -> Unit,
  onDeleteCustomTemplate: (String) -> Unit,
  onNavigateCreateProject: () -> Unit,
) {
  BackHandler(onBack = onBack)
  val ext = LocalAppForgeColors.current
  var selectedCategory by remember { mutableStateOf<TemplateCategory?>(null) }
  var previewItem by remember { mutableStateOf<MarketplaceItem?>(null) }
  var targetItemForProject by remember { mutableStateOf<MarketplaceItem?>(null) }

  val filtered =
    remember(items, selectedCategory) {
      if (selectedCategory == null) items else items.filter { it.category == selectedCategory }
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("marketplace_screen"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(onClick = onBack) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
        }
        Spacer(Modifier.width(4.dp))
        Column {
          Text("Component & Template Store", style = MaterialTheme.typography.headlineSmall)
          Text(
            "Locally bundled & custom saved UI modules",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    item {
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
          FilterChip(
            selected = selectedCategory == null,
            onClick = { selectedCategory = null },
            label = { Text("All (${items.size})") },
          )
        }
        items(TemplateCategory.entries) { cat ->
          FilterChip(
            selected = selectedCategory == cat,
            onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
            label = { Text(cat.displayName) },
          )
        }
      }
    }

    items(filtered, key = { it.id }) { item ->
      GlassCard(highlighted = !item.isBundled) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            StatusPill(text = item.category.displayName, color = ext.neonSecondary)
            StatusPill(
              text = if (item.isBundled) "Bundled Free" else "Custom Saved",
              color = if (item.isBundled) ext.success else ext.neonPrimary,
            )
          }
          if (!item.isBundled) {
            IconButton(onClick = { onDeleteCustomTemplate(item.id) }) {
              Icon(Icons.Filled.Delete, "Delete template", tint = ext.danger)
            }
          }
        }
        Spacer(Modifier.height(8.dp))
        Text(item.title, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        Text(
          item.description,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          StatusPill(text = item.targetFormat.shortTag, color = ext.neonPrimary)
          item.tags.forEach { tag -> StatusPill(text = tag, color = ext.neonTertiary) }
        }
        Spacer(Modifier.height(12.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = { previewItem = item },
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(12.dp),
          ) {
            Icon(Icons.Filled.Preview, null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Preview")
          }
          Button(
            onClick = { targetItemForProject = item },
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(12.dp),
          ) {
            Icon(Icons.Filled.AddCircle, null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Add to Project")
          }
        }
      }
    }

    item {
      GlassCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Filled.Storefront, null, tint = ext.neonPrimary)
          Spacer(Modifier.width(10.dp))
          Text(
            "All templates above are stored locally inside APPFORGE X. Save your own Visual Designer screens as reusable templates directly from the Designer toolbar.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    item { Spacer(Modifier.height(12.dp)) }
  }

  previewItem?.let { item ->
    AlertDialog(
      onDismissRequest = { previewItem = null },
      title = { Text(item.title) },
      text = {
        LazyColumn(
          modifier = Modifier.fillMaxWidth().height(280.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (item.files.isEmpty()) {
            item {
              Text(
                "Visual Designer layout with ${item.designerNodes.size} node(s).",
                style = MaterialTheme.typography.bodySmall,
              )
            }
          } else {
            items(item.files.entries.toList()) { (path, code) ->
              Text(path, style = MaterialTheme.typography.labelMedium, color = ext.neonPrimary)
              Surface(
                color = ext.codeSurface,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  code,
                  style = MaterialTheme.typography.labelSmall,
                  modifier = Modifier.padding(10.dp),
                )
              }
            }
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            targetItemForProject = item
            previewItem = null
          }
        ) {
          Text("Add to Project")
        }
      },
      dismissButton = { TextButton(onClick = { previewItem = null }) { Text("Close") } },
    )
  }

  targetItemForProject?.let { item ->
    AlertDialog(
      onDismissRequest = { targetItemForProject = null },
      title = { Text("Select Target Project") },
      text = {
        if (projects.isEmpty()) {
          Text("Create a project first before adding marketplace components.")
        } else {
          LazyColumn(
            modifier = Modifier.fillMaxWidth().height(220.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            items(projects, key = { it.id }) { proj ->
              GlassCard(
                cornerRadius = 12.dp,
                contentPadding = PaddingValues(12.dp),
                modifier =
                  Modifier.fillMaxWidth().clickable {
                    onAddToProject(proj, item)
                    targetItemForProject = null
                  },
              ) {
                Text(proj.name, style = MaterialTheme.typography.titleSmall)
                Text(
                  proj.packageId,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      },
      confirmButton = {
        if (projects.isEmpty()) {
          Button(
            onClick = {
              targetItemForProject = null
              onNavigateCreateProject()
            }
          ) {
            Text("Create Project")
          }
        }
      },
      dismissButton = {
        TextButton(onClick = { targetItemForProject = null }) { Text("Cancel") }
      },
    )
  }
}
