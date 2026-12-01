package com.filemanagerpro.app.data

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/**
 * Recycle Bin: files deleted inside this app are moved to an app-managed folder and recorded in Room
 * with their original location. Files deleted by other apps are never part of it.
 */
class TrashRepository(private val ctx: Context) {
    private val dao = AppDatabase.get(ctx).trashDao()
    val entries: Flow<List<TrashEntry>> = dao.observeAll()

    private val trashDir: File
        get() = (ctx.getExternalFilesDir("trash") ?: File(ctx.filesDir, "trash")).also { it.mkdirs() }

    suspend fun moveToTrash(files: List<File>): Pair<Int, Int> = withContext(Dispatchers.IO) {
        var ok = 0
        var fail = 0
        for (f in files) {
            try {
                if (!f.exists()) { fail++; continue }
                val stored = UUID.randomUUID().toString()
                val target = File(trashDir, stored)
                val isDir = f.isDirectory
                val size = if (isDir) f.walkTopDown().filter { it.isFile }.sumOf { it.length() } else f.length()
                val old = FileOps.mediaPaths(listOf(f))
                if (FileOps.move(f, target)) {
                    dao.insert(
                        TrashEntry(
                            storedName = stored, originalPath = f.path, originalName = f.name,
                            deletedAt = System.currentTimeMillis(), size = size, isDir = isDir
                        )
                    )
                    FileOps.rescan(ctx, old)
                    ok++
                } else {
                    target.deleteRecursively()
                    fail++
                }
            } catch (e: Exception) {
                fail++
            }
        }
        ok to fail
    }

    suspend fun restore(e: TrashEntry): String = withContext(Dispatchers.IO) {
        val src = File(trashDir, e.storedName)
        if (!src.exists()) {
            dao.delete(e)
            return@withContext "File is missing from the bin"
        }
        val orig = File(e.originalPath)
        val parent = orig.parentFile ?: return@withContext "Original folder is unavailable"
        if (!parent.exists() && !parent.mkdirs()) return@withContext "Original folder can't be recreated"
        val target = FileOps.uniqueTarget(parent, orig.name)
        if (FileOps.move(src, target)) {
            dao.delete(e)
            FileOps.rescan(ctx, FileOps.mediaPaths(listOf(target)))
            if (target.name != orig.name) "Restored as \"${target.name}\"" else "Restored to ${parent.path}"
        } else {
            "Could not restore (access denied?)"
        }
    }

    suspend fun deleteForever(e: TrashEntry) = withContext(Dispatchers.IO) {
        File(trashDir, e.storedName).deleteRecursively()
        dao.delete(e)
    }

    suspend fun emptyAll() = withContext(Dispatchers.IO) {
        trashDir.listFiles()?.forEach { it.deleteRecursively() }
        dao.deleteAll()
    }

    suspend fun purgeOlderThan(days: Int) = withContext(Dispatchers.IO) {
        val before = System.currentTimeMillis() - days * 24L * 60 * 60 * 1000
        dao.olderThan(before).forEach { deleteForever(it) }
    }
}

class TrashCleanupWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val days = SettingsRepository(applicationContext).settings.first().trashRetentionDays
        if (days > 0) TrashRepository(applicationContext).purgeOlderThan(days)
        return Result.success()
    }
}
