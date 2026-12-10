package com.example.service

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import com.example.domain.model.CodeLanguage
import org.json.JSONArray
import org.json.JSONObject

object SyntaxHighlighter {

  private val kotlinKeywords =
    setOf(
      "package", "import", "class", "interface", "object", "fun", "val", "var",
      "return", "if", "else", "when", "for", "while", "do", "try", "catch",
      "finally", "throw", "true", "false", "null", "override", "private",
      "public", "internal", "protected", "data", "sealed", "enum", "suspend",
      "companion", "in", "is", "as", "by", "init", "this", "super",
    )

  private val javaKeywords =
    setOf(
      "package", "import", "public", "private", "protected", "class", "interface",
      "extends", "implements", "void", "int", "long", "double", "float", "boolean",
      "return", "if", "else", "switch", "case", "for", "while", "try", "catch",
      "new", "this", "super", "static", "final", "true", "false", "null", "override",
    )

  private val jsKeywords =
    setOf(
      "import", "export", "default", "function", "const", "let", "var", "return",
      "if", "else", "for", "while", "switch", "case", "try", "catch", "async",
      "await", "true", "false", "null", "undefined", "class", "new", "from",
    )

  private val dartKeywords =
    setOf(
      "import", "void", "class", "extends", "with", "const", "final", "var",
      "return", "if", "else", "for", "while", "true", "false", "null", "override",
      "super", "required", "Widget", "BuildContext", "StatelessWidget", "StatefulWidget",
    )

  data class BracketMatch(val openIndex: Int, val closeIndex: Int)

  fun findMatchingBracket(text: String, cursorIndex: Int): BracketMatch? {
    if (text.isEmpty()) return null
    val idx =
      when {
        cursorIndex in text.indices && text[cursorIndex] in "{}()[]" -> cursorIndex
        cursorIndex - 1 in text.indices && text[cursorIndex - 1] in "{}()[]" -> cursorIndex - 1
        else -> return null
      }
    val ch = text[idx]
    val (target, dir) =
      when (ch) {
        '{' -> '}' to 1
        '(' -> ')' to 1
        '[' -> ']' to 1
        '}' -> '{' to -1
        ')' -> '(' to -1
        ']' -> '[' to -1
        else -> return null
      }
    var depth = 0
    var i = idx
    while (i in text.indices) {
      val c = text[i]
      if (c == ch) depth++
      else if (c == target) {
        depth--
        if (depth == 0) {
          return if (dir > 0) BracketMatch(idx, i) else BracketMatch(i, idx)
        }
      }
      i += dir
    }
    return null
  }

  fun highlight(
    code: String,
    language: CodeLanguage,
    isDark: Boolean,
    accentColor: Color,
    bracketMatch: BracketMatch? = null,
  ): AnnotatedString {
    val keywordColor = if (isDark) Color(0xFF7DD3FC) else Color(0xFF0369A1)
    val stringColor = if (isDark) Color(0xFF6EE7B7) else Color(0xFF047857)
    val commentColor = if (isDark) Color(0xFF64748B) else Color(0xFF6B7280)
    val numberColor = if (isDark) Color(0xFFFBBF24) else Color(0xFFB45309)
    val annotationColor = if (isDark) Color(0xFFC084FC) else Color(0xFF7E22CE)
    val tagColor = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)

    return buildAnnotatedString {
      append(code)
      when (language) {
        CodeLanguage.KOTLIN,
        CodeLanguage.JAVA,
        CodeLanguage.JAVASCRIPT,
        CodeLanguage.GRADLE,
        CodeLanguage.DART -> {
          val kw =
            when (language) {
              CodeLanguage.KOTLIN, CodeLanguage.GRADLE -> kotlinKeywords
              CodeLanguage.JAVA -> javaKeywords
              CodeLanguage.JAVASCRIPT -> jsKeywords
              CodeLanguage.DART -> dartKeywords
              else -> emptySet()
            }
          // Annotations
          Regex("""@[A-Za-z_][A-Za-z0-9_]*""").findAll(code).forEach {
            addStyle(SpanStyle(color = annotationColor), it.range.first, it.range.last + 1)
          }
          // Keywords
          Regex("""\b[A-Za-z_][A-Za-z0-9_]*\b""").findAll(code).forEach {
            if (it.value in kw) {
              addStyle(
                SpanStyle(color = keywordColor, fontWeight = FontWeight.SemiBold),
                it.range.first,
                it.range.last + 1,
              )
            }
          }
          // Numbers
          Regex("""\b\d+(\.\d+)?\b""").findAll(code).forEach {
            addStyle(SpanStyle(color = numberColor), it.range.first, it.range.last + 1)
          }
          // Strings
          Regex(""""([^"\\]|\\.)*"|'([^'\\]|\\.)*'""").findAll(code).forEach {
            addStyle(SpanStyle(color = stringColor), it.range.first, it.range.last + 1)
          }
          // Comments last so they override
          Regex("""//.*""", RegexOption.MULTILINE).findAll(code).forEach {
            addStyle(SpanStyle(color = commentColor), it.range.first, it.range.last + 1)
          }
          Regex("""/\*[\s\S]*?\*/""").findAll(code).forEach {
            addStyle(SpanStyle(color = commentColor), it.range.first, it.range.last + 1)
          }
        }

        CodeLanguage.XML, CodeLanguage.HTML -> {
          Regex("""</?[A-Za-z0-9_:-]+|/>|>""").findAll(code).forEach {
            addStyle(
              SpanStyle(color = tagColor, fontWeight = FontWeight.SemiBold),
              it.range.first,
              it.range.last + 1,
            )
          }
          Regex("""[A-Za-z0-9_:-]+(?==)""").findAll(code).forEach {
            addStyle(SpanStyle(color = annotationColor), it.range.first, it.range.last + 1)
          }
          Regex(""""[^"]*"""").findAll(code).forEach {
            addStyle(SpanStyle(color = stringColor), it.range.first, it.range.last + 1)
          }
          Regex("""<!--[\s\S]*?-->""").findAll(code).forEach {
            addStyle(SpanStyle(color = commentColor), it.range.first, it.range.last + 1)
          }
        }

        CodeLanguage.CSS -> {
          Regex("""[a-z-]+(?=\s*:)""").findAll(code).forEach {
            addStyle(SpanStyle(color = keywordColor), it.range.first, it.range.last + 1)
          }
          Regex("""#[0-9a-fA-F]{3,8}\b|\b\d+(px|rem|em|vh|vw|%)\b""").findAll(code).forEach {
            addStyle(SpanStyle(color = numberColor), it.range.first, it.range.last + 1)
          }
          Regex("""/\*[\s\S]*?\*/""").findAll(code).forEach {
            addStyle(SpanStyle(color = commentColor), it.range.first, it.range.last + 1)
          }
        }

        CodeLanguage.JSON -> {
          Regex(""""[^"\\]*"(?=\s*:)""").findAll(code).forEach {
            addStyle(
              SpanStyle(color = keywordColor, fontWeight = FontWeight.SemiBold),
              it.range.first,
              it.range.last + 1,
            )
          }
          Regex(""":\s*"([^"\\]|\\.)*"""").findAll(code).forEach {
            addStyle(SpanStyle(color = stringColor), it.range.first + 1, it.range.last + 1)
          }
          Regex("""\b(true|false|null|\d+(\.\d+)?)\b""").findAll(code).forEach {
            addStyle(SpanStyle(color = numberColor), it.range.first, it.range.last + 1)
          }
        }

        CodeLanguage.YAML, CodeLanguage.PROPERTIES -> {
          Regex("""^[A-Za-z0-9_.-]+(?=\s*[:=])""", RegexOption.MULTILINE).findAll(code).forEach {
            addStyle(
              SpanStyle(color = keywordColor, fontWeight = FontWeight.SemiBold),
              it.range.first,
              it.range.last + 1,
            )
          }
          Regex("""#.*""", RegexOption.MULTILINE).findAll(code).forEach {
            addStyle(SpanStyle(color = commentColor), it.range.first, it.range.last + 1)
          }
        }

        CodeLanguage.PLAINTEXT -> Unit
      }

      if (bracketMatch != null) {
        val bg = accentColor.copy(alpha = 0.28f)
        if (bracketMatch.openIndex in code.indices) {
          addStyle(
            SpanStyle(background = bg, color = accentColor, fontWeight = FontWeight.Bold),
            bracketMatch.openIndex,
            bracketMatch.openIndex + 1,
          )
        }
        if (bracketMatch.closeIndex in code.indices) {
          addStyle(
            SpanStyle(background = bg, color = accentColor, fontWeight = FontWeight.Bold),
            bracketMatch.closeIndex,
            bracketMatch.closeIndex + 1,
          )
        }
      }
    }
  }

  fun formatCode(code: String, language: CodeLanguage): Pair<String, Boolean> {
    return when (language) {
      CodeLanguage.JSON -> {
        val trimmed = code.trim()
        runCatching {
            val formatted =
              if (trimmed.startsWith("[")) JSONArray(trimmed).toString(2)
              else JSONObject(trimmed).toString(2)
            formatted to true
          }
          .getOrDefault(code to false)
      }
      CodeLanguage.KOTLIN,
      CodeLanguage.JAVA,
      CodeLanguage.JAVASCRIPT,
      CodeLanguage.CSS,
      CodeLanguage.GRADLE,
      CodeLanguage.DART -> {
        var indent = 0
        val out = StringBuilder()
        code.lines().forEach { rawLine ->
          val trimmed = rawLine.trim()
          if (trimmed.startsWith("}") || trimmed.startsWith("]") || trimmed.startsWith(")")) {
            indent = (indent - 1).coerceAtLeast(0)
          }
          if (trimmed.isNotEmpty()) {
            out.append("  ".repeat(indent)).append(trimmed).append('\n')
          } else {
            out.append('\n')
          }
          val openDelta = trimmed.count { it == '{' } - trimmed.count { it == '}' }
          if (openDelta > 0) indent += openDelta
        }
        out.toString().trimEnd() + "\n" to true
      }
      CodeLanguage.XML, CodeLanguage.HTML -> {
        var indent = 0
        val out = StringBuilder()
        code.lines().forEach { rawLine ->
          val trimmed = rawLine.trim()
          if (trimmed.startsWith("</")) {
            indent = (indent - 1).coerceAtLeast(0)
          }
          if (trimmed.isNotEmpty()) {
            out.append("  ".repeat(indent)).append(trimmed).append('\n')
          } else {
            out.append('\n')
          }
          val isOpeningTag =
            trimmed.startsWith("<") &&
              !trimmed.startsWith("</") &&
              !trimmed.startsWith("<?") &&
              !trimmed.startsWith("<!") &&
              !trimmed.endsWith("/>") &&
              !trimmed.contains("</")
          if (isOpeningTag) indent++
        }
        out.toString().trimEnd() + "\n" to true
      }
      else -> code to false
    }
  }
}
