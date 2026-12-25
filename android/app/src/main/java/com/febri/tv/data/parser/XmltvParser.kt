package com.febri.tv.data.parser

import com.febri.tv.data.model.EpgProgram
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.BufferedInputStream
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.zip.GZIPInputStream

/**
 * Parser XMLTV berbasis streaming XmlPullParser agar hemat RAM.
 * Hanya menyimpan program yang cocok dengan tvg-id pada playlist pengguna
 * dan berada di jendela waktu yang relevan (-2 jam s/d +24 jam).
 */
object XmltvParser {

    private const val PAST_WINDOW_MS = 2L * 60L * 60L * 1000L
    private const val FUTURE_WINDOW_MS = 24L * 60L * 60L * 1000L

    fun parse(
        inputStream: InputStream,
        allowedTvgIds: Set<String>,
        nowMillis: Long = System.currentTimeMillis()
    ): Map<String, List<EpgProgram>> {
        if (allowedTvgIds.isEmpty()) return emptyMap()

        val normalizedAllowed = allowedTvgIds.map { it.trim().lowercase(Locale.ROOT) }.toSet()
        val result = mutableMapOf<String, MutableList<EpgProgram>>()

        val buffered = BufferedInputStream(inputStream)
        val decodedStream: InputStream = if (isGzipStream(buffered)) {
            GZIPInputStream(buffered)
        } else {
            buffered
        }

        decodedStream.use { stream ->
            val factory = XmlPullParserFactory.newInstance().apply {
                isNamespaceAware = false
            }
            val parser = factory.newPullParser()
            parser.setInput(stream, null)

            var eventType = parser.eventType
            var inProgramme = false
            var channelId = ""
            var startMs = 0L
            var stopMs = 0L
            val titleBuf = StringBuilder()
            val descBuf = StringBuilder()
            val categoryBuf = StringBuilder()
            var currentTag = ""

            while (eventType != XmlPullParser.END_DOCUMENT) {
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        val tag = parser.name.orEmpty().lowercase(Locale.ROOT)
                        currentTag = tag
                        if (tag == "programme") {
                            val rawCh = parser.getAttributeValue(null, "channel").orEmpty().trim()
                            val key = rawCh.lowercase(Locale.ROOT)
                            if (key in normalizedAllowed) {
                                startMs = parseXmltvTime(parser.getAttributeValue(null, "start"))
                                stopMs = parseXmltvTime(parser.getAttributeValue(null, "stop"))
                                if (startMs > 0L && stopMs > startMs &&
                                    stopMs >= nowMillis - PAST_WINDOW_MS &&
                                    startMs <= nowMillis + FUTURE_WINDOW_MS
                                ) {
                                    inProgramme = true
                                    channelId = key
                                    titleBuf.setLength(0)
                                    descBuf.setLength(0)
                                    categoryBuf.setLength(0)
                                }
                            }
                        }
                    }

                    XmlPullParser.TEXT -> {
                        if (inProgramme) {
                            val text = parser.text.orEmpty()
                            when (currentTag) {
                                "title" -> titleBuf.append(text)
                                "desc" -> descBuf.append(text)
                                "category" -> categoryBuf.append(text)
                            }
                        }
                    }

                    XmlPullParser.END_TAG -> {
                        val tag = parser.name.orEmpty().lowercase(Locale.ROOT)
                        if (tag == "programme" && inProgramme) {
                            val title = titleBuf.toString().trim()
                            if (title.isNotEmpty()) {
                                val list = result.getOrPut(channelId) { mutableListOf() }
                                list.add(
                                    EpgProgram(
                                        channelTvgId = channelId,
                                        title = title,
                                        description = descBuf.toString().trim(),
                                        category = categoryBuf.toString().trim(),
                                        startMillis = startMs,
                                        stopMillis = stopMs
                                    )
                                )
                            }
                            inProgramme = false
                            channelId = ""
                        }
                        currentTag = ""
                    }
                }
                eventType = parser.next()
            }
        }

        result.values.forEach { list -> list.sortBy { it.startMillis } }
        return result
    }

    /**
     * Format umum XMLTV: "20261225140000 +0700" atau "20261225140000"
     */
    private fun parseXmltvTime(raw: String?): Long {
        if (raw.isNullOrBlank()) return 0L
        val trimmed = raw.trim()

        val withZone = Regex("""^(\d{14})\s*([+-]\d{4})$""").matchEntire(trimmed)
        if (withZone != null) {
            return try {
                val sdf = SimpleDateFormat("yyyyMMddHHmmss Z", Locale.US)
                sdf.parse("${withZone.groupValues[1]} ${withZone.groupValues[2]}")?.time ?: 0L
            } catch (_: Exception) {
                0L
            }
        }

        val noZone = Regex("""^(\d{14})""").find(trimmed)
        if (noZone != null) {
            return try {
                val sdf = SimpleDateFormat("yyyyMMddHHmmss", Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                sdf.parse(noZone.groupValues[1])?.time ?: 0L
            } catch (_: Exception) {
                0L
            }
        }

        return 0L
    }

    private fun isGzipStream(stream: BufferedInputStream): Boolean {
        stream.mark(2)
        val b1 = stream.read()
        val b2 = stream.read()
        stream.reset()
        return b1 == 0x1f && b2 == 0x8b
    }
}
