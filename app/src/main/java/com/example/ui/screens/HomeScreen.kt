package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ExpenseEntity
import com.example.domain.DateUtils
import com.example.domain.ExpenseCategory
import com.example.domain.FormatUtils
import com.example.domain.HabitIcon
import com.example.domain.HabitWithStats
import com.example.ui.DayWiseUiState
import com.example.ui.components.AnimatedProgressRing
import com.example.ui.components.BudgetWarningBanner
import com.example.ui.components.DayWiseCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.DayWiseThemeExtras
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    uiState: DayWiseUiState,
    onToggleHabit: (Long) -> Unit,
    onAddHabit: () -> Unit,
    onAddExpense: () -> Unit,
    onNavigateToHabits: () -> Unit,
    onNavigateToExpenses: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = uiState.preferences.language.code
    val currency = uiState.preferences.currency
    val haptics = LocalHapticFeedback.current
    val greetingRes = remember {
        when (DateUtils.greetingHour()) {
            in 5..11 -> R.string.greeting_morning
            in 12..17 -> R.string.greeting_afternoon
            else -> R.string.greeting_evening
        }
    }
    val todayLabel = remember(uiState.todayKey, lang) {
        DateUtils.formatFullDate(uiState.todayKey, lang)
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .testTag("home_list"),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header Greeting
            item {
                Column(modifier = Modifier.padding(top = 4.dp)) {
                    Text(
                        text = todayLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(greetingRes),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            // Hero Summary Card with Progress Ring
            item {
                HeroProgressCard(
                    progress = uiState.todayProgress,
                    completedCount = uiState.todayCompletedCount,
                    totalCount = uiState.todayTotalHabits,
                    todaySpentFormatted = FormatUtils.formatAmount(uiState.todaySpent, currency, lang),
                    bestStreak = uiState.bestOverallStreak
                )
            }

            // Quick Actions Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FilledTonalButton(
                        onClick = onAddHabit,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("home_add_habit_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.home_add_habit),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    FilledTonalButton(
                        onClick = onAddExpense,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("home_add_expense_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccountBalanceWallet,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.home_quick_expense),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Budget Warning Banner (shown smoothly at >= 80%)
            item(key = "home_budget_warning") {
                AnimatedVisibility(
                    visible = uiState.preferences.monthlyBudget > 0.0 && uiState.budgetRatio >= 0.8f,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    BudgetWarningBanner(
                        budgetRatio = uiState.budgetRatio,
                        modifier = Modifier.clickable { onNavigateToExpenses() }
                    )
                }
            }

            // Today's Habits Section
            item {
                SectionHeader(
                    title = stringResource(R.string.home_todays_habits),
                    actionLabel = if (uiState.habits.isNotEmpty()) stringResource(R.string.action_see_all) else null,
                    onActionClick = onNavigateToHabits,
                    actionTestTag = "home_see_all_habits"
                )
            }

            if (uiState.habits.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.Spa,
                        title = stringResource(R.string.home_empty_habits_title),
                        body = stringResource(R.string.home_empty_habits_body),
                        actionLabel = stringResource(R.string.habits_add_first),
                        onActionClick = onAddHabit,
                        actionTestTag = "home_empty_add_habit"
                    )
                }
            } else {
                items(
                    items = uiState.habits,
                    key = { "home_habit_${it.habit.id}" }
                ) { habitWithStats ->
                    HomeHabitRowCard(
                        item = habitWithStats,
                        onToggle = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleHabit(habitWithStats.habit.id)
                        },
                        modifier = Modifier.animateItem(
                            fadeInSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            placementSpec = spring(
                                dampingRatio = Spring.DampingRatioLowBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        )
                    )
                }
            }

            // Today's Spending Section
            item {
                Spacer(modifier = Modifier.height(4.dp))
                SectionHeader(
                    title = stringResource(R.string.home_todays_spending),
                    actionLabel = stringResource(R.string.action_see_all),
                    onActionClick = onNavigateToExpenses,
                    actionTestTag = "home_see_all_expenses"
                )
            }

            if (uiState.todayExpenses.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.ReceiptLong,
                        title = stringResource(R.string.home_empty_expenses_title),
                        body = stringResource(R.string.home_empty_expenses_body),
                        actionLabel = stringResource(R.string.home_quick_expense),
                        onActionClick = onAddExpense,
                        actionTestTag = "home_empty_add_expense"
                    )
                }
            } else {
                items(
                    items = uiState.todayExpenses.take(5),
                    key = { "home_expense_${it.id}" }
                ) { expense ->
                    HomeExpenseRowCard(
                        expense = expense,
                        formattedAmount = FormatUtils.formatAmount(expense.amount, currency, lang),
                        languageCode = lang,
                        onClick = onNavigateToExpenses,
                        modifier = Modifier.animateItem(
                            fadeInSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            placementSpec = spring(stiffness = Spring.StiffnessMediumLow)
                        )
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun HeroProgressCard(
    progress: Float,
    completedCount: Int,
    totalCount: Int,
    todaySpentFormatted: String,
    bestStreak: Int
) {
    val extras = DayWiseThemeExtras.colors
    val percent = (progress * 100f).roundToInt()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(extras.heroGradientStart, extras.heroGradientEnd)
                )
            )
            .padding(22.dp)
            .testTag("home_hero_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            AnimatedProgressRing(
                progress = progress,
                size = 112.dp,
                strokeWidth = 10.dp,
                trackColor = extras.heroTrack,
                progressColor = extras.heroText
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$percent%",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = extras.heroText
                    )
                    Text(
                        text = "$completedCount/$totalCount",
                        style = MaterialTheme.typography.labelMedium,
                        color = extras.heroSubtleText
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.home_daily_progress),
                        style = MaterialTheme.typography.titleMedium,
                        color = extras.heroText
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    val statusText = when {
                        totalCount == 0 -> stringResource(R.string.home_no_habits_yet)
                        completedCount == totalCount -> stringResource(R.string.home_all_done)
                        else -> stringResource(R.string.home_habits_done_format, completedCount, totalCount)
                    }
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodySmall,
                        color = extras.heroSubtleText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Divider line subtle
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(extras.heroTrack)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.home_spent_today),
                            style = MaterialTheme.typography.labelSmall,
                            color = extras.heroSubtleText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = todaySpentFormatted,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = extras.heroText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.home_best_streak),
                            style = MaterialTheme.typography.labelSmall,
                            color = extras.heroSubtleText,
                            maxLines = 1
                        )
                        Text(
                            text = stringResource(R.string.home_days_format, bestStreak),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = extras.heroText,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeHabitRowCard(
    item: HabitWithStats,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val completed = item.isCompletedToday
    val cardBg by animateColorAsState(
        targetValue = if (completed) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        label = "habit_card_bg"
    )
    val checkScale by animateFloatAsState(
        targetValue = if (completed) 1.0f else 0.92f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "habit_check_scale"
    )
    val iconVector = remember(item.habit.iconName) { HabitIcon.fromKey(item.habit.iconName).icon }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onToggle)
            .testTag("home_habit_card_${item.habit.id}"),
        shape = RoundedCornerShape(20.dp),
        color = cardBg,
        border = BorderStroke(
            width = 1.dp,
            color = if (completed) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            } else {
                DayWiseThemeExtras.colors.cardBorder
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (completed) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        else MaterialTheme.colorScheme.surfaceVariant
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = iconVector,
                    contentDescription = null,
                    tint = if (completed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.habit.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        textDecoration = if (completed) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = if (completed) {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (item.currentStreak > 0) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.LocalFireDepartment,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = stringResource(R.string.habits_streak_format, item.currentStreak),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    } else {
                        Text(
                            text = if (completed) stringResource(R.string.home_completed)
                            else item.habit.note.ifBlank { stringResource(R.string.home_tap_to_complete) },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Box(
                modifier = Modifier
                    .scale(checkScale)
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(
                        if (completed) MaterialTheme.colorScheme.primary
                        else Color.Transparent
                    )
                    .then(
                        if (!completed) {
                            Modifier.background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                        } else Modifier
                    ),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = completed,
                    enter = scaleIn(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    ) + fadeIn(),
                    exit = scaleOut() + fadeOut()
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = stringResource(R.string.cd_toggle_habit),
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeExpenseRowCard(
    expense: ExpenseEntity,
    formattedAmount: String,
    languageCode: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val category = remember(expense.categoryKey) { ExpenseCategory.fromKey(expense.categoryKey) }
    val timeLabel = remember(expense.timestampMillis, languageCode) {
        DateUtils.formatTime(expense.timestampMillis, languageCode)
    }

    DayWiseCard(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
        contentPadding = 14.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = category.icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (expense.note.isNotBlank()) expense.note else stringResource(category.labelRes),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${stringResource(category.labelRes)} • $timeLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = formattedAmount,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
