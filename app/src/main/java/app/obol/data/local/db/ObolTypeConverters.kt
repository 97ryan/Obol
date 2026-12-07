package app.obol.data.local.db

import androidx.room.TypeConverter
import app.obol.domain.model.CategoryType
import app.obol.domain.model.PeriodicKind
import app.obol.domain.model.RecurrenceUnit
import app.obol.domain.model.TransactionType
import java.math.BigDecimal

class ObolTypeConverters {

    @TypeConverter
    fun fromBigDecimal(value: BigDecimal?): String? = value?.toPlainString()

    @TypeConverter
    fun toBigDecimal(value: String?): BigDecimal? = value?.let { BigDecimal(it) }

    @TypeConverter
    fun fromTransactionType(type: TransactionType): String = type.name

    @TypeConverter
    fun toTransactionType(raw: String): TransactionType = TransactionType.valueOf(raw)

    @TypeConverter
    fun fromCategoryType(type: CategoryType): String = type.name

    @TypeConverter
    fun toCategoryType(raw: String): CategoryType = CategoryType.valueOf(raw)

    @TypeConverter
    fun fromRecurrenceUnit(unit: RecurrenceUnit): String = unit.name

    @TypeConverter
    fun toRecurrenceUnit(raw: String): RecurrenceUnit = RecurrenceUnit.valueOf(raw)

    @TypeConverter
    fun fromPeriodicKind(kind: PeriodicKind): String = kind.name

    @TypeConverter
    fun toPeriodicKind(raw: String?): PeriodicKind =
        raw?.let { runCatching { PeriodicKind.valueOf(it) }.getOrNull() } ?: PeriodicKind.PERIODIC
}
