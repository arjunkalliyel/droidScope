package com.example.droidscope.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.droidscope.data.UNAVAILABLE
import com.example.droidscope.ui.theme.*

val CardShape = RoundedCornerShape(18.dp)

@Composable
fun DsCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    padding: Dp = 16.dp,
    brush: Brush? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .clip(CardShape)
            .then(if (brush != null) Modifier.background(brush) else Modifier.background(DsCard))
            .border(1.dp, DsStroke.copy(alpha = 0.6f), CardShape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(padding),
        content = content,
    )
}

@Composable
fun DsTopBar(title: String, onBack: (() -> Unit)?, actions: @Composable RowScope.() -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = DsTextPrimary)
            }
        } else Spacer(Modifier.width(12.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, color = DsTextPrimary, modifier = Modifier.weight(1f))
        actions()
    }
}

@Composable
fun GradientButton(text: String, modifier: Modifier = Modifier, icon: ImageVector? = null, onClick: () -> Unit) {
    Row(
        modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(DsAccent.current.gradient)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Dark label on the soft accent gradient keeps text readable without harsh contrast.
        Text(text, style = MaterialTheme.typography.labelLarge, color = DsOnAccent, fontWeight = FontWeight.SemiBold)
        if (icon != null) {
            Spacer(Modifier.width(8.dp))
            Icon(icon, null, tint = DsOnAccent, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
fun SegmentedTabs(tabs: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(DsCard)
            .border(1.dp, DsStroke.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
            .padding(4.dp),
    ) {
        tabs.forEachIndexed { i, t ->
            val sel = i == selected
            val accent = DsAccent.current
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .then(if (sel) Modifier.background(Brush.verticalGradient(listOf(accent.end.copy(alpha = .55f), accent.main.copy(alpha = .4f)))) else Modifier)
                    .clickable { onSelect(i) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    t, style = MaterialTheme.typography.labelMedium,
                    color = if (sel) DsTextPrimary else DsTextSecondary,
                    fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Medium,
                )
            }
        }
    }
}

@Composable
fun InfoRow(label: String, value: String, valueColor: Color = DsTextPrimary) {
    val unavailable = value == UNAVAILABLE
    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = DsTextSecondary, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(12.dp))
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (unavailable) FontWeight.Normal else FontWeight.SemiBold,
            color = if (unavailable) DsTextMuted else valueColor,
            textAlign = TextAlign.End,
            maxLines = 2, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 220.dp),
        )
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.titleMedium, color = DsTextPrimary, modifier = modifier.padding(bottom = 6.dp))
}

@Composable
fun IconBadge(icon: ImageVector, tint: Color, size: Dp = 44.dp, iconSize: Dp = 22.dp) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(size * 0.3f))
            .background(Brush.linearGradient(listOf(tint.copy(alpha = .26f), tint.copy(alpha = .14f)))),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = tint, modifier = Modifier.size(iconSize)) }
}

@Composable
fun GlowIcon(icon: ImageVector, tint: Color, size: Dp = 40.dp) {
    Box(
        Modifier.size(size).clip(CircleShape).background(tint.copy(alpha = .14f)),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = tint, modifier = Modifier.size(size * 0.55f)) }
}

@Composable
fun MetricTile(icon: ImageVector, tint: Color, label: String, value: String, modifier: Modifier = Modifier) {
    DsCard(modifier, padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GlowIcon(icon, tint, 36.dp)
            Spacer(Modifier.width(10.dp))
            Column {
                Text(label, style = MaterialTheme.typography.bodySmall, color = DsTextSecondary)
                Text(
                    value, style = MaterialTheme.typography.titleMedium,
                    color = if (value == UNAVAILABLE) DsTextMuted else DsTextPrimary,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun ListItemRow(
    icon: ImageVector, tint: Color, title: String, subtitle: String,
    subtitleColor: Color = DsTextSecondary, trailing: String? = null, onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconBadge(icon, tint)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = DsTextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = subtitleColor, fontWeight = FontWeight.Medium)
        }
        if (trailing != null) Text(trailing, style = MaterialTheme.typography.bodySmall, color = DsTextPrimary, modifier = Modifier.padding(end = 6.dp))
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = DsTextSecondary)
    }
}

@Composable
fun UnavailableNote(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = DsTextMuted, modifier = modifier)
}
