package com.febri.tv.data.model

enum class PlaylistSourceType {
    URL,
    LOCAL_FILE
}

enum class AppThemeMode(val label: String) {
    DARK("Hitam & Merah"),
    AMOLED("Hitam Pekat (AMOLED)"),
    SYSTEM("Ikuti Sistem")
}

data class PlaylistMeta(
    val id: String,
    val name: String,
    val sourceType: PlaylistSourceType,
    val sourceUrl: String? = null,
    val localUri: String? = null,
    val epgUrl: String? = null,
    val channelCount: Int = 0,
    val skippedCount: Int = 0,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class Channel(
    val id: String,
    val playlistId: String,
    val tvgId: String = "",
    val tvgName: String = "",
    val displayName: String,
    val tvgLogo: String = "",
    val groupTitle: String = "",
    val streamUrl: String
)

data class WatchHistoryEntry(
    val channelId: String,
    val watchedAtMillis: Long
)

data class EpgProgram(
    val channelTvgId: String,
    val title: String,
    val description: String = "",
    val category: String = "",
    val startMillis: Long,
    val stopMillis: Long
)

data class EpgNowNext(
    val current: EpgProgram? = null,
    val next: EpgProgram? = null
)

data class AppSettings(
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val autoRefreshOnStart: Boolean = false,
    val openPlayerInLandscape: Boolean = false,
    val showEpgInPlayer: Boolean = true,
    val lowBufferMode: Boolean = false,
    val customEpgUrl: String = ""
)

data class M3uParseResult(
    val epgUrls: List<String>,
    val channels: List<Channel>,
    val skippedCount: Int
)

object DefaultCategories {
    const val FAVORITES = "FAVORIT"
    const val ALL = "Semua"
    const val NATIONAL = "Nasional"
    const val NEWS = "Berita"
    const val ENTERTAINMENT = "Hiburan"
    const val SPORTS = "Olahraga"
    const val KIDS = "Anak-anak"

    val FIXED_ORDER = listOf(
        ALL,
        NATIONAL,
        NEWS,
        ENTERTAINMENT,
        SPORTS,
        KIDS
    )
}
