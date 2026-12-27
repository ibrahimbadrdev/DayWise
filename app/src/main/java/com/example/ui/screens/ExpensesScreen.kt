package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.Expense
import com.example.domain.CurrencyOption
import com.example.domain.DateUtils
import com.example.domain.ExpenseCategory
import com.example.domain.FormatUtils
import com.example.ui.viewmodels.ExpensesUiState
import com.example.ui.components.BudgetWarningBanner
import com.example.ui.components.DayWiseCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LocalBottomBarInset
import com.example.ui.components.SectionHeader
import com.example.ui.theme.DayWiseThemeExtras
import kotlin.math.roundToInt

@Composable
fun ExpensesScreen(
    uiState: ExpensesUiState,
    onShiftMonth: (Int) -> Unit,
    onAddExpense: () -> Unit,
    onEditExpense: (Expense) -> Unit,
    onDeleteExpense: (Expense) -> Unit,
    onEditBudget: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = uiState.preferences.language.code
    val currency = uiState.preferences.currency
    val monthTitle = remember(uiState.selectedExpenseMonthKey, lang) {
        DateUtils.formatMonthYear(uiState.selectedExpenseMonthKey, lang)
    }
    val bottomInset = LocalBottomBarInset.current

    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .testTag("expenses_list"),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = bottomInset + 88.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "expenses_header") {
                    Column(modifier = Modifier.padding(top = 4.dp)) {
                        Text(
                            text = stringResource(R.string.expenses_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.expenses_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Monthly Budget Card
                item(key = "expenses_budget_card") {
                    MonthlyBudgetCard(
                        monthlyBudget = uiState.preferences.monthlyBudget,
                        currentMonthSpent = uiState.currentMonthSpent,
                        budgetRatio = uiState.budgetRatio,
                        currency = currency,
                        languageCode = lang,
                        onEditBudget = onEditBudget
                    )
                }

                // Explicit 80% / 100% Budget Warning Banner
                item(key = "expenses_budget_warning") {
                    AnimatedVisibility(
                        visible = uiState.preferences.monthlyBudget > 0.0 && uiState.budgetRatio >= 0.8f,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        BudgetWarningBanner(budgetRatio = uiState.budgetRatio)
                    }
                }

                // Month Switcher Summary
                item(key = "expenses_month_switcher") {
                    DayWiseCard(contentPadding = 12.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(
                                onClick = { onShiftMonth(-1) },
                                modifier = Modifier.testTag("expenses_prev_month")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                                    contentDescription = stringResource(R.string.cd_previous_month)
                                )
                            }
                            AnimatedContent(
                                targetState = monthTitle to uiState.selectedMonthSpent,
                                transitionSpec = {
                                    fadeIn(tween(180)) togetherWith fadeOut(tween(120))
                                },
                                label = "expense_month_title"
                            ) { (title, spent) ->
                                val spentFormatted = remember(spent, currency, lang) {
                                    FormatUtils.formatAmount(spent, currency, lang)
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${stringResource(R.string.expenses_month_total)}: $spentFormatted",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(
                                onClick = { onShiftMonth(1) },
                                modifier = Modifier.testTag("expenses_next_month")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                    contentDescription = stringResource(R.string.cd_next_month)
                                )
                            }
                        }
                    }
                }

                item(key = "expenses_history_header") {
                    SectionHeader(
                        title = stringResource(R.string.expenses_history),
                        actionLabel = stringResource(R.string.expenses_quick_add),
                        onActionClick = onAddExpense,
                        actionTestTag = "expenses_quick_add_header"
                    )
                }

                if (uiState.monthExpensesGrouped.isEmpty()) {
                    item(key = "expenses_empty") {
                        EmptyStateCard(
                            icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                            title = stringResource(R.string.expenses_empty_title),
                            body = stringResource(R.string.expenses_empty_body),
                            actionLabel = stringResource(R.string.expenses_quick_add),
                            onActionClick = onAddExpense,
                            actionTestTag = "expenses_empty_add_button"
                        )
                    }
                } else {
                    uiState.monthExpensesGrouped.forEach { group ->
                        item(key = "day_header_${group.dayKey}") {
                            val todayLabel = stringResource(R.string.today)
                            val yesterdayLabel = stringResource(R.string.yesterday)
                            val dayTitle = remember(group.dayKey, uiState.todayKey, uiState.yesterdayKey, lang, todayLabel, yesterdayLabel) {
                                when (group.dayKey) {
                                    uiState.todayKey -> todayLabel
                                    uiState.yesterdayKey -> yesterdayLabel
                                    else -> DateUtils.formatFullDate(group.dayKey, lang)
                                }
                            }
                            val dayTotalFormatted = remember(group.totalAmount, currency, lang) {
                                FormatUtils.formatAmount(group.totalAmount, currency, lang)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp, bottom = 2.dp, start = 4.dp, end = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = dayTitle,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = dayTotalFormatted,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        items(
                            items = group.expenses,
                            key = { "expense_${it.id}" }
                        ) { expense ->
                            ExpenseItemCard(
                                expense = expense,
                                currency = currency,
                                languageCode = lang,
                                onEdit = { onEditExpense(expense) },
                                onDelete = { onDeleteExpense(expense) },
                                modifier = Modifier.animateItem(
                                    fadeInSpec = tween(140, easing = FastOutSlowInEasing),
                                    fadeOutSpec = tween(100),
                                    placementSpec = null
                                )
                            )
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = onAddExpense,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(start = 20.dp, end = 20.dp, bottom = bottomInset + 16.dp)
                .testTag("expenses_fab")
        ) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = stringResource(R.string.expenses_add_title)
            )
        }
    }
}

@Composable
private fun MonthlyBudgetCard(
    monthlyBudget: Double,
    currentMonthSpent: Double,
    budgetRatio: Float,
    currency: CurrencyOption,
    languageCode: String,
    onEditBudget: () -> Unit
) {
    val animatedFillState = animateFloatAsState(
        targetValue = budgetRatio.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "budget_bar"
    )
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val barColor = when {
        budgetRatio >= 1.0f -> MaterialTheme.colorScheme.error
        budgetRatio >= 0.8f -> DayWiseThemeExtras.colors.warning
        else -> MaterialTheme.colorScheme.primary
    }

    DayWiseCard(contentPadding = 18.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.expenses_budget_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (monthlyBudget <= 0.0) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.expenses_budget_not_set),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            TextButton(
                onClick = onEditBudget,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.testTag("edit_budget_button")
            ) {
                Text(
                    text = stringResource(
                        if (monthlyBudget > 0.0) R.string.expenses_budget_edit_cta
                        else R.string.expenses_budget_set_cta
                    ),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        if (monthlyBudget > 0.0) {
            val spentStr = remember(currentMonthSpent, currency, languageCode) {
                FormatUtils.formatAmount(currentMonthSpent, currency, languageCode)
            }
            val budgetStr = remember(monthlyBudget, currency, languageCode) {
                FormatUtils.formatAmount(monthlyBudget, currency, languageCode)
            }
            val diff = monthlyBudget - currentMonthSpent
            val diffStr = remember(diff, currency, languageCode) {
                FormatUtils.formatAmount(if (diff >= 0) diff else -diff, currency, languageCode)
            }
            val percent = (budgetRatio * 100f).roundToInt()

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.expenses_budget_spent_format, spentStr, budgetStr),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(10.dp))
            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .drawWithCache {
                        val radius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        onDrawBehind {
                            drawRoundRect(
                                color = trackColor,
                                size = size,
                                cornerRadius = radius
                            )
                            val fillWidth = (size.width * animatedFillState.value).coerceIn(0f, size.width)
                            if (fillWidth > 0f) {
                                val left = if (isRtl) size.width - fillWidth else 0f
                                drawRoundRect(
                                    color = barColor,
                                    topLeft = Offset(left, 0f),
                                    size = Size(fillWidth, size.height),
                                    cornerRadius = radius
                                )
                            }
                        }
                    }
            )

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (diff >= 0) {
                        stringResource(R.string.expenses_budget_remaining_format, diffStr)
                    } else {
                        stringResource(R.string.expenses_budget_over_format, diffStr)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (diff >= 0) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error
                )
                Text(
                    text = "$percent%",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = barColor
                )
            }
        }
    }
}

@Composable
private fun ExpenseItemCard(
    expense: Expense,
    currency: CurrencyOption,
    languageCode: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val category = remember(expense.categoryKey) { ExpenseCategory.fromKey(expense.categoryKey) }
    val timeText = remember(expense.timestampMillis, languageCode) {
        DateUtils.formatTime(expense.timestampMillis, languageCode)
    }
    val amountText = remember(expense.amount, currency, languageCode) {
        FormatUtils.formatAmount(expense.amount, currency, languageCode)
    }

    DayWiseCard(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onEdit),
        contentPadding = 12.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = category.icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(21.dp)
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
                    text = "${stringResource(category.labelRes)} • $timeText",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            Text(
                text = amountText,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )

            IconButton(
                onClick = onEdit,
                modifier = Modifier.testTag("expense_edit_${expense.id}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = stringResource(R.string.cd_edit_expense),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("expense_delete_${expense.id}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_delete_expense),
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
