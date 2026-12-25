package com.febri.tv.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.graphics.vector.ImageVector

enum class BottomNavTab(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    HOME("home", "Beranda", Icons.Rounded.Home),
    CATEGORIES("categories", "Kategori", Icons.Rounded.Category),
    FAVORITES("favorites", "Favorit", Icons.Rounded.Favorite),
    SETTINGS("settings", "Pengaturan", Icons.Rounded.Settings)
}
