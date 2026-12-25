package com.febri.tv.data.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.io.InputStream
import java.util.concurrent.TimeUnit

object NetworkClient {

    private const val MAX_PLAYLIST_BYTES = 20L * 1024L * 1024L // 20 MB batas aman RAM
    const val DEFAULT_USER_AGENT = "FEBRI-TV/1.0 (Android)"

    val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .retryOnConnectionFailure(true)
            .build()
    }

    suspend fun downloadText(url: String): String = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(url.trim())
            .header("User-Agent", DEFAULT_USER_AGENT)
            .build()

        okHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("Gagal mengunduh (HTTP ${response.code}). Periksa URL atau koneksi Anda.")
            }
            val body = response.body ?: throw IOException("Respons kosong dari server.")
            val contentLength = body.contentLength()
            if (contentLength > MAX_PLAYLIST_BYTES) {
                throw IOException("Ukuran file melebihi batas aman 20 MB.")
            }

            val input = body.byteStream()
            val output = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            var total = 0L
            while (true) {
                val read = input.read(buffer)
                if (read == -1) break
                total += read
                if (total > MAX_PLAYLIST_BYTES) {
                    throw IOException("Ukuran playlist melebihi batas aman 20 MB.")
                }
                output.write(buffer, 0, read)
            }
            output.toString(Charsets.UTF_8.name())
        }
    }

    suspend fun <T> streamResponse(url: String, block: (InputStream) -> T): T =
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url(url.trim())
                .header("User-Agent", DEFAULT_USER_AGENT)
                .build()

            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IOException("Gagal memuat EPG (HTTP ${response.code}).")
                }
                val body = response.body ?: throw IOException("Respons EPG kosong.")
                body.byteStream().use(block)
            }
        }
}
