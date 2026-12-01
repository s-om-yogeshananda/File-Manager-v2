package com.filemanagerpro.app.data

import android.os.StatFs
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

object ZipUtil {
    data class Result(val count: Int, val error: String?)

    /** Extracts a ZIP into [dest]. Entries that would escape the folder (zip-slip) are skipped. */
    fun extract(zip: File, dest: File, onProgress: (Int) -> Unit): Result = try {
        ZipFile(zip).use { zf ->
            val entries = zf.entries().toList()
            val need = entries.sumOf { if (it.size > 0) it.size else 0L }
            val spaceDir = zip.parentFile ?: dest
            val free = StatFs(spaceDir.path).availableBytes
            if (need > free) {
                return@use Result(0, "Not enough free space (needs about ${need / 1048576} MB)")
            }
            dest.mkdirs()
            val destCanon = dest.canonicalPath
            var n = 0
            for (e in entries) {
                val target = File(dest, e.name)
                if (!target.canonicalPath.startsWith(destCanon + File.separator)) continue
                if (e.isDirectory) {
                    target.mkdirs()
                } else {
                    target.parentFile?.mkdirs()
                    zf.getInputStream(e).use { ins -> target.outputStream().use { ins.copyTo(it) } }
                    if (e.time > 0) target.setLastModified(e.time)
                }
                onProgress(++n)
            }
            Result(n, null)
        }
    } catch (e: Exception) {
        Result(0, e.message ?: "Could not read this ZIP file")
    }

    /** Compresses files and folders (recursively) into [out]. */
    fun compress(sources: List<File>, out: File, onProgress: (Int) -> Unit): Result = try {
        var n = 0
        val outCanon = out.canonicalPath
        ZipOutputStream(BufferedOutputStream(FileOutputStream(out))).use { zos ->
            fun add(f: File, name: String) {
                if (f.canonicalPath == outCanon) return
                if (f.isDirectory) {
                    val kids = f.listFiles() ?: emptyArray()
                    if (kids.isEmpty()) {
                        zos.putNextEntry(ZipEntry("$name/"))
                        zos.closeEntry()
                    }
                    kids.forEach { add(it, "$name/${it.name}") }
                } else {
                    val ze = ZipEntry(name)
                    ze.time = f.lastModified()
                    zos.putNextEntry(ze)
                    f.inputStream().use { it.copyTo(zos) }
                    zos.closeEntry()
                    onProgress(++n)
                }
            }
            sources.forEach { add(it, it.name) }
        }
        Result(n, null)
    } catch (e: Exception) {
        out.delete()
        Result(0, e.message ?: "Could not create the ZIP file")
    }
}
