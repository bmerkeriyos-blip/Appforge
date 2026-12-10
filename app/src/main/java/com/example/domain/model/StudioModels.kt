package com.example.domain.model

enum class PlatformCategory(val displayName: String) {
  NATIVE_ANDROID("Native Android"),
  VISUAL_DEV("Visual Development"),
  WEB("Web & PWA"),
  EXPANSION("Cross-Platform & Desktop"),
}

enum class ProjectFormat(
  val displayName: String,
  val shortTag: String,
  val category: PlatformCategory,
  val description: String,
  val defaultExtension: String,
  val supportsLocalBuild: Boolean,
) {
  ANDROID_KOTLIN_GRADLE(
    displayName = "Android Kotlin (Gradle)",
    shortTag = "KT/GRADLE",
    category = PlatformCategory.NATIVE_ANDROID,
    description = "Android Studio-compatible Gradle project with Kotlin & Jetpack Compose/XML.",
    defaultExtension = "kt",
    supportsLocalBuild = false,
  ),
  ANDROID_JAVA_GRADLE(
    displayName = "Android Java (Gradle)",
    shortTag = "JAVA/GRADLE",
    category = PlatformCategory.NATIVE_ANDROID,
    description = "Classic Android Gradle project using Java source sets and XML layouts.",
    defaultExtension = "java",
    supportsLocalBuild = false,
  ),
  ANDROID_XML_LAYOUT(
    displayName = "Android XML Resource Pack",
    shortTag = "XML",
    category = PlatformCategory.NATIVE_ANDROID,
    description = "Standalone Android XML layouts, manifests, and resource definitions.",
    defaultExtension = "xml",
    supportsLocalBuild = false,
  ),
  MIT_APP_INVENTOR_AIA(
    displayName = "MIT App Inventor (.aia)",
    shortTag = "AIA",
    category = PlatformCategory.VISUAL_DEV,
    description = "MIT App Inventor archive containing youngandroidproject & Screen .scm/.bky files.",
    defaultExtension = "scm",
    supportsLocalBuild = false,
  ),
  KODULAR_PROJECT(
    displayName = "Kodular Project (.aia)",
    shortTag = "KODULAR",
    category = PlatformCategory.VISUAL_DEV,
    description = "Kodular Creator-compatible visual workspace with screen components and blocks.",
    defaultExtension = "scm",
    supportsLocalBuild = false,
  ),
  SKETCHWARE_PRO(
    displayName = "Sketchware Pro Workspace",
    shortTag = "SWPRO",
    category = PlatformCategory.VISUAL_DEV,
    description = "Sketchware Pro-compatible Android visual logic and resource structure.",
    defaultExtension = "java",
    supportsLocalBuild = false,
  ),
  WEB_STATIC(
    displayName = "HTML / CSS / JS App",
    shortTag = "WEB",
    category = PlatformCategory.WEB,
    description = "Standards-based web application with live WebView preview and bundle packaging.",
    defaultExtension = "html",
    supportsLocalBuild = true,
  ),
  WEB_REACT(
    displayName = "React Web Project",
    shortTag = "REACT",
    category = PlatformCategory.WEB,
    description = "Component-driven React web workspace with JSX/JS source and bundle packaging.",
    defaultExtension = "jsx",
    supportsLocalBuild = true,
  ),
  WEB_PWA(
    displayName = "Progressive Web App",
    shortTag = "PWA",
    category = PlatformCategory.WEB,
    description = "Offline-capable web application with Web App Manifest and Service Worker.",
    defaultExtension = "html",
    supportsLocalBuild = true,
  ),
  FLUTTER_DART(
    displayName = "Flutter Project",
    shortTag = "FLUTTER",
    category = PlatformCategory.EXPANSION,
    description = "Dart + Flutter pubspec workspace for multi-platform UI development.",
    defaultExtension = "dart",
    supportsLocalBuild = false,
  ),
  DESKTOP_KMP(
    displayName = "Desktop App Project",
    shortTag = "DESKTOP",
    category = PlatformCategory.EXPANSION,
    description = "Desktop application workspace (Compose Multiplatform / JVM).",
    defaultExtension = "kt",
    supportsLocalBuild = false,
  ),
  GENERIC_SOURCE(
    displayName = "Source Workspace",
    shortTag = "SRC",
    category = PlatformCategory.EXPANSION,
    description = "General multi-file source workspace for editing, inspection, and ZIP export.",
    defaultExtension = "txt",
    supportsLocalBuild = false,
  );

  companion object {
    fun fromName(raw: String): ProjectFormat =
      entries.firstOrNull { it.name == raw } ?: GENERIC_SOURCE
  }
}

enum class CodeLanguage(val label: String) {
  KOTLIN("Kotlin"),
  JAVA("Java"),
  XML("XML"),
  HTML("HTML"),
  CSS("CSS"),
  JAVASCRIPT("JavaScript"),
  JSON("JSON"),
  YAML("YAML"),
  GRADLE("Gradle"),
  DART("Dart"),
  PROPERTIES("Properties"),
  PLAINTEXT("Text");

  companion object {
    fun fromFileName(fileName: String): CodeLanguage {
      val lower = fileName.lowercase()
      return when {
        lower.endsWith(".kt") || lower.endsWith(".kts") && !lower.endsWith("gradle.kts") -> KOTLIN
        lower.endsWith(".gradle") || lower.endsWith(".gradle.kts") -> GRADLE
        lower.endsWith(".java") -> JAVA
        lower.endsWith(".xml") -> XML
        lower.endsWith(".html") || lower.endsWith(".htm") -> HTML
        lower.endsWith(".css") -> CSS
        lower.endsWith(".js") || lower.endsWith(".jsx") || lower.endsWith(".mjs") -> JAVASCRIPT
        lower.endsWith(".json") || lower.endsWith(".scm") -> JSON
        lower.endsWith(".yml") || lower.endsWith(".yaml") -> YAML
        lower.endsWith(".dart") -> DART
        lower.endsWith(".properties") -> PROPERTIES
        else -> PLAINTEXT
      }
    }
  }
}

data class ProjectFileNode(
  val relativePath: String,
  val name: String,
  val isDirectory: Boolean,
  val sizeBytes: Long,
  val language: CodeLanguage,
  val lastModified: Long,
  val depth: Int = 0,
)

data class SearchHit(
  val relativePath: String,
  val lineNumber: Int,
  val lineText: String,
)

enum class DiagnosticSeverity {
  ERROR,
  WARNING,
  INFO,
}

enum class DiagnosticCategory(val label: String) {
  MANIFEST("Manifest"),
  PACKAGE_ID("Package ID"),
  DEPENDENCY("Dependencies"),
  SYNTAX("Syntax"),
  RESOURCE("Resources"),
  FORMAT("Format"),
}

data class DiagnosticIssue(
  val id: String,
  val filePath: String,
  val lineNumber: Int,
  val column: Int = 1,
  val severity: DiagnosticSeverity,
  val category: DiagnosticCategory,
  val message: String,
  val suggestion: String,
)

enum class EngineCompatibility(val label: String) {
  COMPATIBLE("Compatible"),
  LIMITED("Inspect & Package Only"),
  EXTERNAL_REQUIRED("External SDK Required"),
}

enum class EngineConnectionStatus(val label: String) {
  LOCAL_READY("On-Device Ready"),
  REMOTE_CONFIGURED("Remote Connected"),
  NOT_CONNECTED("Not Connected"),
}

data class EngineAdapterInfo(
  val id: String,
  val name: String,
  val category: PlatformCategory,
  val description: String,
  val compatibility: EngineCompatibility,
  val connectionStatus: EngineConnectionStatus,
  val supportedFormats: List<ProjectFormat>,
  val buildCapability: String,
  val diagnosticsSummary: String,
  val setupInstructions: String,
  val canExecuteLocally: Boolean,
  val remoteEndpointSupported: Boolean,
)

enum class BuildVariant(val label: String) {
  DEBUG("Debug"),
  RELEASE("Release"),
}

enum class BuildOutputType(val label: String, val extension: String) {
  APK("Android APK", "apk"),
  AAB("Android App Bundle", "aab"),
  WEB_BUNDLE("Production Web Bundle", "zip"),
  PWA_PACKAGE("PWA Package", "zip"),
  AIA_ARCHIVE("Visual Project (.aia)", "aia"),
  SOURCE_ZIP("Source Archive (.zip)", "zip"),
}

enum class BuildStatus(val label: String) {
  QUEUED("Queued"),
  RUNNING("Running"),
  SUCCESS("Succeeded"),
  FAILED("Failed"),
  CANCELLED("Cancelled"),
  ENGINE_REQUIRED("Engine Required"),
}

data class ActiveBuildJob(
  val buildId: String,
  val projectId: String,
  val projectName: String,
  val engineName: String,
  val variant: BuildVariant,
  val outputType: BuildOutputType,
  val status: BuildStatus,
  val progress: Float,
  val currentStep: String,
  val logs: List<String>,
  val startedAt: Long,
)

enum class DesignerComponentType(val displayName: String, val isContainer: Boolean) {
  CONTAINER("Column Container", true),
  SCROLL_CONTAINER("Scroll View", true),
  CARD("Glass Card", true),
  BUTTON("Action Button", false),
  TEXT_FIELD("Text Input", false),
  TEXT_LABEL("Text Heading", false),
  IMAGE("Media Frame", false),
  NAV_BAR("Bottom Nav Bar", false),
  LIST_VIEW("List Block", false),
  DIALOG_PREVIEW("Modal Dialog", false),
}

enum class DesignerAlignment(val label: String) {
  START("Start"),
  CENTER("Center"),
  END("End"),
  STRETCH("Fill Width"),
}

data class UiNode(
  val id: String,
  val type: DesignerComponentType,
  val label: String,
  val textValue: String = "",
  val hintValue: String = "",
  val paddingDp: Int = 12,
  val spacingDp: Int = 8,
  val cornerRadiusDp: Int = 16,
  val fontSizeSp: Int = 15,
  val alignment: DesignerAlignment = DesignerAlignment.STRETCH,
  val backgroundColorHex: String = "#1B2336",
  val textColorHex: String = "#F1F5F9",
  val accentColorHex: String = "#00E5FF",
  val elevationDp: Int = 4,
  val children: List<UiNode> = emptyList(),
)

enum class DesignerTargetCode(val label: String, val fileName: String) {
  JETPACK_COMPOSE("Jetpack Compose (.kt)", "app/src/main/java/com/app/ui/DesignerScreen.kt"),
  ANDROID_XML("Android Layout (.xml)", "app/src/main/res/layout/activity_designer.xml"),
  HTML_CSS("Responsive Web (.html)", "designer_screen.html"),
}

enum class TemplateCategory(val displayName: String) {
  ANDROID_UI("Android UI"),
  WEB_TEMPLATES("Web Templates"),
  NAVIGATION("Navigation"),
  LOGIN_SCREENS("Login Screens"),
  DASHBOARDS("Dashboards"),
  SETTINGS_SCREENS("Settings"),
  GLASSMORPHISM("Glassmorphism"),
  MATERIAL_DESIGN("Material Design"),
}

data class MarketplaceItem(
  val id: String,
  val title: String,
  val category: TemplateCategory,
  val description: String,
  val targetFormat: ProjectFormat,
  val tags: List<String>,
  val isBundled: Boolean,
  val files: Map<String, String>,
  val designerNodes: List<UiNode> = emptyList(),
  val createdAt: Long = 0L,
)

enum class NeonAccent(
  val displayName: String,
  val primaryHex: Long,
  val secondaryHex: Long,
  val tertiaryHex: Long,
) {
  ELECTRIC_CYAN("Electric Cyan", 0xFF00E5FF, 0xFF7C4DFF, 0xFF00FFA3),
  CYBER_VIOLET("Cyber Violet", 0xFFA855F7, 0xFF06B6D4, 0xFFF472B6),
  PULSE_EMERALD("Pulse Emerald", 0xFF10B981, 0xFF38BDF8, 0xFFA3E635),
  SOLAR_AMBER("Solar Amber", 0xFFF59E0B, 0xFFEC4899, 0xFF22D3EE),
  CRIMSON_LASER("Crimson Laser", 0xFFF43F5E, 0xFF8B5CF6, 0xFF38BDF8);

  companion object {
    fun fromName(name: String): NeonAccent = entries.firstOrNull { it.name == name } ?: ELECTRIC_CYAN
  }
}

enum class StudioThemeMode(val displayName: String) {
  DARK("Dark Graphite"),
  LIGHT("Studio Light"),
  SYSTEM("System Auto");

  companion object {
    fun fromName(name: String): StudioThemeMode = entries.firstOrNull { it.name == name } ?: DARK
  }
}

data class StudioSettings(
  val themeMode: StudioThemeMode = StudioThemeMode.DARK,
  val accent: NeonAccent = NeonAccent.ELECTRIC_CYAN,
  val editorFontSizeSp: Int = 13,
  val autosaveEnabled: Boolean = true,
  val autosaveIntervalSec: Int = 5,
  val showLineNumbers: Boolean = true,
  val wordWrap: Boolean = false,
  val defaultBuildVariant: BuildVariant = BuildVariant.DEBUG,
  val sandboxWebPreviewJs: Boolean = true,
  val remoteBuildUrl: String = "",
  val remoteBuildToken: String = "",
  val remoteAiaBuildUrl: String = "",
  val telemetryRetentionDays: Int = 30,
)

data class StorageStats(
  val projectsBytes: Long,
  val artifactsBytes: Long,
  val backupsBytes: Long,
  val totalProjectCount: Int,
  val totalFileCount: Int,
)
