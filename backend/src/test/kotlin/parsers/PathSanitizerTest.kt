package parsers

import de.mickkc.vibin.utils.PathUtils
import org.junit.jupiter.api.assertDoesNotThrow
import org.junit.jupiter.api.assertThrows
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

class PathSanitizerTest {

    @Test
    fun testPathSanitizer_validInput() {
        assertEquals("example file name.flac", PathUtils.sanitizePath("example file name.flac"))
    }

    @Test
    fun testPathSanitizer_mixedSeparators() {
        val sep = File.separator
        val expected = "path${sep}to${sep}example${sep}files${sep}file.mp3"
        assertEquals(expected, PathUtils.sanitizePath("path\\to/example\\files/file.mp3"))
    }

    @Test
    fun testPathSanitizer_nonLatinChars() {
        assertEquals("音楽.mp3", PathUtils.sanitizePath("音楽.mp3"))
    }

    @Test
    fun testPathSanitizer_nonPrintableChars() {
        assertEquals("_ _ _ _ A.mp3", PathUtils.sanitizePath("\u0000 \u0007 \u000F \u0018 \u0041.mp3"))
    }

    @Test
    fun testPathSanitizer_illegalFileNames() {
        val sep = File.separator
        val expected = "_COM1${sep}_COM2${sep}_NUL.flac"
        assertEquals(expected, PathUtils.sanitizePath("COM1/COM2/NUL.flac"))
    }

    @Test
    fun testDirectoryTraversal_valid() {
        assertDoesNotThrow {
            PathUtils.getTrackFileFromPath("example")
        }
    }

    @Test
    fun testDirectoryTraversal_traversal() {
        assertThrows<SecurityException> {
            PathUtils.getTrackFileFromPath("../example")
        }
    }
}