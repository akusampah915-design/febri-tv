package com.febri.tv.data.parser

import com.febri.tv.data.model.Channel
import com.febri.tv.data.model.M3uParseResult
import java.io.BufferedReader
import java.io.StringReader
import java.security.MessageDigest

/**
 * Parser playlist M3U / M3U8 yang memisahkan URL sumber playlist
 * dari URL streaming masing-masing channel.
 *
 * Mendukung:
 * - Header #EXTM3U (serta atribut url-tvg / x-tvg-url)
 * - #EXTINF (tvg-id, tvg-name, tvg-logo, group-title)
 * - #EXTGRP sebagai fallback kategori
 */
object M3uParser {

    private val ATTRIBUTE_REGEX = Regex("""([\w-]+)\s*=\s*(?:"([^"]*)"|'([^']*)'|([^\s,]+))""")
    private val ALLOWED_SCHEMES = setOf("http://", "https://", "rtmp://", "rtsp://", "rtmps://")

    fun parse(content: String, playlistId: String): M3uParseResult {
        val cleaned = content.removePrefix("\uFEFF")
        val reader = BufferedReader(StringReader(cleaned))

        val epgUrls = mutableListOf<String>()
        val channels = mutableListOf<Channel>()
        val seenIds = mutableSetOf<String>()
        var skippedCount = 0

        var pendingAttrs: Map<String, String> = emptyMap()
        var pendingName = ""
        var pendingGroup = ""
        var hasPendingExtInf = false

        reader.useLines { lines ->
            lines.forEach { rawLine ->
                val line = rawLine.trim()
                if (line.isEmpty()) return@forEach

                when {
                    line.startsWith("#EXTM3U", ignoreCase = true) -> {
                        val headerAttrs = extractAttributes(line.substringAfter("#EXTM3U", ""))
                        val tvgUrlAttr = headerAttrs["url-tvg"] ?: headerAttrs["x-tvg-url"]
                        if (!tvgUrlAttr.isNullOrBlank()) {
                            tvgUrlAttr.split(",")
                                .map { it.trim() }
                                .filter { it.startsWith("http://", true) || it.startsWith("https://", true) }
                                .forEach { if (it !in epgUrls) epgUrls.add(it) }
                        }
                    }

                    line.startsWith("#EXTINF", ignoreCase = true) -> {
                        val afterTag = line.substringAfter(":", "")
                        val metaPart = splitExtInfMetaAndName(afterTag).first
                        val namePart = splitExtInfMetaAndName(afterTag).second

                        pendingAttrs = extractAttributes(metaPart)
                        pendingName = namePart.trim()
                        pendingGroup = pendingAttrs["group-title"].orEmpty().trim()
                        hasPendingExtInf = true
                    }

                    line.startsWith("#EXTGRP:", ignoreCase = true) -> {
                        val groupFromTag = line.substringAfter(":", "").trim()
                        if (pendingGroup.isEmpty() && groupFromTag.isNotEmpty()) {
                            pendingGroup = groupFromTag
                        }
                    }

                    line.startsWith("#") -> {
                        // Abaikan direktif lain seperti #EXTVLCOPT, #KODIPROP, komentar, dll.
                    }

                    else -> {
                        if (isValidStreamUrl(line)) {
                            val tvgId = pendingAttrs["tvg-id"].orEmpty().trim()
                            val tvgName = pendingAttrs["tvg-name"].orEmpty().trim()
                            val tvgLogo = pendingAttrs["tvg-logo"].orEmpty().trim()
                            val groupTitle = pendingGroup.ifBlank {
                                pendingAttrs["group-title"].orEmpty().trim()
                            }
                            val displayName = when {
                                pendingName.isNotBlank() -> pendingName
                                tvgName.isNotBlank() -> tvgName
                                tvgId.isNotBlank() -> tvgId
                                else -> deriveNameFromUrl(line)
                            }

                            val baseId = buildStableId(playlistId, tvgId, displayName, line)
                            var uniqueId = baseId
                            var suffix = 2
                            while (!seenIds.add(uniqueId)) {
                                uniqueId = "${baseId}_$suffix"
                                suffix++
                            }

                            channels.add(
                                Channel(
                                    id = uniqueId,
                                    playlistId = playlistId,
                                    tvgId = tvgId,
                                    tvgName = tvgName,
                                    displayName = displayName,
                                    tvgLogo = tvgLogo,
                                    groupTitle = groupTitle,
                                    streamUrl = line
                                )
                            )
                        } else if (hasPendingExtInf) {
                            skippedCount++
                        }

                        pendingAttrs = emptyMap()
                        pendingName = ""
                        pendingGroup = ""
                        hasPendingExtInf = false
                    }
                }
            }
        }

        if (hasPendingExtInf) {
            skippedCount++
        }

        return M3uParseResult(
            epgUrls = epgUrls,
            channels = channels,
            skippedCount = skippedCount
        )
    }

    /**
     * Memisahkan bagian metadata (#EXTINF:-1 tvg-id="...") dengan nama channel
     * setelah koma terakhir yang tidak berada di dalam tanda kutip.
     */
    private fun splitExtInfMetaAndName(afterColon: String): Pair<String, String> {
        var inDoubleQuotes = false
        var inSingleQuotes = false
        var splitIndex = -1

        for (i in afterColon.indices) {
            val ch = afterColon[i]
            when {
                ch == '"' && !inSingleQuotes -> inDoubleQuotes = !inDoubleQuotes
                ch == '\'' && !inDoubleQuotes -> inSingleQuotes = !inSingleQuotes
                ch == ',' && !inDoubleQuotes && !inSingleQuotes -> {
                    splitIndex = i
                    break
                }
            }
        }

        return if (splitIndex >= 0) {
            afterColon.substring(0, splitIndex) to afterColon.substring(splitIndex + 1)
        } else {
            afterColon to ""
        }
    }

    private fun extractAttributes(meta: String): Map<String, String> {
        val result = mutableMapOf<String, String>()
        ATTRIBUTE_REGEX.findAll(meta).forEach { match ->
            val key = match.groupValues[1].lowercase()
            val value = match.groupValues[2]
                .ifEmpty { match.groupValues[3] }
                .ifEmpty { match.groupValues[4] }
            result[key] = value
        }
        return result
    }

    fun isValidStreamUrl(url: String): Boolean {
        val lower = url.trim().lowercase()
        return ALLOWED_SCHEMES.any { lower.startsWith(it) } && lower.length > 10
    }

    fun isValidPlaylistUrl(url: String): Boolean {
        val lower = url.trim().lowercase()
        return (lower.startsWith("http://") || lower.startsWith("https://")) && lower.length > 10
    }

    private fun deriveNameFromUrl(url: String): String {
        val cleaned = url.substringBefore("?").substringBefore("#").trimEnd('/')
        val segment = cleaned.substringAfterLast("/", "Channel")
        return segment.substringBeforeLast(".").ifBlank { "Channel" }
    }

    private fun buildStableId(
        playlistId: String,
        tvgId: String,
        displayName: String,
        streamUrl: String
    ): String {
        val raw = "$playlistId|$tvgId|$displayName|$streamUrl"
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return digest.take(10).joinToString("") { "%02x".format(it) }
    }
}
