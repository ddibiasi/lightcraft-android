package ai.storyteller.lightcraft.engine

import java.io.File
import java.io.InputStream
import java.util.zip.ZipInputStream

/**
 * The lens database: lensfun's XML files (CC BY-SA 3.0). LightCraft never ships them, and the app
 * has no network, so the user downloads them (as a ZIP) and imports the file.
 */
object LensDatabase {
    /** Largest file taken (lensfun's biggest is under 1 MB) and most files, as the engine reads them. */
    private const val MAX_FILE = 16L shl 20
    private const val MAX_FILES = 2000

    /**
     * Replace the database in [dir] with the XML files of [sources]: XML files, and ZIPs holding
     * them at their top or in a `db` folder (lensfun's `data/db`). The folder is built beside
     * [dir] and takes its place whole, [marker] written last, so the engine never reads half of
     * one. Returns how many files it has; 0 (nothing usable) leaves the database as it was.
     */
    fun install(sources: List<File>, dir: File, marker: String): Int {
        val next = File(dir.parentFile, "${dir.name}.import")
        next.deleteRecursively()
        next.mkdirs()
        var count = 0
        fun add(name: String, data: InputStream) {
            if (count >= MAX_FILES) return
            val file = File(next, File(name).name)
            val whole = file.outputStream().use { out -> copyUpTo(data, out, MAX_FILE) }
            if (whole) count++ else file.delete()
        }
        for (source in sources) {
            if (source.extension.equals("xml", ignoreCase = true)) {
                source.inputStream().use { add(source.name, it) }
            } else {
                runCatching {
                    ZipInputStream(source.inputStream().buffered()).use { zip ->
                        generateSequence { zip.nextEntry }.filter { !it.isDirectory && isDatabaseFile(it.name) }.forEach { add(it.name, zip) }
                    }
                }
            }
        }
        if (count == 0) {
            next.deleteRecursively()
            return 0
        }
        File(next, marker).writeText("imported by the user\n")
        dir.deleteRecursively()
        if (!next.renameTo(dir)) error("can't replace ${dir.path}")
        return count
    }

    /** A ZIP entry that is a database file: an `.xml` at the top, or directly in a folder named `db`. */
    internal fun isDatabaseFile(entry: String): Boolean {
        val parts = entry.split('/')
        return parts.last().endsWith(".xml", ignoreCase = true) && (parts.size == 1 || parts[parts.size - 2] == "db")
    }

    /** Copy [input] to [output]; false when it is longer than [max] bytes. */
    private fun copyUpTo(input: InputStream, output: java.io.OutputStream, max: Long): Boolean {
        val buffer = ByteArray(1 shl 16)
        var total = 0L
        while (true) {
            val n = input.read(buffer)
            if (n < 0) return true
            total += n
            if (total > max) return false
            output.write(buffer, 0, n)
        }
    }
}
