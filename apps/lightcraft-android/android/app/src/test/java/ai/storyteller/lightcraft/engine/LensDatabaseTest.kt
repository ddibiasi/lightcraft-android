package ai.storyteller.lightcraft.engine

import java.io.File
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LensDatabaseTest {
    private val root: File = Files.createTempDirectory("lensdb").toFile()
    private val dir = File(root, "lensfun")

    private fun zip(name: String, vararg entries: String): File = File(root, name).also { file ->
        ZipOutputStream(file.outputStream()).use { zip ->
            for (entry in entries) {
                zip.putNextEntry(ZipEntry(entry))
                zip.write("<lensdatabase/>".toByteArray())
                zip.closeEntry()
            }
        }
    }

    @Test
    fun `a repository zip gives its db folder's files and nothing else`() {
        val source = zip("lensfun.zip", "lensfun-master/data/db/slr-canon.xml", "lensfun-master/data/db/mil-sony.xml", "lensfun-master/docs/manual.xml", "lensfun-master/README.md", "../../evil/db/x.xml")
        assertEquals(3, LensDatabase.install(listOf(source), dir, "SOURCE.txt"))
        assertEquals(setOf("slr-canon.xml", "mil-sony.xml", "x.xml", "SOURCE.txt"), dir.list()!!.toSet())
        // the entry that climbs out of the folder landed inside it, under its own name
        assertFalse(File(root.parentFile, "evil").exists())
    }

    @Test
    fun `an import replaces the database whole and a useless one leaves it alone`() {
        val one = File(root, "one.xml").apply { writeText("<lensdatabase/>") }
        assertEquals(1, LensDatabase.install(listOf(one), dir, "SOURCE.txt"))
        assertEquals(0, LensDatabase.install(listOf(zip("photos.zip", "a.jpg"), File(root, "notes.txt").apply { writeText("x") }), dir, "SOURCE.txt"))
        assertTrue(File(dir, "one.xml").exists())
        assertEquals(1, LensDatabase.install(listOf(zip("new.zip", "two.xml")), dir, "SOURCE.txt"))
        assertEquals(setOf("two.xml", "SOURCE.txt"), dir.list()!!.toSet())
    }
}
