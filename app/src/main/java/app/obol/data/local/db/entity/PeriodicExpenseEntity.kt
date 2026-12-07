package app.obol.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import app.obol.domain.model.PeriodicKind
import app.obol.domain.model.RecurrenceUnit
import java.math.BigDecimal

@Entity(
    tableName = "periodic_expenses",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["categoryId"])
    ]
)
data class PeriodicExpenseEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val totalCost: BigDecimal,
    val intervalValue: BigDecimal,
    val intervalUnit: RecurrenceUnit,
    val categoryId: Long?,
    val startDateEpochDay: Long,
    val note: String,
    val isActive: Boolean,
    @ColumnInfo(defaultValue = "'PERIODIC'")
    val kind: PeriodicKind = PeriodicKind.PERIODIC,
    val createdAtEpochMillis: Long
)
