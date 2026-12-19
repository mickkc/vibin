package troubleshooting

import de.mickkc.vibin.config.EnvUtil
import de.mickkc.vibin.troubleshooting.CheckResultMessageType
import de.mickkc.vibin.troubleshooting.CheckResultState
import de.mickkc.vibin.troubleshooting.impl.ChromeDriverChecker
import kotlinx.coroutines.runBlocking
import java.nio.file.attribute.PosixFilePermissions
import kotlin.io.path.absolutePathString
import kotlin.io.path.createTempDirectory
import kotlin.io.path.createTempFile
import kotlin.test.Test
import kotlin.test.assertEquals

class ChromeDriverCheckerTest {

    @Test
    fun testChromeDriverChecker_DoesNotExist() = runBlocking {
        EnvUtil.addOverride(EnvUtil.CHROME_BINARY_PATH, "/does/not/exist")

        val result = ChromeDriverChecker.check()

        assertEquals(CheckResultState.Warning, result.state)
        assertEquals(CheckResultMessageType.ProgramNotAvailable, result.type)
        assertEquals("Chrome driver", result.args[0])
        assertEquals("N/A", result.args[1])
    }

    @Test
    fun testChromeDriverChecker_NotExecutable() = runBlocking {
        val file = createTempFile("chrome-driver", "bin", PosixFilePermissions.asFileAttribute(
            PosixFilePermissions.fromString("---------")
        ))

        EnvUtil.addOverride(EnvUtil.CHROME_BINARY_PATH, file.absolutePathString())

        val result = ChromeDriverChecker.check()

        assertEquals(CheckResultState.Warning, result.state)
        assertEquals(CheckResultMessageType.ProgramNotAvailable, result.type)
        assertEquals("Chrome driver", result.args[0])
        assertEquals("N/A", result.args[1])
    }

    @Test
    fun testChromeDriverChecker_IsDir() = runBlocking {
        val dir = createTempDirectory("chrome-driver")

        EnvUtil.addOverride(EnvUtil.CHROME_BINARY_PATH, dir.absolutePathString())

        val result = ChromeDriverChecker.check()

        assertEquals(CheckResultState.Warning, result.state)
        assertEquals(CheckResultMessageType.ProgramNotAvailable, result.type)
        assertEquals("Chrome driver", result.args[0])
        assertEquals("N/A", result.args[1])
    }

    @Test
    fun testChromeDriverChecker_Valid() = runBlocking {
        val file = createTempFile("chrome-driver", "bin", PosixFilePermissions.asFileAttribute(
            PosixFilePermissions.fromString("rwxrwxrwx")
        ))

        EnvUtil.addOverride(EnvUtil.CHROME_BINARY_PATH, file.absolutePathString())

        val result = ChromeDriverChecker.check()

        assertEquals(CheckResultState.Success, result.state)
        assertEquals(CheckResultMessageType.ProgramAvailable, result.type)
        assertEquals("Chrome driver", result.args.single())
    }
}