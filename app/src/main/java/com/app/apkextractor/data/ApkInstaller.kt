package com.app.apkextractor.data

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.FilterInputStream
import java.io.InputStream
import java.util.zip.ZipInputStream

private class CountingInputStream(
    input: InputStream,
    private val onBytes: (Long) -> Unit
) : FilterInputStream(input) {
    private var total = 0L
    override fun read(): Int = super.read().also { if (it != -1) onBytes(++total) }
    override fun read(b: ByteArray, off: Int, len: Int): Int =
        super.read(b, off, len).also { if (it > 0) { total += it; onBytes(total) } }
}

class ApkInstaller(context: Context) {

    private val appContext = context.applicationContext
    private val state = InstallStateHolder.state

    fun ensureInstallPermission(): Boolean {
        if (appContext.packageManager.canRequestPackageInstalls()) return true
        state.value = InstallState.Failed(
            "Allow \"Install unknown apps\" for this app in the settings screen that just opened, then tap Install again."
        )
        appContext.startActivity(
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${appContext.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        return false
    }

    suspend fun install(fileUri: Uri, fileName: String): Result<Unit> = withContext(Dispatchers.IO) {
        val installer = appContext.packageManager.packageInstaller
        var sessionId = -1
        try {
            state.value = InstallState.Preparing(fileName, 0)

            val totalBytes = (DocumentFile.fromSingleUri(appContext, fileUri)?.length() ?: 0L).coerceAtLeast(1L)

            var lastPercent = -1
            val onProgress: (Int) -> Unit = { percent ->
                if (percent != lastPercent) {          // only emit when it changes
                    lastPercent = percent
                    state.value = InstallState.Preparing(fileName, percent)
                }
            }

            sessionId = installer.createSession(
                PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
            )

            installer.openSession(sessionId).use { session ->
                val isBundle = fileName.endsWith(".apks", true) || fileName.endsWith(".zip", true)
                if (isBundle) writeBundle(session, fileUri, totalBytes, onProgress)
                else writeSingle(session, fileUri, totalBytes, onProgress)

                val intent = Intent(appContext, InstallResultReceiver::class.java)
                    .setPackage(appContext.packageName)
                    .putExtra("fileName", fileName)
                val flags = PendingIntent.FLAG_UPDATE_CURRENT or
                        (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0)
                val pending = PendingIntent.getBroadcast(appContext, sessionId, intent, flags)

                state.value = InstallState.AwaitingConfirm
                session.commit(pending.intentSender)
            }
            Result.success(Unit)
        } catch (e: Exception) {
            if (sessionId != -1) runCatching { installer.abandonSession(sessionId) }
            state.value = InstallState.Failed(e.localizedMessage ?: "Unknown error")
            Result.failure(e)
        }
    }

    private fun writeSingle(session: PackageInstaller.Session, uri: Uri, total: Long, onProgress: (Int) -> Unit) {
        val raw = appContext.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("Cannot open APK file")
        CountingInputStream(raw) { onProgress(((it * 100) / total).toInt().coerceIn(0, 100)) }.use { input ->
            session.openWrite("base.apk", 0, -1).use { out ->
                input.copyTo(out)
                session.fsync(out)
            }
        }
    }

    private fun writeBundle(session: PackageInstaller.Session, uri: Uri, total: Long, onProgress: (Int) -> Unit) {
        val raw = appContext.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("Cannot open bundle file")
        val counting = CountingInputStream(raw.buffered()) {
            onProgress(((it * 100) / total).toInt().coerceIn(0, 100))
        }
        ZipInputStream(counting).use { zip ->
            var count = 0
            var entry = zip.nextEntry
            while (entry != null) {
                if (!entry.isDirectory && entry.name.endsWith(".apk", true)) {
                    session.openWrite(entry.name.substringAfterLast('/'), 0, -1).use { out ->
                        zip.copyTo(out)
                        session.fsync(out)
                    }
                    count++
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
            if (count == 0) throw IllegalStateException("No APK files found inside the bundle")
        }
        onProgress(100)
    }
}

class InstallResultReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val state = InstallStateHolder.state
        val fileName = intent.getStringExtra("fileName") ?: ""
        val detail = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)

        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, -1)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirm: Intent? = if (Build.VERSION.SDK_INT >= 33)
                    intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                else @Suppress("DEPRECATION") intent.getParcelableExtra(Intent.EXTRA_INTENT)
                confirm?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                confirm?.let { context.startActivity(it) }
            }
            PackageInstaller.STATUS_SUCCESS -> state.value = InstallState.Success(fileName)
            PackageInstaller.STATUS_FAILURE_ABORTED -> state.value = InstallState.Idle // user cancelled, just close
            PackageInstaller.STATUS_FAILURE_CONFLICT ->
                state.value = InstallState.Failed("Conflicts with the installed app (different signature). Uninstall the existing app first.")
            PackageInstaller.STATUS_FAILURE_INCOMPATIBLE ->
                state.value = InstallState.Failed("This app is not compatible with your device.")
            PackageInstaller.STATUS_FAILURE_STORAGE ->
                state.value = InstallState.Failed("Not enough storage to install.")
            PackageInstaller.STATUS_FAILURE_INVALID ->
                state.value = InstallState.Failed("Invalid or corrupted APK.")
            PackageInstaller.STATUS_FAILURE_BLOCKED ->
                state.value = InstallState.Failed("Blocked by the system or Play Protect.")
            else -> state.value = InstallState.Failed(detail ?: "Install failed.")
        }
    }
}