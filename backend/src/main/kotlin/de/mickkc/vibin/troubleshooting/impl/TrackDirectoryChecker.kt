package de.mickkc.vibin.troubleshooting.impl

import de.mickkc.vibin.config.EnvUtil
import de.mickkc.vibin.troubleshooting.CheckResult
import de.mickkc.vibin.troubleshooting.CheckResultMessageType
import de.mickkc.vibin.troubleshooting.CheckResultState
import de.mickkc.vibin.troubleshooting.Checker
import de.mickkc.vibin.troubleshooting.impl.Utils.checkDirectory

object TrackDirectoryChecker : Checker("track_directory") {

    override suspend fun check(): CheckResult = checkDirectory(
        EnvUtil.MUSIC_DIR,
        CheckResultState.Warning,
        CheckResultMessageType.NotWritableUploads
    )

}