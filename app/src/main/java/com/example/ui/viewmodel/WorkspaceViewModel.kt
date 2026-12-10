package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.ProjectEntity
import com.example.data.repository.StudioRepository
import com.example.domain.model.CodeLanguage
import com.example.domain.model.DesignerAlignment
import com.example.domain.model.DesignerComponentType
import com.example.domain.model.DesignerTargetCode
import com.example.domain.model.DiagnosticIssue
import com.example.domain.model.ProjectFileNode
import com.example.domain.model.SearchHit
import com.example.domain.model.UiNode
import com.example.service.DesignerCodeGenerator
import com.example.service.SyntaxHighlighter
import java.util.UUID
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OpenFileTab(
  val relativePath: String,
  val fileName: String,
  val language: CodeLanguage,
  val content: String,
  val isDirty: Boolean = false,
  val cursorIndex: Int = 0,
)

data class WorkspaceUiState(
  val project: ProjectEntity? = null,
  val fileTree: List<ProjectFileNode> = emptyList(),
  val openTabs: List<OpenFileTab> = emptyList(),
  val activeTabPath: String? = null,
  val searchQuery: String = "",
  val searchHits: List<SearchHit> = emptyList(),
  val diagnostics: List<DiagnosticIssue> = emptyList(),
  val isRunningDiagnostics: Boolean = false,
  val designerNodes: List<UiNode> = defaultStarterNodes(),
  val selectedNodeId: String? = null,
  val canUndoDesigner: Boolean = false,
  val canRedoDesigner: Boolean = false,
  val workspaceMessage: String? = null,
) {
  val activeTab: OpenFileTab?
    get() = openTabs.firstOrNull { it.relativePath == activeTabPath }
}

private fun defaultStarterNodes(): List<UiNode> =
  listOf(
    UiNode(
      id = "node_header",
      type = DesignerComponentType.TEXT_LABEL,
      label = "Screen Title",
      textValue = "APPFORGE X Screen",
      fontSizeSp = 22,
      paddingDp = 8,
    ),
    UiNode(
      id = "node_card",
      type = DesignerComponentType.CARD,
      label = "Primary Panel",
      textValue = "Modular frosted surface ready for customization.",
      paddingDp = 14,
      cornerRadiusDp = 18,
    ),
    UiNode(
      id = "node_input",
      type = DesignerComponentType.TEXT_FIELD,
      label = "Input Field",
      hintValue = "Enter workspace identifier...",
    ),
    UiNode(
      id = "node_cta",
      type = DesignerComponentType.BUTTON,
      label = "Primary Button",
      textValue = "Execute Action",
      cornerRadiusDp = 14,
    ),
  )

class WorkspaceViewModel(private val repository: StudioRepository) : ViewModel() {

  private val _uiState = MutableStateFlow(WorkspaceUiState())
  val uiState: StateFlow<WorkspaceUiState> = _uiState.asStateFlow()

  private val undoStack = ArrayDeque<List<UiNode>>()
  private val redoStack = ArrayDeque<List<UiNode>>()
  private var autosaveJob: Job? = null

  fun clearMessage() {
    _uiState.update { it.copy(workspaceMessage = null) }
  }

  fun loadProject(projectId: String) {
    viewModelScope.launch {
      val project = repository.getProject(projectId) ?: return@launch
      repository.touchProjectOpened(projectId)
      val tree = repository.listFiles(project.rootPath)
      val firstEditable =
        tree.firstOrNull {
          !it.isDirectory &&
            (it.name.endsWith(".kt") ||
              it.name.endsWith(".java") ||
              it.name.endsWith(".html") ||
              it.name.endsWith(".xml") ||
              it.name.endsWith(".scm") ||
              it.name.endsWith(".dart"))
        } ?: tree.firstOrNull { !it.isDirectory }

      val initialTabs =
        if (firstEditable != null) {
          val text = repository.readFile(project.rootPath, firstEditable.relativePath)
          listOf(
            OpenFileTab(
              relativePath = firstEditable.relativePath,
              fileName = firstEditable.name,
              language = firstEditable.language,
              content = text,
            )
          )
        } else {
          emptyList()
        }

      _uiState.update {
        it.copy(
          project = project,
          fileTree = tree,
          openTabs = initialTabs,
          activeTabPath = firstEditable?.relativePath,
          searchHits = emptyList(),
        )
      }
      runDiagnostics()
    }
  }

  fun refreshFiles() {
    val proj = _uiState.value.project ?: return
    viewModelScope.launch {
      val refreshed = repository.refreshProjectStats(proj)
      val tree = repository.listFiles(refreshed.rootPath)
      _uiState.update { it.copy(project = refreshed, fileTree = tree) }
    }
  }

  fun openFile(relativePath: String) {
    val proj = _uiState.value.project ?: return
    val existing = _uiState.value.openTabs.firstOrNull { it.relativePath == relativePath }
    if (existing != null) {
      _uiState.update { it.copy(activeTabPath = relativePath) }
      return
    }
    viewModelScope.launch {
      val text = repository.readFile(proj.rootPath, relativePath)
      val name = relativePath.substringAfterLast('/')
      val tab =
        OpenFileTab(
          relativePath = relativePath,
          fileName = name,
          language = CodeLanguage.fromFileName(name),
          content = text,
        )
      _uiState.update {
        it.copy(
          openTabs = it.openTabs + tab,
          activeTabPath = relativePath,
        )
      }
    }
  }

  fun selectTab(relativePath: String) {
    _uiState.update { it.copy(activeTabPath = relativePath) }
  }

  fun closeTab(relativePath: String) {
    _uiState.update { state ->
      val remaining = state.openTabs.filterNot { it.relativePath == relativePath }
      val nextActive =
        if (state.activeTabPath == relativePath) remaining.lastOrNull()?.relativePath
        else state.activeTabPath
      state.copy(openTabs = remaining, activeTabPath = nextActive)
    }
  }

  fun updateActiveContent(newContent: String, cursorIndex: Int) {
    val activePath = _uiState.value.activeTabPath ?: return
    _uiState.update { state ->
      state.copy(
        openTabs =
          state.openTabs.map { tab ->
            if (tab.relativePath == activePath) {
              tab.copy(content = newContent, isDirty = true, cursorIndex = cursorIndex)
            } else {
              tab
            }
          }
      )
    }
    scheduleAutosave()
  }

  private fun scheduleAutosave() {
    autosaveJob?.cancel()
    autosaveJob =
      viewModelScope.launch {
        val settings = repository.settingsFlow.first()
        if (!settings.autosaveEnabled) return@launch
        delay(settings.autosaveIntervalSec * 1000L)
        saveAllDirtyFiles(silent = true)
      }
  }

  fun saveActiveFile() {
    val proj = _uiState.value.project ?: return
    val tab = _uiState.value.activeTab ?: return
    viewModelScope.launch {
      val ok = repository.writeFile(proj, tab.relativePath, tab.content)
      if (ok) {
        _uiState.update { state ->
          state.copy(
            openTabs =
              state.openTabs.map {
                if (it.relativePath == tab.relativePath) it.copy(isDirty = false) else it
              },
            workspaceMessage = "Saved ${tab.fileName}",
          )
        }
        runDiagnostics()
      }
    }
  }

  fun saveAllDirtyFiles(silent: Boolean = false) {
    val proj = _uiState.value.project ?: return
    val dirtyTabs = _uiState.value.openTabs.filter { it.isDirty }
    if (dirtyTabs.isEmpty()) return
    viewModelScope.launch {
      dirtyTabs.forEach { tab -> repository.writeFile(proj, tab.relativePath, tab.content) }
      _uiState.update { state ->
        state.copy(
          openTabs = state.openTabs.map { it.copy(isDirty = false) },
          workspaceMessage = if (silent) null else "Autosaved ${dirtyTabs.size} file(s)",
        )
      }
    }
  }

  fun formatActiveFile() {
    val tab = _uiState.value.activeTab ?: return
    val (formatted, supported) = SyntaxHighlighter.formatCode(tab.content, tab.language)
    if (!supported) {
      _uiState.update {
        it.copy(workspaceMessage = "Formatting not supported for ${tab.language.label}")
      }
      return
    }
    updateActiveContent(formatted, 0)
    _uiState.update { it.copy(workspaceMessage = "Formatted ${tab.fileName}") }
  }

  fun replaceInActiveFile(find: String, replacement: String, replaceAll: Boolean) {
    val tab = _uiState.value.activeTab ?: return
    if (find.isEmpty()) return
    val updated =
      if (replaceAll) tab.content.replace(find, replacement)
      else tab.content.replaceFirst(find, replacement)
    if (updated != tab.content) {
      updateActiveContent(updated, 0)
      _uiState.update { it.copy(workspaceMessage = "Updated text in ${tab.fileName}") }
    } else {
      _uiState.update { it.copy(workspaceMessage = "No matches for '$find'") }
    }
  }

  fun createFileOrFolder(relativePath: String, isDirectory: Boolean) {
    val proj = _uiState.value.project ?: return
    val cleanPath = relativePath.trim().trimStart('/')
    if (cleanPath.isBlank()) return
    viewModelScope.launch {
      val starter =
        if (!isDirectory && cleanPath.endsWith(".kt")) {
          "package ${proj.packageId}\n\n// Created in APPFORGE X\n"
        } else {
          ""
        }
      val ok = repository.createFileOrFolder(proj, cleanPath, isDirectory, starter)
      if (ok) {
        val tree = repository.listFiles(proj.rootPath)
        _uiState.update {
          it.copy(
            fileTree = tree,
            workspaceMessage = "Created $cleanPath",
          )
        }
        if (!isDirectory) openFile(cleanPath)
      }
    }
  }

  fun deleteFile(relativePath: String) {
    val proj = _uiState.value.project ?: return
    viewModelScope.launch {
      val ok = repository.deleteFile(proj, relativePath)
      if (ok) {
        closeTab(relativePath)
        val tree = repository.listFiles(proj.rootPath)
        _uiState.update {
          it.copy(fileTree = tree, workspaceMessage = "Deleted $relativePath")
        }
        runDiagnostics()
      }
    }
  }

  fun searchInProject(query: String) {
    val proj = _uiState.value.project ?: return
    _uiState.update { it.copy(searchQuery = query) }
    if (query.isBlank()) {
      _uiState.update { it.copy(searchHits = emptyList()) }
      return
    }
    viewModelScope.launch {
      val hits = repository.searchProject(proj.rootPath, query)
      _uiState.update { it.copy(searchHits = hits) }
    }
  }

  fun runDiagnostics() {
    val proj = _uiState.value.project ?: return
    viewModelScope.launch {
      _uiState.update { it.copy(isRunningDiagnostics = true) }
      val issues = repository.runDiagnostics(proj)
      val refreshed = repository.getProject(proj.id) ?: proj
      _uiState.update {
        it.copy(
          project = refreshed,
          diagnostics = issues,
          isRunningDiagnostics = false,
        )
      }
    }
  }

  // --- Visual UI Designer Operations with Undo/Redo ---

  private fun pushDesignerSnapshot(newList: List<UiNode>, selectedId: String? = _uiState.value.selectedNodeId) {
    undoStack.addLast(_uiState.value.designerNodes)
    if (undoStack.size > 40) undoStack.removeFirst()
    redoStack.clear()
    _uiState.update {
      it.copy(
        designerNodes = newList,
        selectedNodeId = selectedId,
        canUndoDesigner = undoStack.isNotEmpty(),
        canRedoDesigner = false,
      )
    }
  }

  fun addDesignerComponent(type: DesignerComponentType) {
    val newNode =
      UiNode(
        id = "node_${UUID.randomUUID().toString().take(6)}",
        type = type,
        label = type.displayName,
        textValue =
          when (type) {
            DesignerComponentType.BUTTON -> "Continue"
            DesignerComponentType.TEXT_LABEL -> "Section Heading"
            DesignerComponentType.CARD -> "Glass Surface Content"
            DesignerComponentType.LIST_VIEW -> "Build Pipeline, Diagnostics, Export"
            DesignerComponentType.DIALOG_PREVIEW -> "Confirm deployment action?"
            DesignerComponentType.NAV_BAR -> "Home | Code | Build"
            else -> ""
          },
        hintValue = if (type == DesignerComponentType.TEXT_FIELD) "Enter value..." else "",
      )
    pushDesignerSnapshot(_uiState.value.designerNodes + newNode, newNode.id)
  }

  fun selectDesignerNode(id: String?) {
    _uiState.update { it.copy(selectedNodeId = id) }
  }

  fun updateSelectedDesignerNode(transform: (UiNode) -> UiNode) {
    val targetId = _uiState.value.selectedNodeId ?: return
    val updated = _uiState.value.designerNodes.map { if (it.id == targetId) transform(it) else it }
    pushDesignerSnapshot(updated, targetId)
  }

  fun deleteSelectedDesignerNode() {
    val targetId = _uiState.value.selectedNodeId ?: return
    val updated = _uiState.value.designerNodes.filterNot { it.id == targetId }
    pushDesignerSnapshot(updated, updated.lastOrNull()?.id)
  }

  fun moveSelectedDesignerNode(delta: Int) {
    val targetId = _uiState.value.selectedNodeId ?: return
    val list = _uiState.value.designerNodes.toMutableList()
    val idx = list.indexOfFirst { it.id == targetId }
    val newIdx = (idx + delta).coerceIn(0, list.lastIndex)
    if (idx != -1 && newIdx != idx) {
      val item = list.removeAt(idx)
      list.add(newIdx, item)
      pushDesignerSnapshot(list, targetId)
    }
  }

  fun undoDesigner() {
    if (undoStack.isEmpty()) return
    val prev = undoStack.removeLast()
    redoStack.addLast(_uiState.value.designerNodes)
    _uiState.update {
      it.copy(
        designerNodes = prev,
        selectedNodeId = prev.lastOrNull()?.id,
        canUndoDesigner = undoStack.isNotEmpty(),
        canRedoDesigner = redoStack.isNotEmpty(),
      )
    }
  }

  fun redoDesigner() {
    if (redoStack.isEmpty()) return
    val next = redoStack.removeLast()
    undoStack.addLast(_uiState.value.designerNodes)
    _uiState.update {
      it.copy(
        designerNodes = next,
        selectedNodeId = next.lastOrNull()?.id,
        canUndoDesigner = undoStack.isNotEmpty(),
        canRedoDesigner = redoStack.isNotEmpty(),
      )
    }
  }

  fun loadDesignerNodes(nodes: List<UiNode>) {
    if (nodes.isEmpty()) return
    pushDesignerSnapshot(nodes, nodes.firstOrNull()?.id)
    _uiState.update { it.copy(workspaceMessage = "Loaded layout into Visual Designer") }
  }

  fun exportDesignerToProject(target: DesignerTargetCode) {
    val proj = _uiState.value.project ?: return
    val generated =
      DesignerCodeGenerator.generateCode(_uiState.value.designerNodes, target, proj.packageId)
    viewModelScope.launch {
      repository.writeFile(proj, target.fileName, generated)
      val tree = repository.listFiles(proj.rootPath)
      _uiState.update {
        it.copy(
          fileTree = tree,
          workspaceMessage = "Exported Visual UI to ${target.fileName}",
        )
      }
      openFile(target.fileName)
    }
  }

  class Factory(private val repository: StudioRepository) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
      WorkspaceViewModel(repository) as T
  }
}
