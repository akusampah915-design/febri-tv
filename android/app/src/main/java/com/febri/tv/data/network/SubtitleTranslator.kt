package com.febri.tv.data.network

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONArray
import java.io.IOException
import java.net.URLEncoder
import java.util.Locale

/**
 * Penerjemah teks subtitle ringan ke Bahasa Indonesia berbasis OkHttp & JSON bawaan Android
 * tanpa dependensi eksternal berat. Hanya menerjemahkan potongan teks subtitle (cue) ketika
 * pengguna mengaktifkan fitur Subtitle Otomatis (ID).
 */
object SubtitleTranslator {

    private const val MAX_CACHE_ENTRIES = 250
    private const val MAX_QUERY_LENGTH = 500

    private val cacheLock = Any()
    private val translationCache = object : LinkedHashMap<String, String>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?): Boolean {
            return size > MAX_CACHE_ENTRIES
        }
    }

    fun isIndonesianLanguageCode(languageCode: String?): Boolean {
        val norm = languageCode?.trim()?.lowercase(Locale.ROOT).orEmpty()
        return norm == "id" || norm == "ind" || norm == "in" ||
            norm.startsWith("id-") || norm.startsWith("id_") ||
            norm.startsWith("in-") || norm.startsWith("in_")
    }

    suspend fun translateToIndonesian(
        text: String,
        sourceLanguageHint: String? = null
    ): Result<String> {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return Result.success("")
        if (isIndonesianLanguageCode(sourceLanguageHint)) {
            return Result.success(trimmed)
        }

        val normalizedKey = trimmed.replace(Regex("""\s+"""), " ")
        synchronized(cacheLock) {
            translationCache[normalizedKey]?.let { cached ->
                return Result.success(cached)
            }
        }

        return withContext(Dispatchers.IO) {
            try {
                val queryText = if (normalizedKey.length > MAX_QUERY_LENGTH) {
                    normalizedKey.take(MAX_QUERY_LENGTH)
                } else {
                    normalizedKey
                }
                val encoded = URLEncoder.encode(queryText, "UTF-8")
                val url = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=id&dt=t&q=$encoded"

                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", NetworkClient.DEFAULT_USER_AGENT)
                    .build()

                NetworkClient.okHttpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        return@withContext Result.failure(
                            IOException("Layanan terjemahan mengembalikan HTTP ${response.code}")
                        )
                    }
                    val body = response.body?.string().orEmpty()
                    val translated = parseTranslateResponse(body)
                    if (translated.isBlank()) {
                        return@withContext Result.failure(
                            IOException("Respons terjemahan kosong")
                        )
                    }
                    synchronized(cacheLock) {
                        translationCache[normalizedKey] = translated
                    }
                    Result.success(translated)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    private fun parseTranslateResponse(rawJson: String): String {
        val root = JSONArray(rawJson)
        val sentences = root.optJSONArray(0) ?: return ""
        val builder = StringBuilder()
        for (i in 0 until sentences.length()) {
            val segment = sentences.optJSONArray(i) ?: continue
            val part = segment.optString(0, "")
            builder.append(part)
        }
        return builder.toString().trim()
    }
}
