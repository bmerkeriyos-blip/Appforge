package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BuildCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.EngineAdapterInfo
import com.example.domain.model.EngineCompatibility
import com.example.domain.model.EngineConnectionStatus
import com.example.domain.model.StudioSettings
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalAppForgeColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EnginesScreen(
  engines: List<EngineAdapterInfo>,
  settings: StudioSettings,
  remoteHealthResult: String?,
  isTestingRemote: Boolean,
  onSaveRemoteConfig: (url: String, token: String, aiaUrl: String) -> Unit,
  onTestRemoteConnection: (url: String, token: String) -> Unit,
  onOpenBuildCenter: () -> Unit,
) {
  val ext = LocalAppForgeColors.current
  var remoteUrl by remember(settings.remoteBuildUrl) { mutableStateOf(settings.remoteBuildUrl) }
  var remoteToken by remember(settings.remoteBuildToken) { mutableStateOf(settings.remoteBuildToken) }
  var aiaUrl by remember(settings.remoteAiaBuildUrl) { mutableStateOf(settings.remoteAiaBuildUrl) }

  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("engines_screen"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      SectionHeader(
        title = "Development Engine Center",
        subtitle = "Modular on-device & remote toolchain adapters",
        actionText = "Build Queue",
        onAction = onOpenBuildCenter,
      )
    }

    items(engines, key = { it.id }) { engine ->
      val connColor =
        when (engine.connectionStatus) {
          EngineConnectionStatus.LOCAL_READY -> ext.success
          EngineConnectionStatus.REMOTE_CONFIGURED -> ext.neonPrimary
          EngineConnectionStatus.NOT_CONNECTED -> ext.warning
        }
      val compatColor =
        when (engine.compatibility) {
          EngineCompatibility.COMPATIBLE -> ext.success
          EngineCompatibility.LIMITED -> ext.neonSecondary
          EngineCompatibility.EXTERNAL_REQUIRED -> ext.warning
        }

      GlassCard(highlighted = engine.connectionStatus != EngineConnectionStatus.NOT_CONNECTED) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(Icons.Filled.Dns, null, tint = ext.neonPrimary, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(10.dp))
            Column {
              Text(engine.category.displayName, style = MaterialTheme.typography.labelSmall, color = ext.neonPrimary)
              Text(engine.name, style = MaterialTheme.typography.titleMedium)
            }
          }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          StatusPill(text = engine.connectionStatus.label, color = connColor)
          StatusPill(text = engine.compatibility.label, color = compatColor)
        }
        Spacer(Modifier.height(10.dp))
        Text(engine.description, style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(8.dp))
        Text(
          "Capability: ${engine.buildCapability}",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(4.dp))
        Text(
          "Diagnostics: ${engine.diagnosticsSummary}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          engine.supportedFormats.forEach { fmt ->
            StatusPill(text = fmt.shortTag, color = ext.neonSecondary)
          }
        }
        Spacer(Modifier.height(10.dp))
        GlassCard(
          cornerRadius = 12.dp,
          contentPadding = PaddingValues(10.dp),
        ) {
          Row(verticalAlignment = Alignment.Top) {
            Icon(Icons.Filled.Info, null, tint = ext.neonPrimary, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text(
              engine.setupInstructions,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }

    // Remote Cloud Build Provider Configuration Card
    item {
      GlassCard(highlighted = true) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Filled.Link, null, tint = ext.neonPrimary)
          Spacer(Modifier.width(8.dp))
          Text("Remote Build Provider Connectors", style = MaterialTheme.typography.titleLarge)
        }
        Spacer(Modifier.height(6.dp))
        Text(
          "Connect a self-hosted Gradle/Android SDK runner (accepting multipart POST /build and GET /health) or an MIT App Inventor BuildServer.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
          value = remoteUrl,
          onValueChange = { remoteUrl = it },
          label = { Text("Remote Android / Gradle Runner URL") },
          placeholder = { Text("https://builder.yourdomain.dev") },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().testTag("remote_gradle_url_input"),
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
          value = remoteToken,
          onValueChange = { remoteToken = it },
          label = { Text("Bearer Auth Token (Optional)") },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
          value = aiaUrl,
          onValueChange = { aiaUrl = it },
          label = { Text("App Inventor BuildServer URL (Optional)") },
          placeholder = { Text("http://buildserver.local:9990/buildserver/build-all-from-zip-async") },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth(),
        )
        if (!remoteHealthResult.isNullOrBlank()) {
          Spacer(Modifier.height(8.dp))
          StatusPill(
            text = remoteHealthResult,
            color = if (remoteHealthResult.startsWith("Connected")) ext.success else ext.danger,
            icon = if (remoteHealthResult.startsWith("Connected")) Icons.Filled.CheckCircle else Icons.Filled.BuildCircle,
          )
        }
        Spacer(Modifier.height(12.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = { onTestRemoteConnection(remoteUrl, remoteToken) },
            enabled = remoteUrl.isNotBlank() && !isTestingRemote,
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(14.dp),
          ) {
            if (isTestingRemote) {
              CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
            } else {
              Text("Test /health")
            }
          }
          Button(
            onClick = { onSaveRemoteConfig(remoteUrl, remoteToken, aiaUrl) },
            modifier = Modifier.weight(1f).testTag("save_engines_config_btn"),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = ext.neonPrimary,
                contentColor = Color(0xFF05111A),
              ),
            shape = RoundedCornerShape(14.dp),
          ) {
            Icon(Icons.Filled.Save, null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Save Config")
          }
        }
      }
    }

    item { Spacer(Modifier.height(12.dp)) }
  }
}
