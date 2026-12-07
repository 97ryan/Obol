package app.obol.data.local.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import app.obol.domain.model.CategoryType

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val iconKey: String,
    val type: CategoryType = CategoryType.EXPENSE,
    val isHidden: Boolean = false,
    val isDefault: Boolean = false,
    val sortOrder: Int = 0
)
