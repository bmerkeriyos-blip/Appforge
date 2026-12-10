package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TabletAndroid
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import androidx.compose.ui.unit.sp
import com.example.domain.model.DesignerAlignment
import com.example.domain.model.DesignerComponentType
import com.example.domain.model.DesignerTargetCode
import com.example.domain.model.ProjectFormat
import com.example.domain.model.TemplateCategory
import com.example.domain.model.UiNode
import com.example.service.DesignerCodeGenerator
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalAppForgeColors
import com.example.ui.viewmodel.WorkspaceUiState
import kotlin.math.roundToInt

@Composable
fun VisualDesignerPane(
  state: WorkspaceUiState,
  onAddComponent: (DesignerComponentType) -> Unit,
  onSelectNode: (String?) -> Unit,
  onUpdateNode: ((UiNode) -> UiNode) -> Unit,
  onDeleteNode: () -> Unit,
  onMoveNode: (Int) -> Unit,
  onUndo: () -> Unit,
  onRedo: () -> Unit,
  onExportCode: (DesignerTargetCode) -> Unit,
  onSaveAsTemplate: (title: String, category: TemplateCategory, desc: String, format: ProjectFormat, nodes: List<UiNode>) -> Unit,
) {
  val ext = LocalAppForgeColors.current
  var isTabletPreview by remember { mutableStateOf(false) }
  var showCodePreview by remember { mutableStateOf(false) }
  var selectedTarget by remember { mutableStateOf(DesignerTargetCode.JETPACK_COMPOSE) }
  var showSaveTemplateDialog by remember { mutableStateOf(false) }
  var templateTitle by remember { mutableStateOf("") }
  var templateDesc by remember { mutableStateOf("") }

  val selectedNode = state.designerNodes.firstOrNull { it.id == state.selectedNodeId }

  Column(modifier = Modifier.fillMaxSize().testTag("visual_designer_pane")) {
    // Designer Toolbar
    Surface(color = ext.glassSurfaceStrong, border = BorderStroke(1.dp, ext.glassBorder)) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(onClick = onUndo, enabled = state.canUndoDesigner) {
            Icon(Icons.AutoMirrored.Filled.Undo, "Undo")
          }
          IconButton(onClick = onRedo, enabled = state.canRedoDesigner) {
            Icon(Icons.AutoMirrored.Filled.Redo, "Redo")
          }
          IconButton(onClick = { isTabletPreview = !isTabletPreview }) {
            Icon(
              if (isTabletPreview) Icons.Filled.TabletAndroid else Icons.Filled.PhoneAndroid,
              "Toggle phone/tablet preview",
              tint = ext.neonPrimary,
            )
          }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(onClick = { showSaveTemplateDialog = true }) {
            Icon(Icons.Filled.BookmarkAdd, "Save custom template")
          }
          Button(
            onClick = { showCodePreview = true },
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = ext.neonPrimary,
                contentColor = Color(0xFF05111A),
              ),
            shape = RoundedCornerShape(10.dp),
          ) {
            Icon(Icons.Filled.Code, null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Generate Code", style = MaterialTheme.typography.labelMedium)
          }
        }
      }
    }

    // Component Palette
    LazyRow(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      items(DesignerComponentType.entries) { comp ->
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = ext.glassSurface,
          border = BorderStroke(1.dp, ext.neonPrimary.copy(alpha = 0.35f)),
          modifier =
            Modifier.clip(RoundedCornerShape(12.dp))
              .clickable { onAddComponent(comp) }
              .testTag("palette_${comp.name}"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.Filled.Add, null, tint = ext.neonPrimary, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text(comp.displayName, style = MaterialTheme.typography.labelMedium)
          }
        }
      }
    }

    // Interactive Canvas + Properties Inspector
    LazyColumn(
      modifier = Modifier.weight(1f).fillMaxWidth(),
      contentPadding = PaddingValues(12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Responsive Canvas Preview Frame
      item {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
          GlassCard(
            highlighted = true,
            modifier =
              Modifier.fillMaxWidth()
                .widthIn(max = if (isTabletPreview) 580.dp else 360.dp),
            contentPadding = PaddingValues(14.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              StatusPill(
                text = if (isTabletPreview) "TABLET CANVAS" else "MOBILE CANVAS",
                color = ext.neonPrimary,
              )
              Text(
                "${state.designerNodes.size} component(s)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Spacer(Modifier.height(12.dp))
            if (state.designerNodes.isEmpty()) {
              Text(
                "Tap components in the palette above to build your screen.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            } else {
              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                state.designerNodes.forEach { node ->
                  DesignerCanvasNode(
                    node = node,
                    isSelected = node.id == state.selectedNodeId,
                    onClick = { onSelectNode(node.id) },
                  )
                }
              }
            }
          }
        }
      }

      // Component Hierarchy & Selected Properties Editor
      if (selectedNode != null) {
        item {
          GlassCard(highlighted = true) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column {
                Text("Inspector • ${selectedNode.type.displayName}", style = MaterialTheme.typography.titleMedium)
                Text(
                  "ID: ${selectedNode.id}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Row {
                IconButton(onClick = { onMoveNode(-1) }) {
                  Icon(Icons.Filled.ArrowUpward, "Move up")
                }
                IconButton(onClick = { onMoveNode(1) }) {
                  Icon(Icons.Filled.ArrowDownward, "Move down")
                }
                IconButton(onClick = onDeleteNode) {
                  Icon(Icons.Filled.Delete, "Remove component", tint = ext.danger)
                }
              }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
              value = selectedNode.label,
              onValueChange = { v -> onUpdateNode { it.copy(label = v) } },
              label = { Text("Component Name") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
              value = selectedNode.textValue,
              onValueChange = { v -> onUpdateNode { it.copy(textValue = v) } },
              label = { Text("Text / Content") },
              modifier = Modifier.fillMaxWidth(),
            )
            if (selectedNode.type == DesignerComponentType.TEXT_FIELD) {
              Spacer(Modifier.height(8.dp))
              OutlinedTextField(
                value = selectedNode.hintValue,
                onValueChange = { v -> onUpdateNode { it.copy(hintValue = v) } },
                label = { Text("Placeholder Hint") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
              )
            }
            Spacer(Modifier.height(10.dp))
            Text("Alignment", style = MaterialTheme.typography.labelMedium)
            Row(
              modifier = Modifier.horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              DesignerAlignment.entries.forEach { align ->
                FilterChip(
                  selected = selectedNode.alignment == align,
                  onClick = { onUpdateNode { it.copy(alignment = align) } },
                  label = { Text(align.label) },
                )
              }
            }
            Spacer(Modifier.height(8.dp))
            Text("Padding: ${selectedNode.paddingDp} dp", style = MaterialTheme.typography.labelSmall)
            Slider(
              value = selectedNode.paddingDp.toFloat(),
              onValueChange = { v -> onUpdateNode { it.copy(paddingDp = v.roundToInt()) } },
              valueRange = 4f..32f,
            )
            Text("Corner Radius: ${selectedNode.cornerRadiusDp} dp", style = MaterialTheme.typography.labelSmall)
            Slider(
              value = selectedNode.cornerRadiusDp.toFloat(),
              onValueChange = { v -> onUpdateNode { it.copy(cornerRadiusDp = v.roundToInt()) } },
              valueRange = 0f..32f,
            )
            Text("Font Size: ${selectedNode.fontSizeSp} sp", style = MaterialTheme.typography.labelSmall)
            Slider(
              value = selectedNode.fontSizeSp.toFloat(),
              onValueChange = { v -> onUpdateNode { it.copy(fontSizeSp = v.roundToInt()) } },
              valueRange = 11f..28f,
            )
          }
        }
      }
    }
  }

  if (showCodePreview) {
    val pkg = state.project?.packageId ?: "com.appforge.sample"
    val previewCode =
      remember(state.designerNodes, selectedTarget, pkg) {
        DesignerCodeGenerator.generateCode(state.designerNodes, selectedTarget, pkg)
      }
    AlertDialog(
      onDismissRequest = { showCodePreview = false },
      title = { Text("Generated UI Source") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(DesignerTargetCode.entries) { target ->
              FilterChip(
                selected = selectedTarget == target,
                onClick = { selectedTarget = target },
                label = { Text(target.label) },
              )
            }
          }
          Surface(
            color = ext.codeSurface,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(260.dp),
          ) {
            LazyColumn(contentPadding = PaddingValues(10.dp)) {
              item {
                Text(
                  text = previewCode,
                  style = MaterialTheme.typography.labelSmall,
                )
              }
            }
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onExportCode(selectedTarget)
            showCodePreview = false
          }
        ) {
          Text("Write to Project")
        }
      },
      dismissButton = { TextButton(onClick = { showCodePreview = false }) { Text("Close") } },
    )
  }

  if (showSaveTemplateDialog) {
    AlertDialog(
      onDismissRequest = { showSaveTemplateDialog = false },
      title = { Text("Save Custom Template") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = templateTitle,
            onValueChange = { templateTitle = it },
            label = { Text("Template Title") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = templateDesc,
            onValueChange = { templateDesc = it },
            label = { Text("Description") },
            modifier = Modifier.fillMaxWidth(),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            val fmt =
              state.project?.let { ProjectFormat.fromName(it.formatName) }
                ?: ProjectFormat.ANDROID_KOTLIN_GRADLE
            onSaveAsTemplate(
              templateTitle.ifBlank { "Custom UI Layout" },
              TemplateCategory.GLASSMORPHISM,
              templateDesc.ifBlank { "Saved from APPFORGE X Visual Designer" },
              fmt,
              state.designerNodes,
            )
            templateTitle = ""
            templateDesc = ""
            showSaveTemplateDialog = false
          }
        ) {
          Text("Save")
        }
      },
      dismissButton = {
        TextButton(onClick = { showSaveTemplateDialog = false }) { Text("Cancel") }
      },
    )
  }
}

@Composable
private fun DesignerCanvasNode(
  node: UiNode,
  isSelected: Boolean,
  onClick: () -> Unit,
) {
  val ext = LocalAppForgeColors.current
  val borderColor = if (isSelected) ext.neonPrimary else ext.glassBorder
  val widthMod =
    when (node.alignment) {
      DesignerAlignment.STRETCH -> Modifier.fillMaxWidth()
      else -> Modifier
    }

  Surface(
    modifier = widthMod.clip(RoundedCornerShape(node.cornerRadiusDp.dp)).clickable(onClick = onClick),
    shape = RoundedCornerShape(node.cornerRadiusDp.dp),
    color =
      if (node.type == DesignerComponentType.BUTTON) ext.neonPrimary
      else ext.glassSurfaceStrong,
    border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor),
  ) {
    Box(modifier = Modifier.padding(node.paddingDp.dp)) {
      when (node.type) {
        DesignerComponentType.BUTTON ->
          Text(
            text = node.textValue.ifBlank { node.label },
            color = Color(0xFF06121C),
            fontSize = node.fontSizeSp.sp,
            style = MaterialTheme.typography.titleSmall,
          )
        DesignerComponentType.TEXT_FIELD ->
          Column {
            Text(node.label, style = MaterialTheme.typography.labelSmall, color = ext.neonPrimary)
            Spacer(Modifier.height(4.dp))
            Box(
              modifier =
                Modifier.fillMaxWidth()
                  .background(ext.codeSurface, RoundedCornerShape(8.dp))
                  .padding(10.dp)
            ) {
              Text(
                node.hintValue.ifBlank { "Input placeholder..." },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        DesignerComponentType.TEXT_LABEL ->
          Text(
            text = node.textValue.ifBlank { node.label },
            fontSize = node.fontSizeSp.sp,
            style = MaterialTheme.typography.titleMedium,
          )
        DesignerComponentType.IMAGE ->
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Image, null, tint = ext.neonSecondary, modifier = Modifier.size(28.dp))
            Spacer(Modifier.width(10.dp))
            Text("Media Frame • ${node.label}", style = MaterialTheme.typography.bodySmall)
          }
        DesignerComponentType.NAV_BAR ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
          ) {
            Icon(Icons.Filled.Home, null, tint = ext.neonPrimary)
            Icon(Icons.Filled.Code, null)
            Icon(Icons.Filled.Settings, null)
          }
        DesignerComponentType.LIST_VIEW ->
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            val entries =
              node.textValue.split(",").map { it.trim() }.filter { it.isNotEmpty() }.ifEmpty {
                listOf("Row 1", "Row 2")
              }
            entries.forEach { entry ->
              Text("• $entry", style = MaterialTheme.typography.bodySmall)
            }
          }
        DesignerComponentType.DIALOG_PREVIEW ->
          Column {
            Text(node.label, style = MaterialTheme.typography.titleSmall, color = ext.neonPrimary)
            Text(node.textValue.ifBlank { "Modal preview body" }, style = MaterialTheme.typography.bodySmall)
          }
        DesignerComponentType.CONTAINER,
        DesignerComponentType.SCROLL_CONTAINER,
        DesignerComponentType.CARD ->
          Column {
            Text(node.label, style = MaterialTheme.typography.labelSmall, color = ext.neonSecondary)
            if (node.textValue.isNotBlank()) {
              Spacer(Modifier.height(4.dp))
              Text(node.textValue, fontSize = node.fontSizeSp.sp, style = MaterialTheme.typography.bodySmall)
            }
          }
      }
    }
  }
}
