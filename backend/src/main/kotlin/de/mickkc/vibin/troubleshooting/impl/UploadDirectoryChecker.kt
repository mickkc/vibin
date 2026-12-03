package de.mickkc.vibin.troubleshooting.impl

import de.mickkc.vibin.config.EnvUtil
import de.mickkc.vibin.troubleshooting.CheckResult
import de.mickkc.vibin.troubleshooting.Checker
import de.mickkc.vibin.troubleshooting.impl.Utils.checkDirectory

object UploadDirectoryChecker : Checker("upload_directory") {

    override suspend fun check(): CheckResult = checkDirectory(EnvUtil.UPLOADS_DIR)

}