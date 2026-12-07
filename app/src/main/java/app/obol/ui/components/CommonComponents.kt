package app.obol.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.obol.R
import app.obol.domain.math.CurrencyCatalog
import app.obol.domain.math.CurrencyFormatter
import app.obol.domain.model.BudgetPaceStatus
import app.obol.domain.model.CurrencySpec
import app.obol.domain.model.RenewalInfo
import app.obol.ui.theme.LocalObolColors
import app.obol.ui.theme.tabularNumerals
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun CurrencyText(
    amount: BigDecimal,
    currency: CurrencySpec,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyLarge,
    color: Color = Color.Unspecified,
    showPlusSign: Boolean = false,
    maxLines: Int = 1
) {
    val formatted = remember(amount, currency, showPlusSign) {
        CurrencyFormatter.format(amount, currency, showPlusSign = showPlusSign)
    }
    Text(
        text = formatted,
        modifier = modifier,
        style = style.tabularNumerals(),
        color = color,
        maxLines = maxLines,
        softWrap = false,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
fun ObolCoinMark(
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    tint: Color = MaterialTheme.colorScheme.primary
) {
    Icon(
        painter = painterResource(id = R.drawable.ic_obol_mark),
        contentDescription = "Obol",
        modifier = modifier.size(size),
        tint = tint
    )
}

@Composable
fun ObolIconBadge(
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    cornerRadius: Dp = 12.dp
) {
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(cornerRadius),
        modifier = modifier.size(size)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

@Composable
fun ObolScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            leading?.invoke()
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold
            )
        }
        trailing?.invoke()
    }
}

fun formatRenewalBadge(
    info: RenewalInfo,
    today: LocalDate = LocalDate.now()
): String {
    val sameYearFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())
    val fullFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault())
    val formattedDate = if (info.nextDate.year == today.year) {
        info.nextDate.format(sameYearFormatter)
    } else {
        info.nextDate.format(fullFormatter)
    }

    return when {
        info.isFutureStart -> "Starts $formattedDate"
        info.daysUntil == 0L -> "Due today"
        info.daysUntil == 1L -> "Due tomorrow"
        info.daysUntil <= 30L -> "Due in ${info.daysUntil}d · $formattedDate"
        else -> "Next $formattedDate"
    }
}

@Composable
fun MonthSelectorBar(
    selectedMonth: YearMonth,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onResetToCurrentMonth: () -> Unit,
    modifier: Modifier = Modifier,
    currentMonth: YearMonth = YearMonth.now()
) {
    val formatter = remember { DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()) }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(onClick = onPreviousMonth) {
            Icon(
                imageVector = Icons.Rounded.ChevronLeft,
                contentDescription = "Previous month"
            )
        }

        AnimatedContent(
            targetState = selectedMonth,
            transitionSpec = {
                val forward = targetState >= initialState
                val slideIn = slideInHorizontally { width -> if (forward) width / 3 else -width / 3 }
                val slideOut = slideOutHorizontally { width -> if (forward) -width / 3 else width / 3 }
                (slideIn + fadeIn()) togetherWith (slideOut + fadeOut())
            },
            label = "MonthSelectorAnimation"
        ) { month ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = month != currentMonth, onClick = onResetToCurrentMonth)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = month.format(formatter),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                if (month != currentMonth) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "Today",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        val canGoNext = selectedMonth < currentMonth
        IconButton(
            onClick = onNextMonth,
            enabled = canGoNext
        ) {
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "Next month",
                tint = MaterialTheme.colorScheme.onSurface.copy(
                    alpha = if (canGoNext) 1f else 0.25f
                )
            )
        }
    }
}

@Composable
fun DualSegmentBudgetBar(
    oneOffAmount: BigDecimal,
    amortizedAmount: BigDecimal,
    budgetCap: BigDecimal,
    pacePercentOfMonth: BigDecimal,
    showPaceMarker: Boolean,
    isOverBudget: Boolean,
    modifier: Modifier = Modifier
) {
    val obolColors = LocalObolColors.current
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val oneOffColor = if (isOverBudget) obolColors.overBudget else MaterialTheme.colorScheme.primary
    val amortizedColor = if (isOverBudget) {
        obolColors.overBudget.copy(alpha = 0.65f)
    } else {
        obolColors.amortized
    }
    val markerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)

    val (targetOneOffRatio, targetAmortizedRatio) = remember(oneOffAmount, amortizedAmount, budgetCap) {
        if (budgetCap <= BigDecimal.ZERO) {
            0f to 0f
        } else {
            val total = oneOffAmount.add(amortizedAmount)
            val totalRatio = total
                .divide(budgetCap, 4, RoundingMode.HALF_UP)
                .toFloat()
                .coerceIn(0f, 1f)
            val oneOffRaw = oneOffAmount
                .divide(budgetCap, 4, RoundingMode.HALF_UP)
                .toFloat()
                .coerceIn(0f, 1f)
            val clampedOneOff = oneOffRaw.coerceAtMost(totalRatio)
            val clampedAmortized = (totalRatio - clampedOneOff).coerceAtLeast(0f)
            clampedOneOff to clampedAmortized
        }
    }

    val animatedOneOff by animateFloatAsState(
        targetValue = targetOneOffRatio,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "OneOffBar"
    )
    val animatedAmortized by animateFloatAsState(
        targetValue = targetAmortizedRatio,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "AmortizedBar"
    )

    val paceFraction = remember(pacePercentOfMonth) {
        (pacePercentOfMonth.toFloat() / 100f).coerceIn(0.02f, 0.98f)
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(14.dp)
    ) {
        val barHeight = 10.dp.toPx()
        val barTop = (size.height - barHeight) / 2f
        val radius = CornerRadius(barHeight / 2f, barHeight / 2f)

        // Track
        drawRoundRect(
            color = trackColor,
            topLeft = Offset(0f, barTop),
            size = Size(size.width, barHeight),
            cornerRadius = radius
        )

        val oneOffWidth = size.width * animatedOneOff
        val amortizedWidth = size.width * animatedAmortized
        val combinedWidth = (oneOffWidth + amortizedWidth).coerceAtMost(size.width)

        // Draw amortized outer segment first so rounded end-caps remain smooth
        if (combinedWidth > 1f) {
            drawRoundRect(
                color = amortizedColor,
                topLeft = Offset(0f, barTop),
                size = Size(combinedWidth, barHeight),
                cornerRadius = radius
            )
        }

        // Draw one-off segment over the left portion
        if (oneOffWidth > 1f) {
            drawRoundRect(
                color = oneOffColor,
                topLeft = Offset(0f, barTop),
                size = Size(oneOffWidth, barHeight),
                cornerRadius = radius
            )
        }

        // Subtle day-of-month pace marker
        if (showPaceMarker && budgetCap > BigDecimal.ZERO) {
            val markerX = size.width * paceFraction
            drawLine(
                color = markerColor,
                start = Offset(markerX, 0f),
                end = Offset(markerX, size.height),
                strokeWidth = 2.dp.toPx()
            )
        }
    }
}

@Composable
fun PaceBadge(
    status: BudgetPaceStatus,
    modifier: Modifier = Modifier
) {
    val obolColors = LocalObolColors.current
    val (label, bg, fg) = when (status) {
        BudgetPaceStatus.NO_BUDGET_SET -> Triple(
            "No target set",
            MaterialTheme.colorScheme.surfaceContainerHigh,
            MaterialTheme.colorScheme.onSurfaceVariant
        )
        BudgetPaceStatus.ON_TRACK -> Triple(
            "On track",
            obolColors.incomeContainer,
            obolColors.onIncomeContainer
        )
        BudgetPaceStatus.AHEAD_OF_PACE -> Triple(
            "Ahead of pace",
            obolColors.warningContainer,
            obolColors.warning
        )
        BudgetPaceStatus.NEAR_LIMIT -> Triple(
            "Near limit",
            obolColors.warningContainer,
            obolColors.warning
        )
        BudgetPaceStatus.OVER_BUDGET -> Triple(
            "Over budget",
            obolColors.overBudgetContainer,
            obolColors.overBudget
        )
    }

    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(999.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = fg,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        trailing?.invoke()
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.large
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .padding(12.dp)
                        .size(26.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(12.dp))
                TextButton(onClick = onAction) {
                    Text(text = actionLabel)
                }
            }
        }
    }
}

@Composable
fun CurrencyPickerDialog(
    selectedCode: String,
    onSelect: (CurrencySpec) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) {
            CurrencyCatalog.currencies
        } else {
            CurrencyCatalog.currencies.filter {
                it.code.lowercase().contains(q) ||
                    it.displayName.lowercase().contains(q) ||
                    it.symbol.lowercase().contains(q)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Select Currency",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search code or currency") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 340.dp)
                ) {
                    items(filtered, key = { it.code }) { spec ->
                        val isSelected = spec.code.equals(selectedCode, ignoreCase = true)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelect(spec) }
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = spec.symbol.trim(),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "${spec.code} · ${spec.displayName}",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                    val preview = CurrencyFormatter.format(BigDecimal("1250"), spec)
                                    Text(
                                        text = "Format: $preview",
                                        style = MaterialTheme.typography.bodySmall.tabularNumerals(),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (isSelected) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}
