package com.febri.tv.util

import com.febri.tv.data.model.Channel
import com.febri.tv.data.model.DefaultCategories
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Formatters {

    fun formatUpdatedAt(timestampMillis: Long): String {
        if (timestampMillis <= 0L) return "Belum diperbarui"
        val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID"))
        return sdf.format(Date(timestampMillis))
    }

    fun formatTime(timestampMillis: Long): String {
        val sdf = SimpleDateFormat("HH:mm", Locale("id", "ID"))
        return sdf.format(Date(timestampMillis))
    }

    fun channelInitials(name: String): String {
        val words = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        return when {
            words.isEmpty() -> "TV"
            words.size == 1 -> words[0].take(2).uppercase(Locale.ROOT)
            else -> "${words[0].first()}${words[1].first()}".uppercase(Locale.ROOT)
        }
    }

    /**
     * Mempertahankan nama group-title / wilayah asli dari playlist agar dropdown
     * kategori (mis. INDONESIA, EVENT, SPORTS, KIDS, MOVIES, MUSIC, MALAYSIA) akurat.
     */
    fun normalizeCategory(rawGroup: String): String {
        val g = rawGroup.trim()
        if (g.isEmpty()) return "Lainnya"
        return g
    }

    fun displayCategoryLabel(category: String): String {
        return when {
            category.equals(DefaultCategories.FAVORITES, ignoreCase = true) -> "FAVORIT"
            category.equals(DefaultCategories.ALL, ignoreCase = true) -> "SEMUA"
            else -> category.uppercase(Locale.ROOT)
        }
    }

    fun buildCategoryList(channels: List<Channel>): List<String> {
        val dynamicGroups = channels
            .map { normalizeCategory(it.groupTitle) }
            .distinctBy { it.lowercase(Locale.ROOT) }
            .sortedBy { it.uppercase(Locale.ROOT) }
        return listOf(DefaultCategories.FAVORITES, DefaultCategories.ALL) + dynamicGroups
    }

    fun buildCategoryCounts(
        channels: List<Channel>,
        favoriteIds: Set<String>
    ): List<Pair<String, Int>> {
        val favCount = channels.count { it.id in favoriteIds }
        val grouped = channels.groupBy { normalizeCategory(it.groupTitle).uppercase(Locale.ROOT) }
        val dynamicPairs = grouped.entries
            .map { (key, list) ->
                val canonical = list.first().groupTitle.trim().ifBlank { "Lainnya" }
                canonical to list.size
            }
            .sortedBy { it.first.uppercase(Locale.ROOT) }
            .filterNot { (name, _) ->
                name.equals(DefaultCategories.FAVORITES, ignoreCase = true) ||
                    name.equals(DefaultCategories.ALL, ignoreCase = true)
            }
        return listOf(
            DefaultCategories.FAVORITES to favCount,
            DefaultCategories.ALL to channels.size
        ) + dynamicPairs
    }

    fun matchesCategory(
        channel: Channel,
        selectedCategory: String,
        favoriteIds: Set<String> = emptySet()
    ): Boolean {
        return when {
            selectedCategory.equals(DefaultCategories.ALL, ignoreCase = true) -> true
            selectedCategory.equals(DefaultCategories.FAVORITES, ignoreCase = true) ->
                channel.id in favoriteIds
            else -> normalizeCategory(channel.groupTitle)
                .equals(selectedCategory.trim(), ignoreCase = true)
        }
    }
}
