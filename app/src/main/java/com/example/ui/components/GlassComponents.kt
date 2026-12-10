package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalAppForgeColors

@Composable
fun StudioBackdrop(
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  val ext = LocalAppForgeColors.current
  val bg = MaterialTheme.colorScheme.background
  val glowPrimary = ext.neonPrimary.copy(alpha = if (ext.isDark) 0.12f else 0.08f)
  val glowSecondary = ext.neonSecondary.copy(alpha = if (ext.isDark) 0.11f else 0.06f)
  val gridColor =
    if (ext.isDark) Color.White.copy(alpha = 0.03f) else Color.Black.copy(alpha = 0.03f)

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(bg)
        .drawBehind {
          drawRect(
            brush =
              Brush.radialGradient(
                colors = listOf(glowPrimary, Color.Transparent),
                center = Offset(size.width * 0.88f, size.height * 0.08f),
                radius = size.maxDimension * 0.55f,
              )
          )
          drawRect(
            brush =
              Brush.radialGradient(
                colors = listOf(glowSecondary, Color.Transparent),
                center = Offset(size.width * 0.12f, size.height * 0.85f),
                radius = size.maxDimension * 0.5f,
              )
          )
          val step = 36.dp.toPx()
          var x = 0f
          while (x < size.width) {
            drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
            x += step
          }
          var y = 0f
          while (y < size.height) {
            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
            y += step
          }
        }
  ) {
    content()
  }
}

@Composable
fun GlassCard(
  modifier: Modifier = Modifier,
  cornerRadius: Dp = 20.dp,
  highlighted: Boolean = false,
  onClick: (() -> Unit)? = null,
  contentPadding: PaddingValues = PaddingValues(16.dp),
  content: @Composable ColumnScope.() -> Unit,
) {
  val ext = LocalAppForgeColors.current
  val borderColor =
    if (highlighted) ext.neonPrimary.copy(alpha = 0.55f) else ext.glassBorder
  val surfaceColor =
    if (highlighted) ext.glassSurfaceStrong else ext.glassSurface

  Surface(
    modifier =
      modifier
        .clip(RoundedCornerShape(cornerRadius))
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    shape = RoundedCornerShape(cornerRadius),
    color = surfaceColor,
    tonalElevation = if (highlighted) 4.dp else 1.dp,
    border = BorderStroke(1.dp, borderColor),
  ) {
    Column(modifier = Modifier.padding(contentPadding), content = content)
  }
}

@Composable
fun StatusPill(
  text: String,
  color: Color,
  modifier: Modifier = Modifier,
  icon: ImageVector? = null,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(50),
    color = color.copy(alpha = 0.15f),
    border = BorderStroke(1.dp, color.copy(alpha = 0.42f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      if (icon != null) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = color,
          modifier = Modifier.size(13.dp),
        )
      } else {
        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(color))
      }
      Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = color,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun SectionHeader(
  title: String,
  subtitle: String? = null,
  actionText: String? = null,
  onAction: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val ext = LocalAppForgeColors.current
  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onBackground,
      )
      if (!subtitle.isNullOrBlank()) {
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    if (!actionText.isNullOrBlank() && onAction != null) {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = ext.neonPrimary.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, ext.neonPrimary.copy(alpha = 0.35f)),
        modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onAction),
      ) {
        Text(
          text = actionText,
          style = MaterialTheme.typography.labelMedium,
          color = ext.neonPrimary,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
        )
      }
    }
  }
}

@Composable
fun QuickMetricTile(
  label: String,
  value: String,
  icon: ImageVector,
  accentColor: Color,
  modifier: Modifier = Modifier,
) {
  GlassCard(
    modifier = modifier,
    cornerRadius = 18.dp,
    contentPadding = PaddingValues(14.dp),
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Box(
        modifier =
          Modifier.size(36.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(accentColor.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = label,
          tint = accentColor,
          modifier = Modifier.size(19.dp),
        )
      }
      Spacer(Modifier.width(10.dp))
      Column {
        Text(
          text = value,
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
        )
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

fun formatByteSize(bytes: Long): String {
  if (bytes < 1024) return "$bytes B"
  val kb = bytes / 1024.0
  if (kb < 1024) return "%.1f KB".format(kb)
  val mb = kb / 1024.0
  return "%.2f MB".format(mb)
}
