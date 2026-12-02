package de.mickkc.vibin.troubleshooting.impl

import de.mickkc.vibin.troubleshooting.CheckResult
import de.mickkc.vibin.troubleshooting.CheckResultMessageType
import de.mickkc.vibin.troubleshooting.Checker
import de.mickkc.vibin.utils.ProcessUtil

object FfmpegChecker : Checker("ffmpeg") {

    override suspend fun check(): CheckResult {
        val result = ProcessUtil.execute(arrayOf("ffmpeg", "-h"))

        if (result.isSuccess) {
            return success(CheckResultMessageType.ProgramAvailable, "ffmpeg")
        }

        return error(CheckResultMessageType.ProgramNotAvailable, "ffmpeg", result.exitCode.toString())
    }
}