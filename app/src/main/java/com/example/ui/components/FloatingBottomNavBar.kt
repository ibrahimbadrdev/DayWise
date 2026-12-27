package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.ui.DayWiseDestination
import com.example.ui.theme.DayWiseThemeExtras
import kotlinx.coroutines.launch

/**
 * Bottom clearance provided to scrollable screens so their last items and FABs
 * sit cleanly above the floating bottom navigation bar and system gesture area.
 */
val LocalBottomBarInset = compositionLocalOf<Dp> { 0.dp }

@Immutable
private data class TabBounds(val leftPx: Float, val widthPx: Float)

/**
 * Floating rounded bottom navigation bar:
 * - Reads pillLeft/pillWidth strictly inside the draw phase (zero recomposition/relayout per frame).
 * - Uses LTR coordinate origin for the sliding pill so boundsInParent().left maps cleanly
 *   in both English LTR and Arabic RTL without flying in from the opposite edge on startup.
 */
@Composable
fun FloatingBottomNavBar(
    destinations: List<DayWiseDestination>,
    currentRoute: String,
    onSelect: (DayWiseDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val tabBounds = remember { mutableStateMapOf<String, TabBounds>() }
    val selectedBounds by remember(currentRoute) {
        derivedStateOf { tabBounds[currentRoute] }
    }

    val pillLeft = remember { Animatable(0f) }
    val pillWidth = remember { Animatable(0f) }
    var hasInitializedPill by remember { mutableStateOf(false) }

    LaunchedEffect(selectedBounds) {
        val target = selectedBounds ?: return@LaunchedEffect
        if (!hasInitializedPill) {
            pillLeft.snapTo(target.leftPx)
            pillWidth.snapTo(target.widthPx)
            hasInitializedPill = true
        } else {
            val spec = tween<Float>(durationMillis = 200, easing = FastOutSlowInEasing)
            launch { pillLeft.animateTo(target.leftPx, animationSpec = spec) }
            launch { pillWidth.animateTo(target.widthPx, animationSpec = spec) }
        }
    }

    val pillColor = MaterialTheme.colorScheme.primary
    val activeContentColor = MaterialTheme.colorScheme.onPrimary
    val inactiveIconColor = MaterialTheme.colorScheme.onSurfaceVariant
    val containerColor = MaterialTheme.colorScheme.surface
    val borderColor = DayWiseThemeExtras.colors.cardBorder
    val barShape = remember { RoundedCornerShape(28.dp) }
    val pillShape = remember { RoundedCornerShape(22.dp) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .height(64.dp),
            shape = barShape,
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
            shadowElevation = 6.dp,
            tonalElevation = 0.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp, vertical = 6.dp)
            ) {
                // Draw-phase-only sliding teal pill with cached CornerRadius (zero recomposition/allocs per frame)
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Spacer(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawWithCache {
                                val radius = 22.dp.toPx()
                                val cornerRadius = CornerRadius(radius, radius)
                                onDrawBehind {
                                    val width = pillWidth.value
                                    if (width > 0f) {
                                        drawRoundRect(
                                            color = pillColor,
                                            topLeft = Offset(x = pillLeft.value, y = 0f),
                                            size = Size(width = width, height = size.height),
                                            cornerRadius = cornerRadius
                                        )
                                    }
                                }
                            }
                    )
                }

                // Navigation items keep the active app LayoutDirection (LTR or Arabic RTL).
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    destinations.forEach { dest ->
                        val selected = currentRoute == dest.route
                        val label = stringResource(dest.labelRes)
                        val interactionSource = remember(dest.route) { MutableInteractionSource() }

                        Box(
                            modifier = Modifier
                                .weight(if (selected) 1.75f else 1f)
                                .fillMaxHeight()
                                .onGloballyPositioned { coords ->
                                    val bounds = coords.boundsInParent()
                                    val existing = tabBounds[dest.route]
                                    if (existing == null ||
                                        existing.leftPx != bounds.left ||
                                        existing.widthPx != bounds.width
                                    ) {
                                        tabBounds[dest.route] = TabBounds(bounds.left, bounds.width)
                                    }
                                }
                                .clip(pillShape)
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = ripple(
                                        bounded = true,
                                        color = if (selected) activeContentColor.copy(alpha = 0.2f)
                                        else pillColor.copy(alpha = 0.14f)
                                    ),
                                    role = Role.Tab,
                                    onClick = {
                                        if (!selected) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        onSelect(dest)
                                    }
                                )
                                .testTag("nav_${dest.route}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = if (selected) 10.dp else 0.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = label,
                                    tint = if (selected) activeContentColor else inactiveIconColor,
                                    modifier = Modifier.size(22.dp)
                                )
                                if (selected) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = activeContentColor,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
