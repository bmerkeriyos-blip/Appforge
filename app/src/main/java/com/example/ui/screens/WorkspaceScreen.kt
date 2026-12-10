package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DesignServices
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ProjectEntity
import com.example.domain.model.BuildOutputType
import com.example.domain.model.BuildVariant
import com.example.domain.model.DesignerTargetCode
import com.example.domain.model.ProjectFormat
import com.example.domain.model.StudioSettings
import com.example.domain.model.TemplateCategory
import com.example.domain.model.UiNode
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalAppForgeColors
import com.example.ui.viewmodel.WorkspaceUiState
import com.example.ui.viewmodel.WorkspaceViewModel

@Composable
fun WorkspaceScreen(
  projectId: String,
  workspaceViewModel: WorkspaceViewModel,
  state: WorkspaceUiState,
  settings: StudioSettings,
  onBack: () -> Unit,
  onExportZip: (ProjectEntity) -> Unit,
  onStartBuild: (ProjectEntity, BuildVariant, BuildOutputType) -> Unit,
  onOpenBuildCenter: () -> Unit,
  onSaveCustomTemplate: (String, TemplateCategory, String, ProjectFormat, List<UiNode>) -> Unit,
) {
  val ext = LocalAppForgeColors.current
  var selectedTab by rememberSaveable { mutableIntStateOf(0) }

  LaunchedEffect(projectId) {
    workspaceViewModel.loadProject(projectId)
  }

  BackHandler {
    workspaceViewModel.saveAllDirtyFiles(silent = true)
    onBack()
  }

  val project = state.project
  Column(modifier = Modifier.fillMaxSize().testTag("workspace_screen")) {
    Surface(
      color = ext.glassSurfaceStrong,
      border = BorderStroke(1.dp, ext.glassBorder),
    ) {
      Column {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            IconButton(
              onClick = {
                workspaceViewModel.saveAllDirtyFiles(silent = true)
                onBack()
              }
            ) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = project?.name ?: "Loading Workspace...",
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              if (project != null) {
                val fmt = ProjectFormat.fromName(project.formatName)
                Text(
                  text = "${fmt.shortTag} • ${project.packageId}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
          if (project != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              StatusPill(
                text = if (project.errorCount > 0) "${project.errorCount} Err" else "Valid",
                color = if (project.errorCount > 0) ext.danger else ext.success,
              )
              Spacer(Modifier.width(4.dp))
              IconButton(onClick = { onExportZip(project) }) {
                Icon(Icons.Filled.Archive, contentDescription = "Export ZIP")
              }
            }
          }
        }

        TabRow(selectedTabIndex = selectedTab) {
          Tab(
            selected = selectedTab == 0,
            onClick = { selectedTab = 0 },
            text = { Text("Code", maxLines = 1) },
            icon = { Icon(Icons.Filled.Code, null, modifier = Modifier.size(18.dp)) },
          )
          Tab(
            selected = selectedTab == 1,
            onClick = { selectedTab = 1 },
            text = { Text("Designer", maxLines = 1) },
            icon = { Icon(Icons.Filled.DesignServices, null, modifier = Modifier.size(18.dp)) },
          )
          Tab(
            selected = selectedTab == 2,
            onClick = { selectedTab = 2 },
            text = { Text("Lab & Build", maxLines = 1) },
            icon = { Icon(Icons.Filled.BugReport, null, modifier = Modifier.size(18.dp)) },
          )
        }
      }
    }

    when (selectedTab) {
      0 ->
        CodeStudioPane(
          state = state,
          settings = settings,
          onOpenFile = workspaceViewModel::openFile,
          onSelectTab = workspaceViewModel::selectTab,
          onCloseTab = workspaceViewModel::closeTab,
          onUpdateContent = workspaceViewModel::updateActiveContent,
          onSaveFile = workspaceViewModel::saveActiveFile,
          onFormatFile = workspaceViewModel::formatActiveFile,
          onCreateFileOrFolder = workspaceViewModel::createFileOrFolder,
          onDeleteFile = workspaceViewModel::deleteFile,
          onSearchProject = workspaceViewModel::searchInProject,
          onReplaceInFile = workspaceViewModel::replaceInActiveFile,
        )
      1 ->
        VisualDesignerPane(
          state = state,
          onAddComponent = workspaceViewModel::addDesignerComponent,
          onSelectNode = workspaceViewModel::selectDesignerNode,
          onUpdateNode = workspaceViewModel::updateSelectedDesignerNode,
          onDeleteNode = workspaceViewModel::deleteSelectedDesignerNode,
          onMoveNode = workspaceViewModel::moveSelectedDesignerNode,
          onUndo = workspaceViewModel::undoDesigner,
          onRedo = workspaceViewModel::redoDesigner,
          onExportCode = { target: DesignerTargetCode ->
            workspaceViewModel.exportDesignerToProject(target)
            selectedTab = 0
          },
          onSaveAsTemplate = onSaveCustomTemplate,
        )
      2 ->
        TestingLabPane(
          state = state,
          settings = settings,
          onRunDiagnostics = workspaceViewModel::runDiagnostics,
          onOpenDiagnosticFile = { path ->
            workspaceViewModel.openFile(path)
            selectedTab = 0
          },
          onStartBuild = onStartBuild,
          onOpenBuildCenter = onOpenBuildCenter,
        )
    }
  }
}
