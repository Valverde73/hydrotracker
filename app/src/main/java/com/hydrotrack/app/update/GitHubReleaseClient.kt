package com.hydrotrack.app.update

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class GitHubReleaseClient(
    private val owner: String = GITHUB_OWNER,
    private val repo: String = GITHUB_REPO,
    private val apiToken: String = GITHUB_API_TOKEN
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun checkLatestRelease(currentVersionName: String): UpdateCheckResult =
        withContext(Dispatchers.IO) {
            val endpoint = "https://api.github.com/repos/$owner/$repo/releases/latest"
            var connection: HttpURLConnection? = null
            try {
                connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
                    setRequestProperty("User-Agent", "HydroTrack-Android/$currentVersionName")
                    if (apiToken.isNotBlank()) {
                        setRequestProperty("Authorization", "Bearer $apiToken")
                    }
                }

                when (val code = connection.responseCode) {
                    HttpURLConnection.HTTP_OK -> {
                        val responseBody = connection.inputStream.bufferedReader().use { it.readText() }
                        val release = parseReleaseJson(responseBody)
                            ?: return@withContext UpdateCheckResult.Error(
                                "La última release no incluye un archivo APK descargable."
                            )

                        if (VersionComparator.isNewer(release.tagName, currentVersionName)) {
                            UpdateCheckResult.UpdateAvailable(release)
                        } else {
                            UpdateCheckResult.UpToDate(
                                currentVersion = currentVersionName,
                                latestTag = release.tagName
                            )
                        }
                    }

                    HttpURLConnection.HTTP_NOT_FOUND -> UpdateCheckResult.Error(
                        "No se encontró ninguna release publicada en GitHub todavía."
                    )

                    HttpURLConnection.HTTP_UNAUTHORIZED,
                    HttpURLConnection.HTTP_FORBIDDEN -> UpdateCheckResult.Error(
                        "Acceso denegado o límite de peticiones de GitHub alcanzado (HTTP $code)."
                    )

                    else -> UpdateCheckResult.Error(
                        "Error al consultar actualizaciones (HTTP $code)."
                    )
                }
            } catch (_: IOException) {
                UpdateCheckResult.Error("Sin conexión o error de red al consultar GitHub.")
            } catch (_: Exception) {
                UpdateCheckResult.Error("No se pudo leer la información de la release.")
            } finally {
                connection?.disconnect()
            }
        }

    fun parseReleaseJson(rawJson: String): GitHubReleaseInfo? {
        val dto = json.decodeFromString<GitHubReleaseDto>(rawJson)
        val tagName = dto.tag_name.trim()
        if (tagName.isEmpty()) return null

        val apkAsset = dto.assets.firstOrNull { asset ->
            asset.name.trim().endsWith(".apk", ignoreCase = true) &&
                asset.browser_download_url.isNotBlank()
        } ?: return null

        return GitHubReleaseInfo(
            tagName = tagName,
            releaseName = dto.name?.trim().takeUnless { it.isNullOrBlank() } ?: tagName,
            releaseNotes = dto.body?.trim().orEmpty(),
            apkDownloadUrl = apkAsset.browser_download_url.trim(),
            apkFileName = apkAsset.name.trim(),
            apkSizeBytes = apkAsset.size.coerceAtLeast(0L)
        )
    }

    suspend fun downloadApk(
        downloadUrl: String,
        destinationFile: File,
        expectedSizeBytes: Long = 0L,
        onProgress: (downloadedBytes: Long, totalBytes: Long, progressPercent: Int?) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        var currentUrl = downloadUrl
        var connection: HttpURLConnection? = null
        val partFile = File(destinationFile.parentFile, "${destinationFile.name}.part")

        try {
            destinationFile.parentFile?.mkdirs()
            if (partFile.exists()) partFile.delete()
            if (destinationFile.exists()) destinationFile.delete()

            val originalHost = URL(downloadUrl).host
            var redirectsRemaining = MAX_REDIRECTS

            while (true) {
                val targetUrl = URL(currentUrl)
                connection = (targetUrl.openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    requestMethod = "GET"
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = DOWNLOAD_READ_TIMEOUT_MS
                    setRequestProperty("Accept", "application/octet-stream")
                    setRequestProperty("User-Agent", "HydroTrack-Android")
                    if (apiToken.isNotBlank() && targetUrl.host.equals(originalHost, ignoreCase = true)) {
                        setRequestProperty("Authorization", "Bearer $apiToken")
                    }
                }

                val code = connection.responseCode
                if (code == HttpURLConnection.HTTP_MOVED_PERM ||
                    code == HttpURLConnection.HTTP_MOVED_TEMP ||
                    code == HttpURLConnection.HTTP_SEE_OTHER ||
                    code == HTTP_TEMP_REDIRECT ||
                    code == HTTP_PERM_REDIRECT
                ) {
                    val location = connection.getHeaderField("Location")
                        ?: return@withContext Result.failure(
                            IOException("Redirección inválida al descargar el APK.")
                        )
                    connection.disconnect()
                    connection = null
                    if (redirectsRemaining-- <= 0) {
                        return@withContext Result.failure(
                            IOException("Demasiadas redirecciones al descargar el APK.")
                        )
                    }
                    currentUrl = URL(targetUrl, location).toString()
                    continue
                }

                if (code != HttpURLConnection.HTTP_OK) {
                    return@withContext Result.failure(
                        IOException("No se pudo descargar el APK (HTTP $code).")
                    )
                }
                break
            }

            val contentLength = connection.contentLengthLong.takeIf { it > 0L } ?: expectedSizeBytes
            var downloaded = 0L
            var lastReportedPercent = -1
            var lastReportedAtMs = 0L

            BufferedInputStream(connection.inputStream).use { input ->
                FileOutputStream(partFile).use { output ->
                    val buffer = ByteArray(BUFFER_SIZE_BYTES)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read

                        val percent = if (contentLength > 0L) {
                            ((downloaded * 100L) / contentLength).toInt().coerceIn(0, 100)
                        } else {
                            null
                        }
                        val now = System.currentTimeMillis()
                        if ((percent != null && percent != lastReportedPercent) ||
                            now - lastReportedAtMs >= PROGRESS_THROTTLE_MS
                        ) {
                            lastReportedPercent = percent ?: -1
                            lastReportedAtMs = now
                            onProgress(downloaded, contentLength, percent)
                        }
                    }
                    output.flush()
                }
            }

            if (downloaded <= 0L) {
                partFile.delete()
                return@withContext Result.failure(IOException("El archivo APK descargado está vacío."))
            }

            if (!partFile.renameTo(destinationFile)) {
                partFile.copyTo(destinationFile, overwrite = true)
                partFile.delete()
            }

            onProgress(downloaded, contentLength.coerceAtLeast(downloaded), 100)
            Result.success(destinationFile)
        } catch (e: Exception) {
            if (partFile.exists()) partFile.delete()
            Result.failure(e)
        } finally {
            connection?.disconnect()
        }
    }

    companion object {
        const val GITHUB_OWNER = "Valverde73"
        const val GITHUB_REPO = "hydrotracker"

        /**
         * Opcional: si el repositorio de GitHub es privado, coloca aquí un Personal Access Token
         * con permiso de lectura de releases (contents: read). Déjalo vacío para repositorios públicos.
         */
        const val GITHUB_API_TOKEN = ""

        const val LATEST_RELEASE_URL =
            "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"

        private const val CONNECT_TIMEOUT_MS = 10_000
        private const val READ_TIMEOUT_MS = 15_000
        private const val DOWNLOAD_READ_TIMEOUT_MS = 30_000
        private const val BUFFER_SIZE_BYTES = 8 * 1024
        private const val MAX_REDIRECTS = 5
        private const val PROGRESS_THROTTLE_MS = 120L
        private const val HTTP_TEMP_REDIRECT = 307
        private const val HTTP_PERM_REDIRECT = 308
    }
}
