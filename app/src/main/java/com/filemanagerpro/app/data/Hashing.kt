package com.filemanagerpro.app.data

import java.io.File
import java.io.RandomAccessFile
import java.security.MessageDigest

object Hashing {
    private fun hex(b: ByteArray) = b.joinToString("") { "%02x".format(it) }

    /** Cheap fingerprint: MD5 of the first and last 64 KB. Used to pre-filter duplicates. */
    fun quick(f: File): String? = try {
        RandomAccessFile(f, "r").use { raf ->
            val md = MessageDigest.getInstance("MD5")
            val buf = ByteArray(65536)
            var n = raf.read(buf)
            if (n > 0) md.update(buf, 0, n)
            if (raf.length() > 131072) {
                raf.seek(raf.length() - 65536)
                n = raf.read(buf)
                if (n > 0) md.update(buf, 0, n)
            }
            hex(md.digest())
        }
    } catch (e: Exception) {
        null
    }

    /** Full-file digest ("MD5" or "SHA-256"). */
    fun digest(f: File, algo: String): String? = try {
        val md = MessageDigest.getInstance(algo)
        f.inputStream().use { ins ->
            val buf = ByteArray(1 shl 20)
            while (true) {
                val n = ins.read(buf)
                if (n < 0) break
                md.update(buf, 0, n)
            }
        }
        hex(md.digest())
    } catch (e: Exception) {
        null
    }

    /** MD5 and SHA-256 in a single read of the file. */
    fun both(f: File, onProgress: (Float) -> Unit): Pair<String, String>? = try {
        val md5 = MessageDigest.getInstance("MD5")
        val sha = MessageDigest.getInstance("SHA-256")
        val total = f.length().coerceAtLeast(1L)
        var read = 0L
        f.inputStream().use { ins ->
            val buf = ByteArray(1 shl 20)
            while (true) {
                val n = ins.read(buf)
                if (n < 0) break
                md5.update(buf, 0, n)
                sha.update(buf, 0, n)
                read += n
                onProgress(read.toFloat() / total)
            }
        }
        hex(md5.digest()) to hex(sha.digest())
    } catch (e: Exception) {
        null
    }
}
