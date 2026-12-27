package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.PieChartOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.CategoryTotal
import com.example.domain.CurrencyOption
import com.example.domain.DayCompletionPoint
import com.example.domain.FormatUtils
import com.example.domain.StatsPeriod
import com.example.ui.viewmodels.StatsUiState
import com.example.ui.components.DayWiseCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LocalBottomBarInset
import com.example.ui.theme.DayWiseThemeExtras
import kotlin.math.roundToInt

private val CHART_GRID_FRACTIONS = floatArrayOf(0f, 0.25f, 0.5f, 0.75f, 1f)

@Composable
fun StatsScreen(
    uiState: StatsUiState,
    onSelectPeriod: (StatsPeriod) -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = uiState.preferences.language.code
    val currency = uiState.preferences.currency
    val bottomInset = LocalBottomBarInset.current

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .testTag("stats_list"),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = bottomInset + 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "stats_header") {
                Column(modifier = Modifier.padding(top = 4.dp)) {
                    Text(
                        text = stringResource(R.string.stats_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.stats_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Segmented Period Toggle
            item(key = "stats_period_toggle") {
                PeriodToggleBar(
                    selectedPeriod = uiState.statsPeriod,
                    onSelectPeriod = onSelectPeriod
                )
            }

            // Quick Summary Tiles
            item(key = "stats_summary_tiles") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricMiniCard(
                        label = stringResource(R.string.stats_avg_completion),
                        value = "${(uiState.avgCompletionRatio * 100f).roundToInt()}%",
                        modifier = Modifier.weight(1f)
                    )
                    MetricMiniCard(
                        label = stringResource(R.string.stats_total_completions),
                        value = uiState.periodCompletionsCount.toString(),
                        modifier = Modifier.weight(1f)
                    )
                    MetricMiniCard(
                        label = stringResource(R.string.stats_active_streaks),
                        value = uiState.activeStreaksCount.toString(),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Habit Completion Chart
            item(key = "stats_habit_chart") {
                if (uiState.todayTotalHabits == 0 || uiState.periodCompletionsCount == 0) {
                    EmptyStateCard(
                        icon = Icons.Outlined.BarChart,
                        title = stringResource(R.string.stats_empty_habits_title),
                        body = stringResource(R.string.stats_empty_habits_body)
                    )
                } else {
                    HabitCompletionChartCard(
                        points = uiState.habitChartPoints,
                        avgPercent = (uiState.avgCompletionRatio * 100f).roundToInt()
                    )
                }
            }

            // Spending by Category Donut Chart
            item(key = "stats_spending_chart") {
                if (uiState.categoryTotals.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Outlined.PieChartOutline,
                        title = stringResource(R.string.stats_empty_expenses_title),
                        body = stringResource(R.string.stats_empty_expenses_body)
                    )
                } else {
                    SpendingCategoryChartCard(
                        categories = uiState.categoryTotals,
                        totalSpent = uiState.periodSpentTotal,
                        currency = currency,
                        languageCode = lang
                    )
                }
            }
        }
    }
}

@Composable
private fun PeriodToggleBar(
    selectedPeriod: StatsPeriod,
    onSelectPeriod: (StatsPeriod) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            StatsPeriod.entries.forEach { period ->
                val selected = period == selectedPeriod
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectPeriod(period) }
                        .testTag("stats_period_${period.days}"),
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(period.labelRes),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricMiniCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    DayWiseCard(
        modifier = modifier,
        contentPadding = 14.dp
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HabitCompletionChartCard(
    points: List<DayCompletionPoint>,
    avgPercent: Int
) {
    val barColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    val chartAnim = remember(points.size) { Animatable(0f) }
    LaunchedEffect(points.size) {
        chartAnim.snapTo(0f)
        chartAnim.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
        )
    }

    DayWiseCard(contentPadding = 18.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.stats_habits_chart_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = "$avgPercent%",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .height(156.dp)
                .drawWithCache {
                    val count = points.size.coerceAtLeast(1)
                    val gap = if (count <= 7) 14.dp.toPx() else 3.dp.toPx()
                    val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(3.dp.toPx())
                    val radiusPx = (barWidth / 2f).coerceAtMost(8.dp.toPx())
                    val corner = CornerRadius(x = radiusPx, y = radiusPx)
                    val gridStrokePx = 1.dp.toPx()
                    val trackSize = Size(barWidth, size.height)
                    val gridYs = FloatArray(CHART_GRID_FRACTIONS.size) { i ->
                        size.height * (1f - CHART_GRID_FRACTIONS[i])
                    }
                    val trackColorCached = trackColor.copy(alpha = 0.65f)
                    val partialBarColor = barColor.copy(alpha = 0.68f)

                    onDrawBehind {
                        gridYs.forEach { y ->
                            drawLine(
                                color = gridColor,
                                start = Offset(0f, y),
                                end = Offset(size.width, y),
                                strokeWidth = gridStrokePx
                            )
                        }

                        val anim = chartAnim.value
                        points.forEachIndexed { idx, pt ->
                            val x = idx * (barWidth + gap)
                            drawRoundRect(
                                color = trackColorCached,
                                topLeft = Offset(x, 0f),
                                size = trackSize,
                                cornerRadius = corner
                            )
                            val filledHeight = (pt.ratio * anim * size.height).coerceIn(0f, size.height)
                            if (filledHeight > 0f) {
                                drawRoundRect(
                                    color = if (pt.ratio >= 1f) barColor else partialBarColor,
                                    topLeft = Offset(x, size.height - filledHeight),
                                    size = Size(barWidth, filledHeight),
                                    cornerRadius = corner
                                )
                            }
                        }
                    }
                }
                .testTag("habit_bar_chart")
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (points.size <= 7) {
                points.forEach { pt ->
                    Text(
                        text = pt.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                points.filter { it.label.isNotEmpty() }.forEach { pt ->
                    Text(
                        text = pt.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun SpendingCategoryChartCard(
    categories: List<CategoryTotal>,
    totalSpent: Double,
    currency: CurrencyOption,
    languageCode: String
) {
    val palette = DayWiseThemeExtras.colors.chartPalette
    val totalFormatted = remember(totalSpent, currency, languageCode) {
        FormatUtils.formatAmount(totalSpent, currency, languageCode)
    }
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val donutAnim = remember(categories.size) { Animatable(0f) }
    LaunchedEffect(categories.size) {
        donutAnim.snapTo(0f)
        donutAnim.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
        )
    }

    DayWiseCard(contentPadding = 18.dp) {
        Text(
            text = stringResource(R.string.stats_spending_chart_title),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(18.dp))

        // Centered Donut Chart
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp),
            contentAlignment = Alignment.Center
        ) {
            Spacer(
                modifier = Modifier
                    .size(164.dp)
                    .drawWithCache {
                        val strokeWidth = 22.dp.toPx()
                        val inset = strokeWidth / 2f
                        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                        val topLeft = Offset(inset, inset)
                        val trackStroke = Stroke(width = strokeWidth)
                        val sliceStroke = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                        val gapDegrees = if (categories.size > 1) 3f else 0f

                        onDrawBehind {
                            drawArc(
                                color = trackColor,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = trackStroke
                            )

                            var startAngle = -90f
                            val sweepScale = donutAnim.value
                            categories.forEachIndexed { index, item ->
                                val rawSweep = item.percentage * 360f * sweepScale
                                val sweep = (rawSweep - gapDegrees * sweepScale).coerceAtLeast(0.5f)
                                val color = palette[index % palette.size]
                                if (rawSweep > 0.5f) {
                                    drawArc(
                                        color = color,
                                        startAngle = startAngle,
                                        sweepAngle = sweep,
                                        useCenter = false,
                                        topLeft = topLeft,
                                        size = arcSize,
                                        style = sliceStroke
                                    )
                                }
                                startAngle += rawSweep
                            }
                        }
                    }
                    .testTag("spending_donut_chart")
            )

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(R.string.stats_total_spent),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = totalFormatted,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Ranked category breakdown
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            categories.forEachIndexed { index, item ->
                val color = palette[index % palette.size]
                val percent = (item.percentage * 100f).roundToInt()

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(color)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = item.category.icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(item.category.labelRes),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "$percent%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        val itemAmountFormatted = remember(item.amount, currency, languageCode) {
                            FormatUtils.formatAmount(item.amount, currency, languageCode)
                        }
                        Text(
                            text = itemAmountFormatted,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(item.percentage.coerceIn(0f, 1f))
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(4.dp))
                                .background(color)
                        )
                    }
                }
            }
        }
    }
}
