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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FindReplace
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.DiagnosticSeverity
import com.example.domain.model.StudioSettings
import com.example.service.SyntaxHighlighter
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.components.formatByteSize
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalAppForgeColors
import com.example.ui.viewmodel.WorkspaceUiState

@Composable
fun CodeStudioPane(
  state: WorkspaceUiState,
  settings: StudioSettings,
  onOpenFile: (String) -> Unit,
  onSelectTab: (String) -> Unit,
  onCloseTab: (String) -> Unit,
  onUpdateContent: (String, Int) -> Unit,
  onSaveFile: () -> Unit,
  onFormatFile: () -> Unit,
  onCreateFileOrFolder: (String, Boolean) -> Unit,
  onDeleteFile: (String) -> Unit,
  onSearchProject: (String) -> Unit,
  onReplaceInFile: (String, String, Boolean) -> Unit,
) {
  val ext = LocalAppForgeColors.current
  val clipboard = LocalClipboardManager.current
  var showExplorer by remember { mutableStateOf(false) }
  var showSearchPanel by remember { mutableStateOf(false) }
  var showNewFileDialog by remember { mutableStateOf(false) }
  var newFilePath by remember { mutableStateOf("") }
  var newIsDir by remember { mutableStateOf(false) }

  var findText by remember { mutableStateOf("") }
  var replaceText by remember { mutableStateOf("") }

  val activeTab = state.activeTab
  val fileErrors =
    remember(state.diagnostics, activeTab?.relativePath) {
      val path = activeTab?.relativePath ?: return@remember emptyList()
      state.diagnostics.filter {
        it.filePath.replace('\\', '/') == path && it.severity != DiagnosticSeverity.INFO
      }
    }

  Column(modifier = Modifier.fillMaxSize().testTag("code_studio_pane")) {
    // Top Editor Controls & Multi-Tab Strip
    Surface(
      color = ext.glassSurfaceStrong,
      border = BorderStroke(1.dp, ext.glassBorder),
    ) {
      Column {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
              onClick = { showExplorer = !showExplorer },
              modifier = Modifier.testTag("toggle_file_explorer_btn"),
            ) {
              Icon(
                if (showExplorer) Icons.Filled.FolderOpen else Icons.Filled.Folder,
                contentDescription = "File explorer",
                tint = if (showExplorer) ext.neonPrimary else MaterialTheme.colorScheme.onSurface,
              )
            }
            IconButton(
              onClick = { showSearchPanel = !showSearchPanel },
              modifier = Modifier.testTag("toggle_search_btn"),
            ) {
              Icon(
                Icons.Filled.FindReplace,
                contentDescription = "Search and replace",
                tint = if (showSearchPanel) ext.neonPrimary else MaterialTheme.colorScheme.onSurface,
              )
            }
            IconButton(onClick = { showNewFileDialog = true }) {
              Icon(Icons.Filled.Add, contentDescription = "New file or folder")
            }
          }
          Row(verticalAlignment = Alignment.CenterVertically) {
            if (fileErrors.isNotEmpty()) {
              StatusPill(
                text = "${fileErrors.size} Issue(s)",
                color = ext.danger,
                icon = Icons.Filled.ErrorOutline,
              )
              Spacer(Modifier.width(6.dp))
            }
            IconButton(onClick = onFormatFile, enabled = activeTab != null) {
              Icon(Icons.Filled.AutoFixHigh, contentDescription = "Format code")
            }
            IconButton(
              onClick = {
                activeTab?.let { clipboard.setText(AnnotatedString(it.content)) }
              },
              enabled = activeTab != null,
            ) {
              Icon(Icons.Filled.ContentCopy, contentDescription = "Copy file")
            }
            IconButton(
              onClick = onSaveFile,
              enabled = activeTab != null,
              modifier = Modifier.testTag("save_code_btn"),
            ) {
              Icon(
                Icons.Filled.Save,
                contentDescription = "Save file",
                tint = if (activeTab?.isDirty == true) ext.neonPrimary else MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }

        if (state.openTabs.isNotEmpty()) {
          LazyRow(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            items(state.openTabs, key = { it.relativePath }) { tab ->
              val isActive = tab.relativePath == state.activeTabPath
              Surface(
                shape = RoundedCornerShape(10.dp),
                color =
                  if (isActive) ext.neonPrimary.copy(alpha = 0.18f)
                  else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border =
                  BorderStroke(
                    1.dp,
                    if (isActive) ext.neonPrimary.copy(alpha = 0.65f) else ext.glassBorder,
                  ),
                modifier = Modifier.clickable { onSelectTab(tab.relativePath) },
              ) {
                Row(
                  modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 5.dp, bottom = 5.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = if (tab.isDirty) "● ${tab.fileName}" else tab.fileName,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isActive) ext.neonPrimary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                  )
                  Spacer(Modifier.width(4.dp))
                  Icon(
                    Icons.Filled.Close,
                    contentDescription = "Close ${tab.fileName}",
                    modifier =
                      Modifier.size(16.dp).clickable { onCloseTab(tab.relativePath) },
                  )
                }
              }
            }
          }
        }
      }
    }

    // Collapsible File Explorer Drawer
    if (showExplorer) {
      GlassCard(
        cornerRadius = 0.dp,
        contentPadding = PaddingValues(10.dp),
        modifier = Modifier.fillMaxWidth().height(210.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("File Explorer (${state.fileTree.size})", style = MaterialTheme.typography.titleSmall)
          TextButton(onClick = { showNewFileDialog = true }) { Text("+ New") }
        }
        LazyColumn(modifier = Modifier.fillMaxSize()) {
          items(state.fileTree, key = { it.relativePath }) { node ->
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .clickable(enabled = !node.isDirectory) {
                    onOpenFile(node.relativePath)
                    showExplorer = false
                  }
                  .padding(start = (node.depth * 14).dp, top = 5.dp, bottom = 5.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                  imageVector =
                    if (node.isDirectory) Icons.Filled.Folder else Icons.Filled.Description,
                  contentDescription = null,
                  tint = if (node.isDirectory) ext.neonSecondary else ext.neonPrimary,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                  text = node.name,
                  style = MaterialTheme.typography.bodySmall,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Row(verticalAlignment = Alignment.CenterVertically) {
                if (!node.isDirectory) {
                  Text(
                    text = formatByteSize(node.sizeBytes),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                IconButton(
                  onClick = { onDeleteFile(node.relativePath) },
                  modifier = Modifier.size(28.dp),
                ) {
                  Icon(
                    Icons.Filled.DeleteOutline,
                    contentDescription = "Delete ${node.name}",
                    tint = ext.danger,
                    modifier = Modifier.size(15.dp),
                  )
                }
              }
            }
          }
        }
      }
    }

    // Search & Replace + Project-wide Search Panel
    if (showSearchPanel) {
      GlassCard(
        cornerRadius = 0.dp,
        contentPadding = PaddingValues(10.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedTextField(
            value = findText,
            onValueChange = {
              findText = it
              onSearchProject(it)
            },
            label = { Text("Find in file / project") },
            leadingIcon = { Icon(Icons.Filled.Search, null, modifier = Modifier.size(16.dp)) },
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = replaceText,
            onValueChange = { replaceText = it },
            label = { Text("Replace") },
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
        }
        Spacer(Modifier.height(6.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            "${state.searchHits.size} project match(es)",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TextButton(onClick = { onReplaceInFile(findText, replaceText, false) }) {
              Text("Replace")
            }
            TextButton(onClick = { onReplaceInFile(findText, replaceText, true) }) {
              Text("Replace All")
            }
          }
        }
        if (state.searchHits.isNotEmpty()) {
          LazyColumn(modifier = Modifier.fillMaxWidth().height(110.dp)) {
            items(state.searchHits.take(25)) { hit ->
              Row(
                modifier =
                  Modifier.fillMaxWidth()
                    .clickable {
                      onOpenFile(hit.relativePath)
                      showSearchPanel = false
                    }
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  "${hit.relativePath}:${hit.lineNumber}",
                  style = MaterialTheme.typography.labelSmall,
                  color = ext.neonPrimary,
                )
                Text(
                  hit.lineText,
                  style = MaterialTheme.typography.labelSmall,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      }
    }

    // Main Code Surface
    if (activeTab == null) {
      Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text("No file selected", style = MaterialTheme.typography.titleMedium)
          Spacer(Modifier.height(6.dp))
          TextButton(onClick = { showExplorer = true }) { Text("Open File Explorer") }
        }
      }
    } else {
      var selection by remember(activeTab.relativePath) {
        mutableStateOf(TextRange(activeTab.cursorIndex.coerceIn(0, activeTab.content.length)))
      }
      val bracketMatch =
        remember(activeTab.content, selection.start) {
          SyntaxHighlighter.findMatchingBracket(activeTab.content, selection.start)
        }
      val visualTransform =
        remember(activeTab.language, ext.isDark, ext.neonPrimary, bracketMatch) {
          VisualTransformation { text ->
            TransformedText(
              SyntaxHighlighter.highlight(
                code = text.text,
                language = activeTab.language,
                isDark = ext.isDark,
                accentColor = ext.neonPrimary,
                bracketMatch = bracketMatch,
              ),
              OffsetMapping.Identity,
            )
          }
        }

      val lineCount = remember(activeTab.content) { activeTab.content.lines().size.coerceAtLeast(1) }
      val verticalScroll = rememberScrollState()
      val horizontalScroll = rememberScrollState()
      val codeTextStyle =
        TextStyle(
          fontFamily = JetBrainsMonoFamily,
          fontSize = settings.editorFontSizeSp.sp,
          lineHeight = (settings.editorFontSizeSp + 6).sp,
          color = MaterialTheme.colorScheme.onSurface,
        )

      Box(
        modifier =
          Modifier.weight(1f)
            .fillMaxWidth()
            .background(ext.codeSurface)
      ) {
        Row(
          modifier = Modifier.fillMaxSize().verticalScroll(verticalScroll),
        ) {
          if (settings.showLineNumbers) {
            Column(
              modifier =
                Modifier.background(ext.glassSurface.copy(alpha = 0.65f))
                  .padding(horizontal = 8.dp, vertical = 10.dp),
              horizontalAlignment = Alignment.End,
            ) {
              for (line in 1..lineCount) {
                val hasError = fileErrors.any { it.lineNumber == line }
                Text(
                  text = line.toString(),
                  style =
                    codeTextStyle.copy(
                      color =
                        if (hasError) ext.danger
                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    ),
                )
              }
            }
          }

          Box(
            modifier =
              Modifier.weight(1f)
                .fillMaxHeight()
                .then(if (!settings.wordWrap) Modifier.horizontalScroll(horizontalScroll) else Modifier)
                .padding(10.dp)
          ) {
            BasicTextField(
              value = TextFieldValue(activeTab.content, selection),
              onValueChange = { tfv ->
                selection = tfv.selection
                onUpdateContent(tfv.text, tfv.selection.start)
              },
              textStyle = codeTextStyle,
              cursorBrush = SolidColor(ext.neonPrimary),
              visualTransformation = visualTransform,
              modifier = Modifier.fillMaxWidth().testTag("code_editor_input"),
            )
          }
        }
      }

      // Mobile-Friendly Symbol Quick-Insert Bar
      Surface(
        color = ext.glassSurfaceStrong,
        border = BorderStroke(1.dp, ext.glassBorder),
      ) {
        val symbols = listOf("{", "}", "(", ")", "[", "]", "<", ">", "=", "\"", ";", ":", "  ")
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .horizontalScroll(rememberScrollState())
              .padding(horizontal = 8.dp, vertical = 6.dp),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = activeTab.language.label,
            style = MaterialTheme.typography.labelSmall,
            color = ext.neonPrimary,
            modifier = Modifier.padding(end = 6.dp),
          )
          symbols.forEach { sym ->
            val label = if (sym == "  ") "TAB" else sym
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
              modifier =
                Modifier.clip(RoundedCornerShape(8.dp)).clickable {
                  val pos = selection.start.coerceIn(0, activeTab.content.length)
                  val next =
                    activeTab.content.substring(0, pos) +
                      sym +
                      activeTab.content.substring(pos)
                  selection = TextRange(pos + sym.length)
                  onUpdateContent(next, pos + sym.length)
                },
            ) {
              Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              )
            }
          }
        }
      }
    }
  }

  if (showNewFileDialog) {
    AlertDialog(
      onDismissRequest = { showNewFileDialog = false },
      title = { Text("Create File or Folder") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = newFilePath,
            onValueChange = { newFilePath = it },
            label = { Text("Relative path (e.g. src/Utils.kt)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = newIsDir, onCheckedChange = { newIsDir = it })
            Text("Create as directory")
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onCreateFileOrFolder(newFilePath, newIsDir)
            newFilePath = ""
            showNewFileDialog = false
          }
        ) {
          Text("Create")
        }
      },
      dismissButton = { TextButton(onClick = { showNewFileDialog = false }) { Text("Cancel") } },
    )
  }
}
