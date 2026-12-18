package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.RentalStats
import com.example.ui.theme.SkateCyan
import com.example.ui.theme.StatusAvailable
import com.example.ui.theme.StatusOverdue
import com.example.ui.theme.StatusRenting
import com.example.ui.theme.WarningAmber

@Composable
fun InventoryOverviewCards(
    stats: RentalStats,
    showRevenue: Boolean = false,
    onRevenueClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("inventory_overview_section"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Top Row: Available & Renting
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatusMetricCard(
                title = "Available",
                value = "${stats.availableCount} / ${stats.totalSkates}",
                subtitle = "Ready for rent",
                icon = Icons.Default.CheckCircle,
                accentColor = StatusAvailable,
                modifier = Modifier
                    .weight(1f)
                    .testTag("stat_available_card")
            )

            StatusMetricCard(
                title = "Renting",
                value = "${stats.rentingCount}",
                subtitle = "On the rink",
                icon = Icons.Default.DirectionsRun,
                accentColor = StatusRenting,
                modifier = Modifier
                    .weight(1f)
                    .testTag("stat_renting_card")
            )
        }

        // Bottom Row: Overdue & Today's Revenue / Completed Sessions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val isOverdueAlert = stats.overdueCount > 0
            StatusMetricCard(
                title = "Overdue",
                value = "${stats.overdueCount}",
                subtitle = if (isOverdueAlert) "Requires return!" else "All on time",
                icon = Icons.Default.Warning,
                accentColor = if (isOverdueAlert) StatusOverdue else Color.Gray,
                isAlert = isOverdueAlert,
                modifier = Modifier
                    .weight(1f)
                    .testTag("stat_overdue_card")
            )

            if (showRevenue) {
                StatusMetricCard(
                    title = "Today's Revenue",
                    value = "${stats.todayRevenue.toInt()} Birr",
                    subtitle = "${stats.todayRentalsCount} sessions",
                    icon = Icons.Default.Payments,
                    accentColor = SkateCyan,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("stat_revenue_card")
                )
            } else {
                StatusMetricCard(
                    title = "Returned Today",
                    value = "${stats.todayRentalsCount}",
                    subtitle = "Financials: Admin Only",
                    icon = Icons.Default.CheckCircle,
                    accentColor = SkateCyan,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("stat_returns_card")
                )
            }
        }
    }
}

@Composable
fun StatusMetricCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier,
    isAlert: Boolean = false
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isAlert) {
                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            }
        ),
        border = if (isAlert) {
            CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(StatusOverdue))
        } else {
            CardDefaults.outlinedCardBorder()
        }
    ) {
        Column(
            modifier = Modifier.padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )

                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = accentColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp,
                    color = if (isAlert) StatusOverdue else MaterialTheme.colorScheme.onSurface
                )
            )

            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 11.sp,
                    color = if (isAlert) StatusOverdue else MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
    }
}
