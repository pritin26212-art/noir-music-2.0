package com.noir.music.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.ui.graphics.vector.ImageVector

enum class NoirRoute(
    val route: String,
    val title: String,
    val showInBottomBar: Boolean = false,
    val icon: ImageVector? = null
) {
    Home("home", "Главная", true, Icons.Outlined.Home),
    Search("search", "Поиск", true, Icons.Outlined.Search),
    Library("library", "Медиатека", true, Icons.Outlined.LibraryMusic),
    Wave("wave", "Моя волна", true, Icons.Outlined.GraphicEq),
    Settings("settings", "Настройки", true, Icons.Outlined.Settings),
    Playlists("playlists", "Плейлисты"),
    Player("player", "Воспроизведение"),
    NoirAi("noir_ai", "NOIR AI"),
    Stats("stats", "Статистика"),
    Transfer("transfer", "Перенос")
}
