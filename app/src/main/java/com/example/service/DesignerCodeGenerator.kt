package com.example.service

import com.example.domain.model.DesignerAlignment
import com.example.domain.model.DesignerComponentType
import com.example.domain.model.DesignerTargetCode
import com.example.domain.model.UiNode

object DesignerCodeGenerator {

  fun generateCode(nodes: List<UiNode>, target: DesignerTargetCode, packageId: String): String {
    val cleanPkg = packageId.ifBlank { "com.appforge.sample" }
    return when (target) {
      DesignerTargetCode.JETPACK_COMPOSE -> generateCompose(nodes, cleanPkg)
      DesignerTargetCode.ANDROID_XML -> generateAndroidXml(nodes)
      DesignerTargetCode.HTML_CSS -> generateHtml(nodes)
    }
  }

  private fun generateCompose(nodes: List<UiNode>, pkg: String): String {
    val sb = StringBuilder()
    sb.appendLine("package $pkg.ui")
    sb.appendLine()
    sb.appendLine("import androidx.compose.foundation.layout.*")
    sb.appendLine("import androidx.compose.foundation.rememberScrollState")
    sb.appendLine("import androidx.compose.foundation.shape.RoundedCornerShape")
    sb.appendLine("import androidx.compose.foundation.verticalScroll")
    sb.appendLine("import androidx.compose.material.icons.Icons")
    sb.appendLine("import androidx.compose.material.icons.filled.Home")
    sb.appendLine("import androidx.compose.material.icons.filled.Settings")
    sb.appendLine("import androidx.compose.material3.*")
    sb.appendLine("import androidx.compose.runtime.*")
    sb.appendLine("import androidx.compose.ui.Alignment")
    sb.appendLine("import androidx.compose.ui.Modifier")
    sb.appendLine("import androidx.compose.ui.unit.dp")
    sb.appendLine("import androidx.compose.ui.unit.sp")
    sb.appendLine()
    sb.appendLine("@Composable")
    sb.appendLine("fun DesignerScreen() {")
    sb.appendLine("  var inputValue by remember { mutableStateOf(\"\") }")
    sb.appendLine("  Column(")
    sb.appendLine("    modifier = Modifier.fillMaxSize().padding(16.dp),")
    sb.appendLine("    verticalArrangement = Arrangement.spacedBy(12.dp),")
    sb.appendLine("  ) {")
    nodes.forEach { emitComposeNode(sb, it, "    ") }
    sb.appendLine("  }")
    sb.appendLine("}")
    return sb.toString()
  }

  private fun emitComposeNode(sb: StringBuilder, node: UiNode, indent: String) {
    val alignMod =
      when (node.alignment) {
        DesignerAlignment.STRETCH -> ".fillMaxWidth()"
        DesignerAlignment.CENTER -> ".align(Alignment.CenterHorizontally)"
        DesignerAlignment.END -> ".align(Alignment.End)"
        DesignerAlignment.START -> ".align(Alignment.Start)"
      }
    when (node.type) {
      DesignerComponentType.CONTAINER -> {
        sb.appendLine(
          "${indent}Column(modifier = Modifier$alignMod.padding(${node.paddingDp}.dp), verticalArrangement = Arrangement.spacedBy(${node.spacingDp}.dp)) {"
        )
        node.children.forEach { emitComposeNode(sb, it, "$indent  ") }
        sb.appendLine("$indent}")
      }
      DesignerComponentType.SCROLL_CONTAINER -> {
        sb.appendLine(
          "${indent}Column(modifier = Modifier$alignMod.verticalScroll(rememberScrollState()).padding(${node.paddingDp}.dp), verticalArrangement = Arrangement.spacedBy(${node.spacingDp}.dp)) {"
        )
        node.children.forEach { emitComposeNode(sb, it, "$indent  ") }
        sb.appendLine("$indent}")
      }
      DesignerComponentType.CARD -> {
        sb.appendLine(
          "${indent}ElevatedCard(modifier = Modifier$alignMod, shape = RoundedCornerShape(${node.cornerRadiusDp}.dp)) {"
        )
        sb.appendLine(
          "${indent}  Column(modifier = Modifier.padding(${node.paddingDp}.dp), verticalArrangement = Arrangement.spacedBy(${node.spacingDp}.dp)) {"
        )
        if (node.textValue.isNotBlank()) {
          sb.appendLine("${indent}    Text(\"${escape(node.textValue)}\", fontSize = ${node.fontSizeSp}.sp)")
        }
        node.children.forEach { emitComposeNode(sb, it, "$indent    ") }
        sb.appendLine("$indent  }")
        sb.appendLine("$indent}")
      }
      DesignerComponentType.BUTTON -> {
        val label = node.textValue.ifBlank { node.label }
        sb.appendLine(
          "${indent}Button(onClick = {}, modifier = Modifier$alignMod, shape = RoundedCornerShape(${node.cornerRadiusDp}.dp)) {"
        )
        sb.appendLine("${indent}  Text(\"${escape(label)}\", fontSize = ${node.fontSizeSp}.sp)")
        sb.appendLine("$indent}")
      }
      DesignerComponentType.TEXT_FIELD -> {
        val hint = node.hintValue.ifBlank { node.label }
        sb.appendLine(
          "${indent}OutlinedTextField(value = inputValue, onValueChange = { inputValue = it }, label = { Text(\"${escape(hint)}\") }, modifier = Modifier$alignMod)"
        )
      }
      DesignerComponentType.TEXT_LABEL -> {
        val text = node.textValue.ifBlank { node.label }
        sb.appendLine(
          "${indent}Text(text = \"${escape(text)}\", fontSize = ${node.fontSizeSp}.sp, modifier = Modifier$alignMod)"
        )
      }
      DesignerComponentType.IMAGE -> {
        sb.appendLine(
          "${indent}Surface(modifier = Modifier$alignMod.height(140.dp), shape = RoundedCornerShape(${node.cornerRadiusDp}.dp), tonalElevation = ${node.elevationDp}.dp) {"
        )
        sb.appendLine("${indent}  Box(contentAlignment = Alignment.Center) { Text(\"Media: ${escape(node.label)}\") }")
        sb.appendLine("$indent}")
      }
      DesignerComponentType.NAV_BAR -> {
        sb.appendLine("${indent}NavigationBar(modifier = Modifier.fillMaxWidth()) {")
        sb.appendLine("${indent}  NavigationBarItem(selected = true, onClick = {}, icon = { Icon(Icons.Filled.Home, null) }, label = { Text(\"Home\") })")
        sb.appendLine("${indent}  NavigationBarItem(selected = false, onClick = {}, icon = { Icon(Icons.Filled.Settings, null) }, label = { Text(\"Settings\") })")
        sb.appendLine("$indent}")
      }
      DesignerComponentType.LIST_VIEW -> {
        val items = node.textValue.split(",").map { it.trim() }.filter { it.isNotEmpty() }.ifEmpty { listOf("Item 1", "Item 2") }
        items.forEach { item ->
          sb.appendLine("${indent}ListItem(headlineContent = { Text(\"${escape(item)}\") })")
        }
      }
      DesignerComponentType.DIALOG_PREVIEW -> {
        sb.appendLine("${indent}Card(modifier = Modifier$alignMod, shape = RoundedCornerShape(${node.cornerRadiusDp}.dp)) {")
        sb.appendLine("${indent}  Column(modifier = Modifier.padding(${node.paddingDp}.dp)) {")
        sb.appendLine("${indent}    Text(\"${escape(node.label)}\", style = MaterialTheme.typography.titleMedium)")
        sb.appendLine("${indent}    Text(\"${escape(node.textValue.ifBlank { "Dialog message preview" })}\")")
        sb.appendLine("$indent  }")
        sb.appendLine("$indent}")
      }
    }
  }

  private fun generateAndroidXml(nodes: List<UiNode>): String {
    val sb = StringBuilder()
    sb.appendLine("<?xml version=\"1.0\" encoding=\"utf-8\"?>")
    sb.appendLine("<ScrollView xmlns:android=\"http://schemas.android.com/apk/res/android\"")
    sb.appendLine("    android:layout_width=\"match_parent\"")
    sb.appendLine("    android:layout_height=\"match_parent\">")
    sb.appendLine("    <LinearLayout")
    sb.appendLine("        android:layout_width=\"match_parent\"")
    sb.appendLine("        android:layout_height=\"wrap_content\"")
    sb.appendLine("        android:orientation=\"vertical\"")
    sb.appendLine("        android:padding=\"16dp\">")
    nodes.forEach { emitXmlNode(sb, it, "        ") }
    sb.appendLine("    </LinearLayout>")
    sb.appendLine("</ScrollView>")
    return sb.toString()
  }

  private fun emitXmlNode(sb: StringBuilder, node: UiNode, indent: String) {
    val widthAttr = if (node.alignment == DesignerAlignment.STRETCH) "match_parent" else "wrap_content"
    when (node.type) {
      DesignerComponentType.CONTAINER,
      DesignerComponentType.SCROLL_CONTAINER,
      DesignerComponentType.CARD -> {
        sb.appendLine("$indent<LinearLayout")
        sb.appendLine("$indent    android:layout_width=\"$widthAttr\"")
        sb.appendLine("$indent    android:layout_height=\"wrap_content\"")
        sb.appendLine("$indent    android:orientation=\"vertical\"")
        sb.appendLine("$indent    android:padding=\"${node.paddingDp}dp\">")
        if (node.textValue.isNotBlank()) {
          sb.appendLine("$indent    <TextView android:layout_width=\"wrap_content\" android:layout_height=\"wrap_content\" android:text=\"${escape(node.textValue)}\" />")
        }
        node.children.forEach { emitXmlNode(sb, it, "$indent    ") }
        sb.appendLine("$indent</LinearLayout>")
      }
      DesignerComponentType.BUTTON -> {
        sb.appendLine("$indent<Button")
        sb.appendLine("$indent    android:layout_width=\"$widthAttr\"")
        sb.appendLine("$indent    android:layout_height=\"wrap_content\"")
        sb.appendLine("$indent    android:text=\"${escape(node.textValue.ifBlank { node.label })}\" />")
      }
      DesignerComponentType.TEXT_FIELD -> {
        sb.appendLine("$indent<EditText")
        sb.appendLine("$indent    android:layout_width=\"$widthAttr\"")
        sb.appendLine("$indent    android:layout_height=\"wrap_content\"")
        sb.appendLine("$indent    android:hint=\"${escape(node.hintValue.ifBlank { node.label })}\" />")
      }
      DesignerComponentType.TEXT_LABEL -> {
        sb.appendLine("$indent<TextView")
        sb.appendLine("$indent    android:layout_width=\"$widthAttr\"")
        sb.appendLine("$indent    android:layout_height=\"wrap_content\"")
        sb.appendLine("$indent    android:text=\"${escape(node.textValue.ifBlank { node.label })}\"")
        sb.appendLine("$indent    android:textSize=\"${node.fontSizeSp}sp\" />")
      }
      DesignerComponentType.IMAGE -> {
        sb.appendLine("$indent<ImageView")
        sb.appendLine("$indent    android:layout_width=\"$widthAttr\"")
        sb.appendLine("$indent    android:layout_height=\"140dp\"")
        sb.appendLine("$indent    android:contentDescription=\"${escape(node.label)}\" />")
      }
      DesignerComponentType.NAV_BAR,
      DesignerComponentType.LIST_VIEW,
      DesignerComponentType.DIALOG_PREVIEW -> {
        sb.appendLine("$indent<TextView")
        sb.appendLine("$indent    android:layout_width=\"$widthAttr\"")
        sb.appendLine("$indent    android:layout_height=\"wrap_content\"")
        sb.appendLine("$indent    android:padding=\"${node.paddingDp}dp\"")
        sb.appendLine("$indent    android:text=\"[${node.type.displayName}] ${escape(node.textValue.ifBlank { node.label })}\" />")
      }
    }
  }

  private fun generateHtml(nodes: List<UiNode>): String {
    val sb = StringBuilder()
    sb.appendLine("<!DOCTYPE html>")
    sb.appendLine("<html lang=\"en\">")
    sb.appendLine("<head>")
    sb.appendLine("  <meta charset=\"UTF-8\" />")
    sb.appendLine("  <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\" />")
    sb.appendLine("  <title>APPFORGE X Visual Layout</title>")
    sb.appendLine("  <style>")
    sb.appendLine("    body { margin: 0; padding: 20px; background: #0b0f17; color: #f1f5f9; font-family: system-ui, sans-serif; }")
    sb.appendLine("    .stack { display: flex; flex-direction: column; gap: 12px; max-width: 560px; margin: auto; }")
    sb.appendLine("    .card { padding: 16px; border-radius: 16px; background: rgba(255,255,255,0.06); border: 1px solid rgba(255,255,255,0.14); }")
    sb.appendLine("    .btn { padding: 12px 18px; border-radius: 12px; border: none; background: #00e5ff; color: #06121c; font-weight: 700; }")
    sb.appendLine("    input { padding: 12px; border-radius: 10px; border: 1px solid rgba(255,255,255,0.2); background: rgba(0,0,0,0.25); color: #fff; }")
    sb.appendLine("  </style>")
    sb.appendLine("</head>")
    sb.appendLine("<body>")
    sb.appendLine("  <div class=\"stack\">")
    nodes.forEach { emitHtmlNode(sb, it, "    ") }
    sb.appendLine("  </div>")
    sb.appendLine("</body>")
    sb.appendLine("</html>")
    return sb.toString()
  }

  private fun emitHtmlNode(sb: StringBuilder, node: UiNode, indent: String) {
    when (node.type) {
      DesignerComponentType.CONTAINER,
      DesignerComponentType.SCROLL_CONTAINER,
      DesignerComponentType.CARD -> {
        sb.appendLine("$indent<section class=\"card\" style=\"padding:${node.paddingDp}px;border-radius:${node.cornerRadiusDp}px;\">")
        if (node.textValue.isNotBlank()) sb.appendLine("$indent  <p>${escapeHtml(node.textValue)}</p>")
        node.children.forEach { emitHtmlNode(sb, it, "$indent  ") }
        sb.appendLine("$indent</section>")
      }
      DesignerComponentType.BUTTON ->
        sb.appendLine("$indent<button class=\"btn\">${escapeHtml(node.textValue.ifBlank { node.label })}</button>")
      DesignerComponentType.TEXT_FIELD ->
        sb.appendLine("$indent<input type=\"text\" placeholder=\"${escapeHtml(node.hintValue.ifBlank { node.label })}\" />")
      DesignerComponentType.TEXT_LABEL ->
        sb.appendLine("$indent<h2 style=\"font-size:${node.fontSizeSp}px;margin:0;\">${escapeHtml(node.textValue.ifBlank { node.label })}</h2>")
      DesignerComponentType.IMAGE ->
        sb.appendLine("$indent<div class=\"card\" style=\"text-align:center;\">Media: ${escapeHtml(node.label)}</div>")
      DesignerComponentType.NAV_BAR ->
        sb.appendLine("$indent<nav class=\"card\">${escapeHtml(node.textValue.ifBlank { "Home • Projects • Settings" })}</nav>")
      DesignerComponentType.LIST_VIEW ->
        sb.appendLine("$indent<ul class=\"card\"><li>${escapeHtml(node.textValue.ifBlank { node.label })}</li></ul>")
      DesignerComponentType.DIALOG_PREVIEW ->
        sb.appendLine("$indent<dialog open class=\"card\"><strong>${escapeHtml(node.label)}</strong><p>${escapeHtml(node.textValue)}</p></dialog>")
    }
  }

  private fun escape(raw: String): String =
    raw.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ")

  private fun escapeHtml(raw: String): String =
    raw.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
}
