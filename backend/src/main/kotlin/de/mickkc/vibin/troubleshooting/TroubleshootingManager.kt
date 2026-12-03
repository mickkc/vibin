package de.mickkc.vibin.troubleshooting

import de.mickkc.vibin.troubleshooting.impl.ChromeDriverChecker
import de.mickkc.vibin.troubleshooting.impl.DatabaseConnectionChecker
import de.mickkc.vibin.troubleshooting.impl.EnvironmentVariableChecker
import de.mickkc.vibin.troubleshooting.impl.ExternalUrlChecker
import de.mickkc.vibin.troubleshooting.impl.FfmpegChecker
import de.mickkc.vibin.troubleshooting.impl.FfprobeChecker
import de.mickkc.vibin.troubleshooting.impl.FlywayStatusChecker
import de.mickkc.vibin.troubleshooting.impl.ImageCacheDirectoryChecker
import de.mickkc.vibin.troubleshooting.impl.StorageSpaceChecker
import de.mickkc.vibin.troubleshooting.impl.ThumbnailDirectoryChecker
import de.mickkc.vibin.troubleshooting.impl.TrackDirectoryChecker
import de.mickkc.vibin.troubleshooting.impl.UploadDirectoryChecker
import de.mickkc.vibin.troubleshooting.impl.UploadPathChecker
import de.mickkc.vibin.troubleshooting.impl.serverversion.ServerVersionChecker
import de.mickkc.vibin.utils.Translator
import org.slf4j.LoggerFactory

object TroubleshootingManager {

    private val logger = LoggerFactory.getLogger(TroubleshootingManager::class.java)

    private val checkers = listOf(
        ServerVersionChecker,
        DatabaseConnectionChecker,
        FlywayStatusChecker,
        TrackDirectoryChecker,
        UploadDirectoryChecker,
        UploadPathChecker,
        ThumbnailDirectoryChecker,
        ImageCacheDirectoryChecker,
        ExternalUrlChecker,
        StorageSpaceChecker,
        EnvironmentVariableChecker,
        FfmpegChecker,
        FfprobeChecker,
        ChromeDriverChecker
    )

    val translator = Translator("messages_status")

    suspend fun checkAll(): List<CheckResult> {
        return checkers.mapNotNull {
            try {
                it.performCheck()
            }
            catch (e: Exception) {
                logger.error("Error checking ${it.name}.", e)
                CheckResult(
                    name = it.name,
                    state = CheckResultState.Error,
                    type = CheckResultMessageType.ErrorWhileChecking,
                    args = listOf(e.message ?: "Unknown error")
                )
            }
        }
    }

    suspend fun checkById(id: String): CheckResult? {
        val checker = checkers.firstOrNull { it.name == id }
            ?: return null

        return try {
            checker.check()
        }
        catch (e: Exception) {
            logger.error("Error checking $id.", e)
            CheckResult(
                name = id,
                state = CheckResultState.Error,
                type = CheckResultMessageType.ErrorWhileChecking,
                args = listOf(e.message ?: "Unknown error")
            )
        }
    }
}