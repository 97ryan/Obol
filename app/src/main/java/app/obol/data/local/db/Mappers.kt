package app.obol.data.local.db

import app.obol.data.local.db.entity.CategoryEntity
import app.obol.data.local.db.entity.PeriodicExpenseEntity
import app.obol.data.local.db.entity.TransactionEntity
import app.obol.domain.model.Category
import app.obol.domain.model.PeriodicExpense
import app.obol.domain.model.Transaction
import java.time.LocalDate

fun CategoryEntity.toDomain(): Category = Category(
    id = id,
    name = name,
    iconKey = iconKey,
    type = type,
    isHidden = isHidden,
    isDefault = isDefault,
    sortOrder = sortOrder
)

fun Category.toEntity(): CategoryEntity = CategoryEntity(
    id = id,
    name = name,
    iconKey = iconKey,
    type = type,
    isHidden = isHidden,
    isDefault = isDefault,
    sortOrder = sortOrder
)

fun TransactionEntity.toDomain(): Transaction = Transaction(
    id = id,
    amount = amount,
    type = type,
    categoryId = categoryId,
    note = note,
    date = LocalDate.ofEpochDay(dateEpochDay),
    createdAtEpochMillis = createdAtEpochMillis
)

fun Transaction.toEntity(): TransactionEntity = TransactionEntity(
    id = id,
    amount = amount,
    type = type,
    categoryId = categoryId,
    note = note,
    dateEpochDay = date.toEpochDay(),
    createdAtEpochMillis = createdAtEpochMillis
)

fun PeriodicExpenseEntity.toDomain(): PeriodicExpense = PeriodicExpense(
    id = id,
    name = name,
    totalCost = totalCost,
    intervalValue = intervalValue,
    intervalUnit = intervalUnit,
    categoryId = categoryId,
    startDate = LocalDate.ofEpochDay(startDateEpochDay),
    note = note,
    isActive = isActive,
    kind = kind,
    createdAtEpochMillis = createdAtEpochMillis
)

fun PeriodicExpense.toEntity(): PeriodicExpenseEntity = PeriodicExpenseEntity(
    id = id,
    name = name,
    totalCost = totalCost,
    intervalValue = intervalValue,
    intervalUnit = intervalUnit,
    categoryId = categoryId,
    startDateEpochDay = startDate.toEpochDay(),
    note = note,
    isActive = isActive,
    kind = kind,
    createdAtEpochMillis = createdAtEpochMillis
)
