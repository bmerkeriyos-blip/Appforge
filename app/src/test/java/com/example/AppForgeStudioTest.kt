package com.example

import com.example.domain.model.CodeLanguage
import com.example.domain.model.DesignerComponentType
import com.example.domain.model.DesignerTargetCode
import com.example.domain.model.ProjectFormat
import com.example.domain.model.UiNode
import com.example.service.BundledTemplates
import com.example.service.DesignerCodeGenerator
import com.example.service.SyntaxHighlighter
import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppForgeStudioTest {

  @Test
  fun starterTemplates_coverAllPlatforms() {
    ProjectFormat.entries.forEach { format ->
      val files = BundledTemplates.starterFilesForFormat(format, "DemoApp", "com.demo.app")
      assertTrue("Expected starter files for $format", files.isNotEmpty())
    }
  }

  @Test
  fun bundledMarketplace_hasAllCategoriesAndFiles() {
    val items = BundledTemplates.bundledMarketplaceItems
    assertTrue(items.size >= 8)
    assertTrue(items.all { it.files.isNotEmpty() || it.designerNodes.isNotEmpty() })
  }

  @Test
  fun codeLanguageDetection_identifiesAllSupportedFormats() {
    assertEquals(CodeLanguage.KOTLIN, CodeLanguage.fromFileName("MainActivity.kt"))
    assertEquals(CodeLanguage.JAVA, CodeLanguage.fromFileName("App.java"))
    assertEquals(CodeLanguage.XML, CodeLanguage.fromFileName("AndroidManifest.xml"))
    assertEquals(CodeLanguage.HTML, CodeLanguage.fromFileName("index.html"))
    assertEquals(CodeLanguage.CSS, CodeLanguage.fromFileName("styles.css"))
    assertEquals(CodeLanguage.JAVASCRIPT, CodeLanguage.fromFileName("App.jsx"))
    assertEquals(CodeLanguage.JSON, CodeLanguage.fromFileName("manifest.json"))
    assertEquals(CodeLanguage.YAML, CodeLanguage.fromFileName("pubspec.yaml"))
  }

  @Test
  fun designerCodeGenerator_emitsComposeXmlAndHtml() {
    val nodes =
      listOf(
        UiNode(
          id = "n1",
          type = DesignerComponentType.BUTTON,
          label = "Go",
          textValue = "Launch",
        ),
        UiNode(
          id = "n2",
          type = DesignerComponentType.TEXT_FIELD,
          label = "Email",
          hintValue = "user@domain.com",
        ),
      )
    val compose =
      DesignerCodeGenerator.generateCode(nodes, DesignerTargetCode.JETPACK_COMPOSE, "com.demo")
    val xml = DesignerCodeGenerator.generateCode(nodes, DesignerTargetCode.ANDROID_XML, "com.demo")
    val html = DesignerCodeGenerator.generateCode(nodes, DesignerTargetCode.HTML_CSS, "com.demo")

    assertTrue(compose.contains("Button(") && compose.contains("OutlinedTextField("))
    assertTrue(xml.contains("<Button") && xml.contains("<EditText"))
    assertTrue(html.contains("<button") && html.contains("<input"))
  }

  @Test
  fun syntaxHighlighter_formatsCodeAndFindsBrackets() {
    val (formattedKt, ktOk) =
      SyntaxHighlighter.formatCode("fun main() {\nprintln(\"hi\")\n}", CodeLanguage.KOTLIN)
    assertTrue(ktOk)
    assertTrue(formattedKt.contains("  println(\"hi\")"))

    val sample = "fun test() { return }"
    val match = SyntaxHighlighter.findMatchingBracket(sample, 11)
    assertFalse(match == null)
    assertEquals(11, match?.openIndex)
    assertEquals(sample.lastIndexOf('}'), match?.closeIndex)
  }

  @Test
  fun zipPathTraversalCheck_rejectsEscapedPaths() {
    val root = Files.createTempDirectory("appforge_zip_test").toFile()
    try {
      val rootCanon = root.canonicalPath
      val badCandidate = File(root, "../../etc/passwd").canonicalPath
      assertFalse(
        badCandidate == rootCanon || badCandidate.startsWith("$rootCanon${File.separator}")
      )
      val goodCandidate = File(root, "src/Main.kt").canonicalPath
      assertTrue(goodCandidate.startsWith("$rootCanon${File.separator}"))
    } finally {
      root.deleteRecursively()
    }
  }
}
