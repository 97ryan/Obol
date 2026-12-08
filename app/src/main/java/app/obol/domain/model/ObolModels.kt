package app.obol.domain.model

import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth

/**
 * Controls how much structural detail is presented in the UI.
 * Switching modes never deletes or alters underlying Room data.
 */
enum class ComplexityMode {
    SIMPLE,
    DETAILED
}

enum class TransactionType {
    EXPENSE,
    INCOME
}

enum class CategoryType {
    EXPENSE,
    INCOME,
    BOTH
}

enum class RecurrenceUnit(val labelPlural: String, val labelSingular: String, val shortLabel: String) {
    MONTHS("months", "month", "mo"),
    WEEKS("weeks", "week", "wk"),
    DAYS("days", "day", "d"),
    YEARS("years", "year", "yr")
}

enum class ThemeMode(val label: String) {
    SYSTEM("System Default"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class AccentPalette(val label: String, val subtitle: String) {
    DYNAMIC("Material You", "Follows device wallpaper (Android 12+)"),
    OLIVE("Olive", "Warm archaic sage & parchment"),
    SLATE("Slate", "Cool mineral stone & ink"),
    TERRACOTTA("Terracotta", "Sun-baked clay & linen"),
    COBALT("Cobalt", "Deep Aegean indigo"),
    MONOCHROME("Monochrome", "High-contrast obsidian & alabaster")
}

enum class BudgetPaceStatus {
    NO_BUDGET_SET,
    ON_TRACK,
    AHEAD_OF_PACE,
    NEAR_LIMIT,
    OVER_BUDGET
}

enum class RecurringBillingMode(val label: String) {
    BILLED_MONTHS_ONLY("Billed months"),
    SPREAD_MONTHLY("Spread monthly")
}

data class CurrencySpec(
    val code: String,
    val symbol: String,
    val displayName: String,
    val fractionDigits: Int
)

data class Category(
    val id: Long = 0L,
    val name: String,
    val iconKey: String,
    val type: CategoryType = CategoryType.EXPENSE,
    val isHidden: Boolean = false,
    val isDefault: Boolean = false,
    val sortOrder: Int = 0
)

data class Transaction(
    val id: Long = 0L,
    val amount: BigDecimal,
    val type: TransactionType,
    val categoryId: Long? = null,
    val note: String = "",
    val date: LocalDate,
    val createdAtEpochMillis: Long = System.currentTimeMillis()
)

data class PeriodicExpense(
    val id: Long = 0L,
    val name: String,
    val totalCost: BigDecimal,
    val intervalValue: BigDecimal,
    val intervalUnit: RecurrenceUnit = RecurrenceUnit.MONTHS,
    val categoryId: Long? = null,
    val startDate: LocalDate? = null,
    val note: String = "",
    val isActive: Boolean = true,
    val createdAtEpochMillis: Long = System.currentTimeMillis()
)

data class UserPreferences(
    val monthlyBudgetCap: BigDecimal = BigDecimal("2500.00"),
    val complexityMode: ComplexityMode = ComplexityMode.SIMPLE,
    val currencyCode: String = "USD",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val amoledBlack: Boolean = false,
    val accentPalette: AccentPalette = AccentPalette.DYNAMIC,
    val recurringBillingMode: RecurringBillingMode = RecurringBillingMode.BILLED_MONTHS_ONLY,
    val hasCompletedOnboarding: Boolean = false
)

data class RenewalInfo(
    val nextDate: LocalDate,
    val daysUntil: Long,
    val isFutureStart: Boolean
)

data class PeriodicMonthImpact(
    val expense: PeriodicExpense,
    val amount: BigDecimal,
    val billingDates: List<LocalDate> = emptyList(),
    val isSmoothed: Boolean = false,
    val isUndatedFallback: Boolean = false
)

data class CategorySpending(
    val categoryId: Long?,
    val categoryName: String,
    val iconKey: String,
    val isUncategorized: Boolean,
    val oneOffAmount: BigDecimal,
    val amortizedAmount: BigDecimal,
    val totalAmount: BigDecimal,
    val shareOfSpendingPercent: BigDecimal,
    val transactions: List<Transaction>,
    val periodicItems: List<PeriodicExpense>,
    val periodicImpacts: List<PeriodicMonthImpact> = emptyList()
)

data class MonthlyBudgetSummary(
    val month: YearMonth,
    val budgetCap: BigDecimal,
    val oneOffExpenses: BigDecimal,
    val oneOffExpenseCount: Int = 0,
    val activePeriodicCount: Int = 0,
    val amortizedExpenses: BigDecimal,
    val totalSpent: BigDecimal,
    val projectedMonthEndSpend: BigDecimal = BigDecimal.ZERO,
    val totalIncome: BigDecimal,
    val remainingBudget: BigDecimal,
    val percentUsed: BigDecimal,
    val oneOffPercentOfBudget: BigDecimal,
    val amortizedPercentOfBudget: BigDecimal,
    val pacePercentOfMonth: BigDecimal,
    val paceStatus: BudgetPaceStatus,
    val dailySafeSpend: BigDecimal,
    val netCashflow: BigDecimal,
    val recurringBillingMode: RecurringBillingMode = RecurringBillingMode.BILLED_MONTHS_ONLY,
    val categoryBreakdowns: List<CategorySpending>
)

data class ChangelogEntry(
    val version: String,
    val date: String,
    val title: String,
    val highlights: List<String>
)
