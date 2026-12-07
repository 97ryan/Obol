package app.obol.ui.icons

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalGroceryStore
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.ui.graphics.vector.ImageVector

data class CategoryIconOption(
    val key: String,
    val label: String,
    val icon: ImageVector
)

object CategoryIcons {
    val options: List<CategoryIconOption> = listOf(
        CategoryIconOption("home", "Home", Icons.Rounded.Home),
        CategoryIconOption("directions_car", "Car", Icons.Rounded.DirectionsCar),
        CategoryIconOption("directions_bus", "Transit", Icons.Rounded.DirectionsBus),
        CategoryIconOption("restaurant", "Food", Icons.Rounded.Restaurant),
        CategoryIconOption("local_grocery_store", "Groceries", Icons.Rounded.LocalGroceryStore),
        CategoryIconOption("coffee", "Coffee", Icons.Rounded.Coffee),
        CategoryIconOption("receipt_long", "Bills", Icons.AutoMirrored.Rounded.ReceiptLong),
        CategoryIconOption("bolt", "Utilities", Icons.Rounded.Bolt),
        CategoryIconOption("water_drop", "Water", Icons.Rounded.WaterDrop),
        CategoryIconOption("phone_android", "Phone", Icons.Rounded.PhoneAndroid),
        CategoryIconOption("subscriptions", "Subscriptions", Icons.Rounded.Subscriptions),
        CategoryIconOption("shopping_bag", "Shopping", Icons.Rounded.ShoppingBag),
        CategoryIconOption("savings", "Savings", Icons.Rounded.Savings),
        CategoryIconOption("favorite", "Health", Icons.Rounded.Favorite),
        CategoryIconOption("medical_services", "Medical", Icons.Rounded.MedicalServices),
        CategoryIconOption("fitness_center", "Fitness", Icons.Rounded.FitnessCenter),
        CategoryIconOption("spa", "Wellness", Icons.Rounded.Spa),
        CategoryIconOption("account_balance_wallet", "Income", Icons.Rounded.AccountBalanceWallet),
        CategoryIconOption("credit_card", "Card", Icons.Rounded.CreditCard),
        CategoryIconOption("computer", "Tech", Icons.Rounded.Computer),
        CategoryIconOption("build", "Maintenance", Icons.Rounded.Build),
        CategoryIconOption("flight", "Travel", Icons.Rounded.Flight),
        CategoryIconOption("school", "Education", Icons.Rounded.School),
        CategoryIconOption("auto_stories", "Books", Icons.Rounded.AutoStories),
        CategoryIconOption("music_note", "Media", Icons.Rounded.MusicNote),
        CategoryIconOption("pets", "Pets", Icons.Rounded.Pets),
        CategoryIconOption("label", "Uncategorized", Icons.AutoMirrored.Rounded.Label),
        CategoryIconOption("category", "General", Icons.Rounded.Category)
    )

    private val byKey: Map<String, ImageVector> = options.associate { it.key to it.icon }

    fun resolve(iconKey: String): ImageVector {
        return byKey[iconKey] ?: Icons.AutoMirrored.Rounded.Label
    }
}
