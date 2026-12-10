package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.local.ProjectEntity
import com.example.ui.components.StudioBackdrop
import com.example.ui.screens.BuildCenterScreen
import com.example.ui.screens.CreateProjectScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.EnginesScreen
import com.example.ui.screens.MarketplaceScreen
import com.example.ui.screens.ProjectsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WorkspaceScreen
import com.example.ui.theme.AppForgeTheme
import com.example.ui.theme.LocalAppForgeColors
import com.example.ui.viewmodel.StudioViewModel
import com.example.ui.viewmodel.WorkspaceViewModel

object AppRoutes {
  const val HOME = "dashboard"
  const val PROJECTS = "projects"
  const val CREATE = "create"
  const val ENGINES = "engines"
  const val SETTINGS = "settings"
  const val MARKETPLACE = "marketplace"
  const val BUILD_CENTER = "build_center"
  const val WORKSPACE = "workspace/{projectId}"

  fun workspaceFor(projectId: String) = "workspace/$projectId"
}

private data class TopNavItem(
  val route: String,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
)

private val topNavItems =
  listOf(
    TopNavItem(AppRoutes.HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home),
    TopNavItem(AppRoutes.PROJECTS, "Projects", Icons.Filled.FolderCopy, Icons.Outlined.FolderCopy),
    TopNavItem(AppRoutes.CREATE, "Create", Icons.Filled.AddCircle, Icons.Outlined.AddCircleOutline),
    TopNavItem(AppRoutes.ENGINES, "Engines", Icons.Filled.Build, Icons.Outlined.Build),
    TopNavItem(AppRoutes.SETTINGS, "Settings", Icons.Filled.Settings, Icons.Outlined.Settings),
  )

class MainActivity : ComponentActivity() {

  private val studioViewModel: StudioViewModel by viewModels {
    StudioViewModel.Factory((application as AppForgeApplication).repository)
  }

  private val workspaceViewModel: WorkspaceViewModel by viewModels {
    WorkspaceViewModel.Factory((application as AppForgeApplication).repository)
  }

  private var pendingExportProject: ProjectEntity? = null
  private var pendingOriginalProject: ProjectEntity? = null
  private var pendingArtifactPath: String? = null

  private val importDocumentLauncher =
    registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) studioViewModel.importDocument(uri)
    }

  private val importFolderLauncher =
    registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
      if (uri != null) studioViewModel.importFolder(uri)
    }

  private val exportZipLauncher =
    registerForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
      val proj = pendingExportProject
      pendingExportProject = null
      if (uri != null && proj != null) studioViewModel.exportProjectZip(proj, uri)
    }

  private val exportOriginalLauncher =
    registerForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
      val proj = pendingOriginalProject
      pendingOriginalProject = null
      if (uri != null && proj != null) studioViewModel.exportOriginalArchive(proj, uri)
    }

  private val exportArtifactLauncher =
    registerForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
      val path = pendingArtifactPath
      pendingArtifactPath = null
      if (uri != null && path != null) studioViewModel.exportArtifactToUri(path, uri)
    }

  private val backupWorkspaceLauncher =
    registerForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
      if (uri != null) studioViewModel.backupWorkspace(uri)
    }

  private val restoreWorkspaceLauncher =
    registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) studioViewModel.restoreWorkspace(uri)
    }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      val studioState by studioViewModel.uiState.collectAsStateWithLifecycle()
      val workspaceState by workspaceViewModel.uiState.collectAsStateWithLifecycle()

      AppForgeTheme(
        themeMode = studioState.settings.themeMode,
        accent = studioState.settings.accent,
      ) {
        AppForgeRoot(
          studioViewModel = studioViewModel,
          workspaceViewModel = workspaceViewModel,
          studioState = studioState,
          workspaceState = workspaceState,
          onTriggerImportDocument = {
            importDocumentLauncher.launch(arrayOf("*/*"))
          },
          onTriggerImportFolder = {
            importFolderLauncher.launch(null)
          },
          onTriggerExportZip = { proj ->
            pendingExportProject = proj
            exportZipLauncher.launch("${proj.folderName}.zip")
          },
          onTriggerExportOriginal = { proj ->
            pendingOriginalProject = proj
            exportOriginalLauncher.launch("${proj.name}_original.zip")
          },
          onTriggerExportArtifact = { path, suggestedName ->
            pendingArtifactPath = path
            exportArtifactLauncher.launch(suggestedName)
          },
          onTriggerBackupWorkspace = {
            backupWorkspaceLauncher.launch("appforge_x_workspace_backup.zip")
          },
          onTriggerRestoreWorkspace = {
            restoreWorkspaceLauncher.launch(arrayOf("application/zip", "*/*"))
          },
        )
      }
    }
  }
}

@Composable
private fun AppForgeRoot(
  studioViewModel: StudioViewModel,
  workspaceViewModel: WorkspaceViewModel,
  studioState: com.example.ui.viewmodel.StudioUiState,
  workspaceState: com.example.ui.viewmodel.WorkspaceUiState,
  onTriggerImportDocument: () -> Unit,
  onTriggerImportFolder: () -> Unit,
  onTriggerExportZip: (ProjectEntity) -> Unit,
  onTriggerExportOriginal: (ProjectEntity) -> Unit,
  onTriggerExportArtifact: (String, String) -> Unit,
  onTriggerBackupWorkspace: () -> Unit,
  onTriggerRestoreWorkspace: () -> Unit,
) {
  val navController = rememberNavController()
  val snackbarHostState = remember { SnackbarHostState() }
  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = backStackEntry?.destination?.route
  val ext = LocalAppForgeColors.current

  val showBottomBar =
    currentRoute in
      setOf(
        AppRoutes.HOME,
        AppRoutes.PROJECTS,
        AppRoutes.CREATE,
        AppRoutes.ENGINES,
        AppRoutes.SETTINGS,
      )

  LaunchedEffect(studioState.statusBanner) {
    val msg = studioState.statusBanner
    if (!msg.isNullOrBlank()) {
      snackbarHostState.showSnackbar(msg)
      studioViewModel.clearBanner()
    }
  }

  LaunchedEffect(workspaceState.workspaceMessage) {
    val msg = workspaceState.workspaceMessage
    if (!msg.isNullOrBlank()) {
      snackbarHostState.showSnackbar(msg)
      workspaceViewModel.clearMessage()
    }
  }

  fun navigateTopLevel(route: String) {
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  StudioBackdrop {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val useNavRail = maxWidth >= 720.dp

      Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
          if (showBottomBar && !useNavRail) {
            NavigationBar(
              containerColor = ext.glassSurfaceStrong,
              windowInsets = WindowInsets.navigationBars,
            ) {
              topNavItems.forEach { item ->
                val selected = currentRoute == item.route
                NavigationBarItem(
                  selected = selected,
                  onClick = { navigateTopLevel(item.route) },
                  icon = {
                    Icon(
                      if (selected) item.selectedIcon else item.unselectedIcon,
                      contentDescription = item.label,
                    )
                  },
                  label = { Text(item.label) },
                  modifier = Modifier.testTag("nav_${item.route}"),
                )
              }
            }
          }
        },
      ) { innerPadding ->
        Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
          if (showBottomBar && useNavRail) {
            NavigationRail(
              containerColor = ext.glassSurfaceStrong,
              modifier = Modifier.fillMaxHeight(),
            ) {
              topNavItems.forEach { item ->
                val selected = currentRoute == item.route
                NavigationRailItem(
                  selected = selected,
                  onClick = { navigateTopLevel(item.route) },
                  icon = {
                    Icon(
                      if (selected) item.selectedIcon else item.unselectedIcon,
                      contentDescription = item.label,
                    )
                  },
                  label = { Text(item.label) },
                )
              }
            }
          }

          Box(modifier = Modifier.weight(1f).fillMaxSize()) {
            NavHost(
              navController = navController,
              startDestination = AppRoutes.HOME,
            ) {
              composable(AppRoutes.HOME) {
                DashboardScreen(
                  state = studioState,
                  onNavigateCreate = { navigateTopLevel(AppRoutes.CREATE) },
                  onTriggerImportZip = onTriggerImportDocument,
                  onOpenProjectWorkspace = { pid ->
                    navController.navigate(AppRoutes.workspaceFor(pid))
                  },
                  onNavigateProjects = { navigateTopLevel(AppRoutes.PROJECTS) },
                  onNavigateEngines = { navigateTopLevel(AppRoutes.ENGINES) },
                  onNavigateMarketplace = { navController.navigate(AppRoutes.MARKETPLACE) },
                  onNavigateBuildCenter = { navController.navigate(AppRoutes.BUILD_CENTER) },
                  onCancelBuild = studioViewModel::cancelBuild,
                )
              }

              composable(AppRoutes.PROJECTS) {
                ProjectsScreen(
                  projects = studioState.projects,
                  hasOriginalArchive = studioViewModel::hasOriginalArchive,
                  onOpenProject = { pid -> navController.navigate(AppRoutes.workspaceFor(pid)) },
                  onToggleFavorite = studioViewModel::toggleFavorite,
                  onRenameProject = studioViewModel::renameProject,
                  onDuplicateProject = studioViewModel::duplicateProject,
                  onDeleteProject = studioViewModel::deleteProject,
                  onExportModifiedZip = onTriggerExportZip,
                  onExportOriginalArchive = onTriggerExportOriginal,
                  onNavigateCreate = { navigateTopLevel(AppRoutes.CREATE) },
                  onTriggerImport = onTriggerImportDocument,
                )
              }

              composable(AppRoutes.CREATE) {
                CreateProjectScreen(
                  lastImportReport = studioState.lastImportReport,
                  onDismissImportReport = studioViewModel::clearImportReport,
                  onCreateProject = { name, format, pkg ->
                    studioViewModel.createProject(name, format, pkg) { created ->
                      navController.navigate(AppRoutes.workspaceFor(created.id))
                    }
                  },
                  onImportArchiveOrFile = onTriggerImportDocument,
                  onImportFolder = onTriggerImportFolder,
                  onOpenMarketplace = { navController.navigate(AppRoutes.MARKETPLACE) },
                  onOpenImportedProject = { pid ->
                    studioViewModel.clearImportReport()
                    navController.navigate(AppRoutes.workspaceFor(pid))
                  },
                )
              }

              composable(AppRoutes.ENGINES) {
                EnginesScreen(
                  engines = studioState.engines,
                  settings = studioState.settings,
                  remoteHealthResult = studioState.remoteHealthResult,
                  isTestingRemote = studioState.isTestingRemote,
                  onSaveRemoteConfig = studioViewModel::updateRemoteBuildConfig,
                  onTestRemoteConnection = studioViewModel::testRemoteBuildServer,
                  onOpenBuildCenter = { navController.navigate(AppRoutes.BUILD_CENTER) },
                )
              }

              composable(AppRoutes.SETTINGS) {
                SettingsScreen(
                  settings = studioState.settings,
                  storageStats = studioState.storageStats,
                  onThemeModeChange = studioViewModel::updateThemeMode,
                  onAccentChange = studioViewModel::updateAccent,
                  onEditorFontSizeChange = studioViewModel::updateEditorFontSize,
                  onAutosaveChange = studioViewModel::updateAutosave,
                  onLineNumbersChange = studioViewModel::updateLineNumbers,
                  onWordWrapChange = studioViewModel::updateWordWrap,
                  onDefaultBuildVariantChange = studioViewModel::updateDefaultBuildVariant,
                  onSandboxWebJsChange = studioViewModel::updateSandboxWebPreviewJs,
                  onBackupWorkspace = onTriggerBackupWorkspace,
                  onRestoreWorkspace = onTriggerRestoreWorkspace,
                  onClearArtifacts = studioViewModel::clearArtifactsCache,
                  onOpenEngines = { navigateTopLevel(AppRoutes.ENGINES) },
                  onResetPreferences = studioViewModel::resetPreferences,
                )
              }

              composable(AppRoutes.MARKETPLACE) {
                MarketplaceScreen(
                  items = studioState.marketplaceItems,
                  projects = studioState.projects,
                  onBack = { navController.popBackStack() },
                  onAddToProject = { proj, item ->
                    studioViewModel.applyMarketplaceItem(proj, item)
                    if (item.designerNodes.isNotEmpty()) {
                      workspaceViewModel.loadDesignerNodes(item.designerNodes)
                    }
                    navController.navigate(AppRoutes.workspaceFor(proj.id))
                  },
                  onDeleteCustomTemplate = studioViewModel::deleteCustomTemplate,
                  onNavigateCreateProject = { navigateTopLevel(AppRoutes.CREATE) },
                )
              }

              composable(AppRoutes.BUILD_CENTER) {
                BuildCenterScreen(
                  projects = studioState.projects,
                  activeBuilds = studioState.activeBuilds,
                  buildHistory = studioState.buildHistory,
                  defaultVariant = studioState.settings.defaultBuildVariant,
                  onBack = { navController.popBackStack() },
                  onStartBuild = studioViewModel::startBuild,
                  onCancelBuild = studioViewModel::cancelBuild,
                  onDismissJob = studioViewModel::dismissCompletedJob,
                  onExportArtifact = onTriggerExportArtifact,
                  onClearHistory = studioViewModel::clearBuildHistory,
                  onOpenEngines = { navigateTopLevel(AppRoutes.ENGINES) },
                )
              }

              composable(
                route = AppRoutes.WORKSPACE,
                arguments = listOf(navArgument("projectId") { type = NavType.StringType }),
              ) { entry ->
                val projectId = entry.arguments?.getString("projectId") ?: return@composable
                WorkspaceScreen(
                  projectId = projectId,
                  workspaceViewModel = workspaceViewModel,
                  state = workspaceState,
                  settings = studioState.settings,
                  onBack = { navController.popBackStack() },
                  onExportZip = onTriggerExportZip,
                  onStartBuild = { proj, variant, out ->
                    studioViewModel.startBuild(proj, variant, out)
                    navController.navigate(AppRoutes.BUILD_CENTER)
                  },
                  onOpenBuildCenter = { navController.navigate(AppRoutes.BUILD_CENTER) },
                  onSaveCustomTemplate = { title, cat, desc, fmt, nodes ->
                    studioViewModel.saveCustomTemplate(
                      title = title,
                      category = cat,
                      description = desc,
                      targetFormat = fmt,
                      tags = listOf("Custom", "Designer"),
                      files = emptyMap(),
                      designerNodes = nodes,
                    )
                  },
                )
              }
            }
          }
        }
      }
    }
  }
}
