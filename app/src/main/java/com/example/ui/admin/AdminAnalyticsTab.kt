package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ai.InstitutionalAiInsights
import com.example.data.model.AnalyticsSnapshot
import com.example.data.model.StatCount
import com.example.ui.components.FirebaseAiNoticeBanner
import com.example.ui.components.SectionHeader
import com.example.ui.theme.RoyalBlue600
import com.example.ui.theme.SkyBlue400
import com.example.ui.theme.StatusResolved
import com.example.ui.theme.StatusUnderReview
import java.util.Locale

@Composable
fun AdminAnalyticsTab(
    analytics: AnalyticsSnapshot,
    insights: InstitutionalAiInsights?,
    isGeneratingInsights: Boolean,
    onGenerateInsights: () -> Unit,
    onExportCsv: () -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 860.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Pending vs Resolved Donut + Resolution Time Card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        SectionHeader(
                            title = "Pending vs. Resolved Overview",
                            subtitle = "Live completion ratio and average turnaround time.",
                            icon = Icons.Outlined.PieChart
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(20.dp)
                        ) {
                            PendingResolvedDonut(
                                pending = analytics.pendingComplaints,
                                resolved = analytics.resolvedComplaints,
                                modifier = Modifier.size(132.dp)
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LegendRow(StatusResolved, "Resolved / Closed", analytics.resolvedComplaints)
                                LegendRow(StatusUnderReview, "Pending / Active", analytics.pendingComplaints)
                                LegendRow(RoyalBlue600, "Newly Submitted", analytics.newComplaints)
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                val avgText = analytics.averageResolutionHours?.let {
                                    if (it < 24.0) String.format(Locale.US, "%.1f hours", it)
                                    else String.format(Locale.US, "%.1f days", it / 24.0)
                                } ?: "Awaiting resolved cases"
                                Text(
                                    text = "Avg Resolution Time: $avgText",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            // AI Institutional Insights Card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SectionHeader(
                            title = "AI Institutional Insights",
                            subtitle = "Detect recurring academic themes and department-level patterns.",
                            icon = Icons.Filled.AutoAwesome
                        )
                        FirebaseAiNoticeBanner()

                        if (insights != null) {
                            Text("Recurring Themes", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                            insights.recurringThemes.forEach { t ->
                                Text("• $t", style = MaterialTheme.typography.bodySmall)
                            }
                            Spacer(Modifier.height(2.dp))
                            Text("Department Highlights", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                            insights.departmentInsights.forEach { d ->
                                Text("• $d", style = MaterialTheme.typography.bodySmall)
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Text(
                                text = insights.governanceNotice,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        OutlinedButton(
                            onClick = onGenerateInsights,
                            enabled = !isGeneratingInsights,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("analytics_generate_ai_insights_button")
                        ) {
                            if (isGeneratingInsights) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                                Text("Generating Insights...")
                            } else {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(if (insights == null) "Generate Institutional Insights Preview" else "Refresh Insights Preview")
                            }
                        }
                    }
                }
            }

            // Department-wise Horizontal Bar Chart
            item {
                StatBarChartCard(
                    title = "Department-Wise Statistics",
                    subtitle = "Volume of anonymous reports across academic departments.",
                    icon = Icons.Outlined.BarChart,
                    items = analytics.byDepartment,
                    barColor = MaterialTheme.colorScheme.primary,
                    emptyText = "Submit complaints to populate department statistics."
                )
            }

            // Category-wise Distribution
            item {
                StatBarChartCard(
                    title = "Category-Wise Distribution",
                    subtitle = "Breakdown across the 8 institutional complaint categories.",
                    icon = Icons.Outlined.Category,
                    items = analytics.byCategory,
                    barColor = RoyalBlue600,
                    emptyText = "Category distribution will appear once complaints are logged."
                )
            }

            // Subject-wise Statistics
            item {
                StatBarChartCard(
                    title = "Top Subjects Reported",
                    subtitle = "Most frequently referenced academic courses.",
                    icon = Icons.Outlined.MenuBook,
                    items = analytics.bySubject,
                    barColor = SkyBlue400,
                    emptyText = "Subject-level counts will appear once reports exist."
                )
            }

            // Monthly Trends Canvas Line Chart
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SectionHeader(
                            title = "Monthly Complaint Trends",
                            subtitle = "Submission volume grouped by academic month.",
                            icon = Icons.Outlined.ShowChart
                        )
                        if (analytics.monthlyTrends.isEmpty()) {
                            Text(
                                text = "No monthly trend data yet. Trend points plot automatically as complaints are submitted.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            MonthlyTrendLineChart(
                                data = analytics.monthlyTrends,
                                lineColor = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(150.dp)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                analytics.monthlyTrends.forEach { pt ->
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(pt.label, style = MaterialTheme.typography.labelSmall)
                                        Text(
                                            text = pt.count.toString(),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Export CSV CTA
            item {
                Button(
                    onClick = onExportCsv,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("analytics_export_csv_button")
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Download / Share Administrative CSV Report")
                }
            }
        }
    }
}

@Composable
private fun PendingResolvedDonut(
    pending: Int,
    resolved: Int,
    modifier: Modifier = Modifier
) {
    val total = pending + resolved
    val resolvedPct = if (total == 0) 0 else ((resolved * 100f) / total).toInt()
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 16.dp.toPx()
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            val topLeft = Offset(strokePx / 2f, strokePx / 2f)

            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            if (total > 0) {
                val resolvedSweep = (resolved.toFloat() / total) * 360f
                val pendingSweep = 360f - resolvedSweep
                if (pending > 0) {
                    drawArc(
                        color = StatusUnderReview,
                        startAngle = -90f + resolvedSweep,
                        sweepAngle = pendingSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Butt)
                    )
                }
                if (resolved > 0) {
                    drawArc(
                        color = StatusResolved,
                        startAngle = -90f,
                        sweepAngle = resolvedSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Butt)
                    )
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (total == 0) "0%" else "$resolvedPct%",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Resolved",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun LegendRow(color: Color, label: String, count: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(label, style = MaterialTheme.typography.bodySmall)
        }
        Text(count.toString(), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun StatBarChartCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    items: List<StatCount>,
    barColor: Color,
    emptyText: String
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionHeader(title = title, subtitle = subtitle, icon = icon)
            if (items.isEmpty()) {
                Text(
                    text = emptyText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val maxVal = items.maxOf { it.count }.coerceAtLeast(1)
                items.forEach { stat ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stat.label,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stat.count.toString(),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(fraction = stat.count.toFloat() / maxVal.toFloat())
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(barColor)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthlyTrendLineChart(
    data: List<StatCount>,
    lineColor: Color,
    modifier: Modifier = Modifier
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    Canvas(modifier = modifier) {
        val pad = 16.dp.toPx()
        val chartW = (size.width - pad * 2).coerceAtLeast(1f)
        val chartH = (size.height - pad * 2).coerceAtLeast(1f)
        val maxVal = data.maxOf { it.count }.coerceAtLeast(1).toFloat()

        // Horizontal guide lines
        for (i in 0..3) {
            val y = pad + chartH * (i / 3f)
            drawLine(gridColor, Offset(pad, y), Offset(pad + chartW, y), strokeWidth = 1.dp.toPx())
        }

        val points = data.mapIndexed { idx, stat ->
            val x = if (data.size == 1) pad + chartW / 2f
            else pad + chartW * (idx.toFloat() / (data.size - 1).toFloat())
            val y = pad + chartH * (1f - (stat.count / maxVal))
            Offset(x, y)
        }

        if (points.size >= 2) {
            val path = Path().apply {
                moveTo(points.first().x, points.first().y)
                points.drop(1).forEach { pt -> lineTo(pt.x, pt.y) }
            }
            drawPath(
                path = path,
                color = lineColor,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )
        }
        points.forEach { pt ->
            drawCircle(color = lineColor, radius = 5.dp.toPx(), center = pt)
        }
    }
}
