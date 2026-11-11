package dev.proxboss.aoe.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.proxboss.aoe.model.SessionStatus
import dev.proxboss.aoe.ui.theme.AoEThemeTokens

@Composable
fun statusColor(status: SessionStatus): Color {
    val colors = AoEThemeTokens.colors
    return when (status) {
        SessionStatus.RUNNING -> colors.success
        SessionStatus.WAITING -> colors.warning
        SessionStatus.ERROR -> colors.danger
        SessionStatus.IDLE -> colors.success
        SessionStatus.STARTING, SessionStatus.CREATING -> colors.accent
        SessionStatus.DELETING -> colors.danger
        SessionStatus.STOPPED, SessionStatus.UNKNOWN -> MaterialTheme.colorScheme.onSurfaceVariant
    }
}

@Composable
fun StatusDot(status: SessionStatus, modifier: Modifier = Modifier, size: Int = 8) {
    Box(
        modifier = modifier
            .size(size.dp)
            .background(statusColor(status), CircleShape),
    )
}

@Composable
fun StatusPill(status: SessionStatus) {
    Surface(
        shape = RoundedCornerShape(50),
        color = AoEThemeTokens.colors.surfaceElevated,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        border = BorderStroke(1.dp, AoEThemeTokens.colors.border),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StatusDot(status, size = 6)
            Text(
                text = status.labelFr,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 6.dp),
            )
        }
    }
}
