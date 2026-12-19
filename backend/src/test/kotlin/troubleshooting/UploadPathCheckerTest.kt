package troubleshooting

import de.mickkc.vibin.settings.Settings
import de.mickkc.vibin.settings.server.UploadPath
import de.mickkc.vibin.troubleshooting.CheckResultMessageType
import de.mickkc.vibin.troubleshooting.CheckResultState
import de.mickkc.vibin.troubleshooting.impl.UploadPathChecker
import utils.BaseTestClass
import kotlin.test.Test
import kotlin.test.assertEquals

class UploadPathCheckerTest : BaseTestClass(
    modules = {}
) {

    @Test
    fun testUploadPathChecker_ValidTemplate() = testApp { _ ->
        Settings.set(UploadPath, "{album}{sep}{artist} - {title}.{ext}")

        val result = UploadPathChecker.check()
        assertEquals(CheckResultState.Success, result.state)
        assertEquals(CheckResultMessageType.UploadPathsValid, result.type)
    }

    @Test
    fun testUploadPathChecker_InvalidTemplate_Collision() = testApp { _ ->
        Settings.set(UploadPath, "ThisWillBeTheSameForBothUploads.mp3")

        val result = UploadPathChecker.check()
        assertEquals(CheckResultState.Error, result.state)
        assertEquals(CheckResultMessageType.UploadPathsCollide, result.type)
    }

    @Test
    fun testUploadPathChecker_InvalidTemplate_InvalidPlaceholder() = testApp { _ ->
        Settings.set(UploadPath, "{album}{sep}{artist} - {bumpscosity}.{ext}")

        val result = UploadPathChecker.check()
        assertEquals(CheckResultState.Error, result.state)
        assertEquals(CheckResultMessageType.InvalidPlaceholder, result.type)
    }
}