package troubleshooting

import de.mickkc.vibin.config.EnvUtil
import de.mickkc.vibin.troubleshooting.CheckResultMessageType
import de.mickkc.vibin.troubleshooting.CheckResultState
import de.mickkc.vibin.troubleshooting.impl.UploadDirectoryChecker
import kotlinx.coroutines.runBlocking
import java.nio.file.attribute.PosixFilePermissions
import kotlin.io.path.absolutePathString
import kotlin.io.path.createTempDirectory
import kotlin.io.path.createTempFile
import kotlin.test.Test
import kotlin.test.assertEquals

class UploadDirectoryCheckerTest {

    @Test
    fun testUploadDirectoryChecker_DoesNotExist() = runBlocking {
        EnvUtil.addOverride(EnvUtil.UPLOADS_DIR, "/does/not/exist")

        val result = UploadDirectoryChecker.check()

        assertEquals(CheckResultState.Error, result.state)
        assertEquals(CheckResultMessageType.DoesNotExist, result.type)
        assertEquals("/does/not/exist", result.args.single())
    }

    @Test
    fun testUploadDirectoryChecker_NotReadable() = runBlocking {
        val dir = createTempDirectory("uploads", PosixFilePermissions.asFileAttribute(
            PosixFilePermissions.fromString("---------")
        ))

        EnvUtil.addOverride(EnvUtil.UPLOADS_DIR, dir.absolutePathString())

        val result = UploadDirectoryChecker.check()

        assertEquals(CheckResultState.Error, result.state)
        assertEquals(CheckResultMessageType.NotReadable, result.type)
        assertEquals(dir.absolutePathString(), result.args.single())
    }

    @Test
    fun testUploadDirectoryChecker_NotWritable() = runBlocking {
        val dir = createTempDirectory("uploads", PosixFilePermissions.asFileAttribute(
            PosixFilePermissions.fromString("r--r--r--")
        ))

        EnvUtil.addOverride(EnvUtil.UPLOADS_DIR, dir.absolutePathString())

        val result = UploadDirectoryChecker.check()

        assertEquals(CheckResultState.Error, result.state)
        assertEquals(CheckResultMessageType.NotWritable, result.type)
        assertEquals(dir.absolutePathString(), result.args.single())
    }

    @Test
    fun testUploadDirectoryChecker_IsFile() = runBlocking {
        val dir = createTempFile("uploads")

        EnvUtil.addOverride(EnvUtil.UPLOADS_DIR, dir.absolutePathString())

        val result = UploadDirectoryChecker.check()

        assertEquals(CheckResultState.Error, result.state)
        assertEquals(CheckResultMessageType.IsFileNotDir, result.type)
        assertEquals(dir.absolutePathString(), result.args.single())
    }

    @Test
    fun testUploadDirectoryChecker_Valid() = runBlocking {
        val dir = createTempDirectory("uploads")

        EnvUtil.addOverride(EnvUtil.UPLOADS_DIR, dir.absolutePathString())

        val result = UploadDirectoryChecker.check()

        assertEquals(CheckResultState.Success, result.state)
        assertEquals(CheckResultMessageType.ReadableAndWritable, result.type)
        assertEquals(dir.absolutePathString(), result.args.single())
    }
}