package troubleshooting

import de.mickkc.vibin.config.EnvUtil
import de.mickkc.vibin.troubleshooting.CheckResultMessageType
import de.mickkc.vibin.troubleshooting.CheckResultState
import de.mickkc.vibin.troubleshooting.impl.TrackDirectoryChecker
import kotlinx.coroutines.runBlocking
import java.nio.file.attribute.PosixFilePermissions
import kotlin.io.path.absolutePathString
import kotlin.io.path.createTempDirectory
import kotlin.io.path.createTempFile
import kotlin.test.Test
import kotlin.test.assertEquals

class TrackDirectoryCheckerTest {

    @Test
    fun testTrackDirectoryChecker_DoesNotExist() = runBlocking {
        EnvUtil.addOverride(EnvUtil.MUSIC_DIR, "/does/not/exist")

        val result = TrackDirectoryChecker.check()

        assertEquals(CheckResultState.Error, result.state)
        assertEquals(CheckResultMessageType.DoesNotExist, result.type)
        assertEquals("/does/not/exist", result.args.single())
    }

    @Test
    fun testTrackDirectoryChecker_NotReadable() = runBlocking {
        val dir = createTempDirectory("tracks", PosixFilePermissions.asFileAttribute(
            PosixFilePermissions.fromString("---------")
        ))

        EnvUtil.addOverride(EnvUtil.MUSIC_DIR, dir.absolutePathString())

        val result = TrackDirectoryChecker.check()

        assertEquals(CheckResultState.Error, result.state)
        assertEquals(CheckResultMessageType.NotReadable, result.type)
        assertEquals(dir.absolutePathString(), result.args.single())
    }

    @Test
    fun testTrackDirectoryChecker_NotWritable() = runBlocking {
        val dir = createTempDirectory("tracks", PosixFilePermissions.asFileAttribute(
            PosixFilePermissions.fromString("r--r--r--")
        ))

        EnvUtil.addOverride(EnvUtil.MUSIC_DIR, dir.absolutePathString())

        val result = TrackDirectoryChecker.check()

        assertEquals(CheckResultState.Warning, result.state)
        assertEquals(CheckResultMessageType.NotWritableUploads, result.type)
        assertEquals(dir.absolutePathString(), result.args.single())
    }

    @Test
    fun testTrackDirectoryChecker_IsFile() = runBlocking {
        val dir = createTempFile("tracks")

        EnvUtil.addOverride(EnvUtil.MUSIC_DIR, dir.absolutePathString())

        val result = TrackDirectoryChecker.check()

        assertEquals(CheckResultState.Error, result.state)
        assertEquals(CheckResultMessageType.IsFileNotDir, result.type)
        assertEquals(dir.absolutePathString(), result.args.single())
    }

    @Test
    fun testTrackDirectoryChecker_Valid() = runBlocking {
        val dir = createTempDirectory("tracks")

        EnvUtil.addOverride(EnvUtil.MUSIC_DIR, dir.absolutePathString())

        val result = TrackDirectoryChecker.check()

        assertEquals(CheckResultState.Success, result.state)
        assertEquals(CheckResultMessageType.ReadableAndWritable, result.type)
        assertEquals(dir.absolutePathString(), result.args.single())
    }
}