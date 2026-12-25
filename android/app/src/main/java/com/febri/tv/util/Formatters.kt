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
     * Mencocokkan group-title dari playlist ke kategori standar bila relevan,
     * atau mempertahankan nama group-title asli jika tidak cocok.
     */
    fun normalizeCategory(rawGroup: String): String {
        val g = rawGroup.trim()
        if (g.isEmpty()) return "Lainnya"
        val lower = g.lowercase(Locale.ROOT)
        return when {
            lower.contains("nasional") || lower.contains("national") || lower == "indonesia" ->
                DefaultCategories.NATIONAL
            lower.contains("berita") || lower.contains("news") ->
                DefaultCategories.NEWS
            lower.contains("hiburan") || lower.contains("entertain") || lower.contains("drama") || lower.contains("musik") || lower.contains("music") ->
                DefaultCategories.ENTERTAINMENT
            lower.contains("olahraga") || lower.contains("sport") || lower.contains("bola") || lower.contains("soccer") ->
                DefaultCategories.SPORTS
            lower.contains("anak") || lower.contains("kids") || lower.contains("kartun") || lower.contains("cartoon") ->
                DefaultCategories.KIDS
            else -> g
        }
    }

    fun buildCategoryList(channels: List<Channel>): List<String> {
        val dynamicGroups = channels
            .map { normalizeCategory(it.groupTitle) }
            .filter { it !in DefaultCategories.FIXED_ORDER }
            .distinct()
            .sorted()
        return DefaultCategories.FIXED_ORDER + dynamicGroups
    }

    fun matchesCategory(channel: Channel, selectedCategory: String): Boolean {
        if (selectedCategory == DefaultCategories.ALL) return true
        return normalizeCategory(channel.groupTitle) == selectedCategory
    }
}
