package com.kohinoor.cypher

import android.app.Activity
import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import android.util.Log
import android.app.AlertDialog
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * Checks GitHub Releases for signed Android updates.
 * Android always remains in control of the final package-install confirmation.
 */
class AppUpdater(private val activity: Activity) {
    companion object {
        private const val TAG = "KCypherUpdater"
        private const val PREFS = "kcypher_updates"
        private const val KEY_DOWNLOAD_ID = "download_id"
        private const val RELEASE_API =
            "https://api.github.com/repos/kohinoorprime/KOHINOOR-CYPHER-ANDROID-/releases/latest"
        private const val APK_NAME = "app-release.apk"
        private const val UPDATE_NAME = "update.json"
    }

    private val prefs = activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val downloadManager =
        activity.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
    private var receiverRegistered = false

    private val downloadReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != DownloadManager.ACTION_DOWNLOAD_COMPLETE) return
            val completedId = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L)
            if (completedId == prefs.getLong(KEY_DOWNLOAD_ID, -2L)) {
                handleCompletedDownload(completedId)
            }
        }
    }

    fun start() {
        registerReceiver()
        checkForUpdate()
        installDownloadedUpdateIfReady()
    }

    fun onResume() {
        installDownloadedUpdateIfReady()
    }

    fun destroy() {
        if (receiverRegistered) {
            try {
                activity.unregisterReceiver(downloadReceiver)
            } catch (_: IllegalArgumentException) {
                // Receiver was already unregistered by the Android lifecycle.
            }
            receiverRegistered = false
        }
    }

    private fun registerReceiver() {
        if (receiverRegistered) return
        val filter = IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE)
        if (Build.VERSION.SDK_INT >= 33) {
            activity.registerReceiver(downloadReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            activity.registerReceiver(downloadReceiver, filter)
        }
        receiverRegistered = true
    }

    private fun checkForUpdate() {
        Thread {
            try {
                val release = getJson(RELEASE_API)
                val assets = release.getJSONArray("assets")
                var updateUrl: String? = null
                var apkUrl: String? = null

                for (index in 0 until assets.length()) {
                    val asset = assets.getJSONObject(index)
                    when (asset.optString("name")) {
                        UPDATE_NAME -> updateUrl = asset.optString("browser_download_url")
                        APK_NAME -> apkUrl = asset.optString("browser_download_url")
                    }
                }

                if (updateUrl.isNullOrBlank() || apkUrl.isNullOrBlank()) return@Thread

                val update = getJson(updateUrl)
                val latestCode = update.optLong("versionCode", 0L)
                val currentCode = if (Build.VERSION.SDK_INT >= 28) {
                    activity.packageManager.getPackageInfo(activity.packageName, 0).longVersionCode
                } else {
                    @Suppress("DEPRECATION")
                    activity.packageManager.getPackageInfo(activity.packageName, 0).versionCode.toLong()
                }

                if (latestCode <= currentCode) return@Thread
                if (prefs.getLong("last_queued_version", 0L) >= latestCode) return@Thread

                val expectedSha256 = update.optString("sha256")
                if (expectedSha256.length != 64) return@Thread

                val request = DownloadManager.Request(Uri.parse(apkUrl))
                    .setTitle("KOHINOOR CYPHER update")
                    .setDescription("Downloading version ${update.optString("versionName")}")
                    .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    .setAllowedOverRoaming(false)
                    .setDestinationInExternalFilesDir(
                        activity,
                        Environment.DIRECTORY_DOWNLOADS,
                        APK_NAME
                    )

                val id = downloadManager.enqueue(request)
                prefs.edit()
                    .putLong(KEY_DOWNLOAD_ID, id)
                    .putLong("last_queued_version", latestCode)
                    .putString("expected_sha256", expectedSha256.lowercase())
                    .apply()
            } catch (error: Exception) {
                Log.w(TAG, "Update check did not complete", error)
            }
        }.start()
    }

    private fun getJson(address: String): JSONObject {
        val connection = (URL(address).openConnection() as HttpURLConnection).apply {
            connectTimeout = 12000
            readTimeout = 12000
            requestMethod = "GET"
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
            setRequestProperty("User-Agent", "KOHINOOR-CYPHER-Android")
        }
        return try {
            connection.inputStream.bufferedReader().use { JSONObject(it.readText()) }
        } finally {
            connection.disconnect()
        }
    }

    private fun handleCompletedDownload(id: Long) {
        val query = DownloadManager.Query().setFilterById(id)
        downloadManager.query(query)?.use { cursor ->
            if (!cursor.moveToFirst()) return
            val status = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
            if (status != DownloadManager.STATUS_SUCCESSFUL) {
                prefs.edit().remove(KEY_DOWNLOAD_ID).remove("last_queued_version").remove("expected_sha256").apply()
                return
            }
        }
        installDownloadedUpdateIfReady()
    }

    private fun installDownloadedUpdateIfReady() {
        val id = prefs.getLong(KEY_DOWNLOAD_ID, -1L)
        if (id < 0L) return

        val query = DownloadManager.Query().setFilterById(id)
        downloadManager.query(query)?.use { cursor ->
            if (!cursor.moveToFirst()) return
            val status = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
            if (status != DownloadManager.STATUS_SUCCESSFUL) return
        } ?: return

        val apkUri = downloadManager.getUriForDownloadedFile(id) ?: return
        val expected = prefs.getString("expected_sha256", null) ?: return

        Thread {
            try {
                val actual = activity.contentResolver.openInputStream(apkUri)?.use { input ->
                    val digest = MessageDigest.getInstance("SHA-256")
                    val buffer = ByteArray(8192)
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        digest.update(buffer, 0, count)
                    }
                    digest.digest().joinToString("") { "%02x".format(it) }
                } ?: return@Thread

                if (!actual.equals(expected, ignoreCase = true)) {
                    prefs.edit().remove(KEY_DOWNLOAD_ID).remove("last_queued_version").remove("expected_sha256").apply()
                    Log.e(TAG, "Downloaded APK checksum did not match release metadata")
                    return@Thread
                }

                activity.runOnUiThread {
                    if (Build.VERSION.SDK_INT >= 26 &&
                        !activity.packageManager.canRequestPackageInstalls()
                    ) {
                        AlertDialog.Builder(activity)
                            .setTitle("Allow app updates")
                            .setMessage("Android needs permission to install KOHINOOR CYPHER updates downloaded from GitHub.")
                            .setNegativeButton("Later", null)
                            .setPositiveButton("Continue") { _, _ ->
                                activity.startActivity(
                                    Intent(
                                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                        Uri.parse("package:${activity.packageName}")
                                    )
                                )
                            }
                            .show()
                        return@runOnUiThread
                    }

                    val installIntent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(apkUri, "application/vnd.android.package-archive")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    try {
                        activity.startActivity(installIntent)
                        prefs.edit().remove(KEY_DOWNLOAD_ID).remove("expected_sha256").apply()
                    } catch (error: Exception) {
                        Log.e(TAG, "Could not open Android package installer", error)
                    }
                }
            } catch (error: Exception) {
                Log.e(TAG, "Could not verify downloaded update", error)
            }
        }.start()
    }
}
