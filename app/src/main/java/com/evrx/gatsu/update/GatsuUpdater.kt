package com.evrx.gatsu.update

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import com.evrx.gatsu.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

data class GatsuUpdate(
    val versionName: String,
    val versionCode: Int,
    val downloadUrl: String,
    val releaseUrl: String
)

object GatsuUpdater {
    private const val RELEASES_URL =
        "https://api.github.com/repos/EvR-X/Gatsu-Android/releases/latest"

    private fun isNewer(candidate: String, current: String): Boolean {
        val candidateParts = candidate.split(".", "-").mapNotNull { it.toIntOrNull() }
        val currentParts = current.split(".", "-").mapNotNull { it.toIntOrNull() }
        val size = maxOf(candidateParts.size, currentParts.size)
        for (index in 0 until size) {
            val candidatePart = candidateParts.getOrElse(index) { 0 }
            val currentPart = currentParts.getOrElse(index) { 0 }
            if (candidatePart != currentPart) return candidatePart > currentPart
        }
        return false
    }

    suspend fun check(context: Context): GatsuUpdate? = withContext(Dispatchers.IO) {
        val connection = (URL(RELEASES_URL).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "Gatsu-Android")
            connectTimeout = 15_000
            readTimeout = 15_000
        }
        try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) return@withContext null
            val release = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            val tag = release.optString("tag_name").removePrefix("v")
            val currentName = BuildConfig.VERSION_NAME
            if (!isNewer(tag, currentName)) return@withContext null

            val asset = release.optJSONArray("assets")?.let { assets ->
                (0 until assets.length())
                    .map { assets.getJSONObject(it) }
                    .firstOrNull {
                    it.optString("name").endsWith(".apk")
                    }
            } ?: return@withContext null

            GatsuUpdate(
                versionName = tag,
                versionCode = context.packageManager.getPackageInfo(context.packageName, 0).versionCode,
                downloadUrl = asset.optString("browser_download_url"),
                releaseUrl = release.optString("html_url")
            )
        } catch (_: Exception) {
            null
        } finally {
            connection.disconnect()
        }
    }

    suspend fun download(context: Context, update: GatsuUpdate): File? =
        withContext(Dispatchers.IO) {
            val connection = (URL(update.downloadUrl).openConnection() as HttpURLConnection).apply {
                setRequestProperty("Accept", "application/octet-stream")
                setRequestProperty("User-Agent", "Gatsu-Android")
                connectTimeout = 15_000
                readTimeout = 30_000
            }
            try {
                if (connection.responseCode != HttpURLConnection.HTTP_OK) return@withContext null
                val file = File(context.cacheDir, "gatsu-${update.versionName}.apk")
                file.outputStream().use { output ->
                    connection.inputStream.use { input -> input.copyTo(output) }
                }
                if (!verifyCertificate(context, file)) {
                    file.delete()
                    null
                } else {
                    file
                }
            } catch (_: Exception) {
                null
            } finally {
                connection.disconnect()
            }
        }

    fun install(activity: Activity, file: File): Boolean {
        val uri: Uri = FileProvider.getUriForFile(
            activity,
            "${activity.packageName}.fileprovider",
            file
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !activity.packageManager.canRequestPackageInstalls()
        ) {
            val intent = Intent(
                android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${activity.packageName}")
            )
            activity.startActivity(intent)
            return false
        }
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            activity.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun verifyCertificate(context: Context, apk: File): Boolean {
        val expected = BuildConfig.GATSU_CERT_SHA256
            .replace(":", "")
            .uppercase()
        if (expected.isBlank()) return true
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            @Suppress("DEPRECATION")
            PackageManager.GET_SIGNATURES
        }
        val packageInfo = context.packageManager.getPackageArchiveInfo(apk.absolutePath, flags)
            ?: return false
        val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            packageInfo.signingInfo?.apkContentsSigners.orEmpty()
        } else {
            @Suppress("DEPRECATION")
            packageInfo.signatures.orEmpty()
        }
        return signatures.any { signature ->
            val digest = MessageDigest.getInstance("SHA-256")
                .digest(signature.toByteArray())
                .joinToString("") { "%02X".format(it.toInt() and 0xff) }
            digest == expected
        }
    }
}
