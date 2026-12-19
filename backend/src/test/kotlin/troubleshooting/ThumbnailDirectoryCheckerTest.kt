package troubleshooting

import de.mickkc.vibin.config.EnvUtil
import de.mickkc.vibin.troubleshooting.CheckResultMessageType
import de.mickkc.vibin.troubleshooting.CheckResultState
import de.mickkc.vibin.troubleshooting.impl.ThumbnailDirectoryChecker
import kotlinx.coroutines.runBlocking
import java.nio.file.attribute.PosixFilePermissions
import kotlin.io.path.absolutePathString
import kotlin.io.path.createTempDirectory
import kotlin.io.path.createTempFile
import kotlin.test.Test
import kotlin.test.assertEquals

class ThumbnailDirectoryCheckerTest {

    @Test
    fun testThumbnailDirectoryChecker_DoesNotExist() = runBlocking {
        EnvUtil.addOverride(EnvUtil.THUMBNAIL_DIR, "/does/not/exist")

        val result = ThumbnailDirectoryChecker.check()

        assertEquals(CheckResultState.Error, result.state)
        assertEquals(CheckResultMessageType.DoesNotExist, result.type)
        assertEquals("/does/not/exist", result.args.single())
    }

    @Test
    fun testThumbnailDirectoryChecker_NotReadable() = runBlocking {
        val dir = createTempDirectory("thumbnails", PosixFilePermissions.asFileAttribute(
            PosixFilePermissions.fromString("---------")
        ))

        EnvUtil.addOverride(EnvUtil.THUMBNAIL_DIR, dir.absolutePathString())

        val result = ThumbnailDirectoryChecker.check()

        assertEquals(CheckResultState.Error, result.state)
        assertEquals(CheckResultMessageType.NotReadable, result.type)
        assertEquals(dir.absolutePathString(), result.args.single())
    }

    @Test
    fun testThumbnailDirectoryChecker_NotWritable() = runBlocking {
        val dir = createTempDirectory("thumbnails", PosixFilePermissions.asFileAttribute(
            PosixFilePermissions.fromString("r--r--r--")
        ))

        EnvUtil.addOverride(EnvUtil.THUMBNAIL_DIR, dir.absolutePathString())

        val result = ThumbnailDirectoryChecker.check()

        assertEquals(CheckResultState.Error, result.state)
        assertEquals(CheckResultMessageType.NotWritable, result.type)
        assertEquals(dir.absolutePathString(), result.args.single())
    }

    @Test
    fun testThumbnailDirectoryChecker_IsFile() = runBlocking {
        val dir = createTempFile("thumbnails")

        EnvUtil.addOverride(EnvUtil.THUMBNAIL_DIR, dir.absolutePathString())

        val result = ThumbnailDirectoryChecker.check()

        assertEquals(CheckResultState.Error, result.state)
        assertEquals(CheckResultMessageType.IsFileNotDir, result.type)
        assertEquals(dir.absolutePathString(), result.args.single())
    }

    @Test
    fun testThumbnailDirectoryChecker_Valid() = runBlocking {
        val dir = createTempDirectory("thumbnails")

        EnvUtil.addOverride(EnvUtil.THUMBNAIL_DIR, dir.absolutePathString())

        val result = ThumbnailDirectoryChecker.check()

        assertEquals(CheckResultState.Success, result.state)
        assertEquals(CheckResultMessageType.ReadableAndWritable, result.type)
        assertEquals(dir.absolutePathString(), result.args.single())
    }
}