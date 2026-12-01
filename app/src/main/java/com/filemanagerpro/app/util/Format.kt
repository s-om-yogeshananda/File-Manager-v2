package com.filemanagerpro.app.util

import android.content.Context
import android.os.Environment
import android.text.format.Formatter

fun formatBytes(ctx: Context, bytes: Long): String = Formatter.formatFileSize(ctx, bytes)

/** Path relative to internal storage, for compact display. */
@Suppress("DEPRECATION")
fun shortPath(p: String): String = p.removePrefix(Environment.getExternalStorageDirectory().path).ifEmpty { "/" }
