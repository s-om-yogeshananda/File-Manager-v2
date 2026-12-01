package com.filemanagerpro.app.util

import android.Manifest
import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Process
import android.os.StatFs
import android.provider.Settings
import androidx.core.content.ContextCompat

data class StorageInfo(val total: Long, val used: Long, val free: Long) {
    val usedFraction: Float get() = if (total > 0) (used.toFloat() / total).coerceIn(0f, 1f) else 0f
}

object Access {

    /** True when the app can read/write shared storage (All files access on Android 11+). */
    fun hasStorage(ctx: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.READ_EXTERNAL_STORAGE) ==
                PackageManager.PERMISSION_GRANTED
        }

    /** True when the user enabled Usage access for this app (needed for per-app storage stats). */
    @Suppress("DEPRECATION")
    fun hasUsage(ctx: Context): Boolean {
        val ops = ctx.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), ctx.packageName)
        } else {
            ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), ctx.packageName)
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    @Suppress("DEPRECATION")
    fun readRoot(): java.io.File = Environment.getExternalStorageDirectory()

    /** Real internal-storage numbers from the file system. */
    @Suppress("DEPRECATION")
    fun readStorage(): StorageInfo = try {
        val s = StatFs(Environment.getExternalStorageDirectory().path)
        val total = s.totalBytes
        val free = s.availableBytes
        StorageInfo(total, total - free, free)
    } catch (e: Exception) {
        StorageInfo(0, 0, 0)
    }

    fun openAllFilesAccess(ctx: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val appIntent = Intent(
                Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                Uri.parse("package:${ctx.packageName}")
            )
            if (!safeStart(ctx, appIntent)) {
                safeStart(ctx, Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
            }
        }
    }

    fun openUsageAccess(ctx: Context) {
        safeStart(ctx, Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
    }

    fun safeStart(ctx: Context, intent: Intent): Boolean = try {
        ctx.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (e: Exception) {
        false
    }
}
