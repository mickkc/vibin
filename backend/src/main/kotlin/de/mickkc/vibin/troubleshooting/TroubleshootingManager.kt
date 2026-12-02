package de.mickkc.vibin.troubleshooting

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
import de.mickkc.vibin.troubleshooting.impl.serverversion.ServerVersionChecker
import de.mickkc.vibin.utils.Translator

object TroubleshootingManager {

    private val checkers = listOf(
        ServerVersionChecker,
        DatabaseConnectionChecker,
        FlywayStatusChecker,
        TrackDirectoryChecker,
        UploadDirectoryChecker,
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
        return checkers.mapNotNull { it.performCheck() }
    }
}