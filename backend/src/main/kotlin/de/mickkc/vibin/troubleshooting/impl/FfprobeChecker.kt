package de.mickkc.vibin.troubleshooting.impl

import de.mickkc.vibin.troubleshooting.CheckResult
import de.mickkc.vibin.troubleshooting.CheckResultMessageType
import de.mickkc.vibin.troubleshooting.Checker
import de.mickkc.vibin.utils.ProcessUtil

object FfprobeChecker : Checker("ffprobe") {

    override suspend fun check(): CheckResult {
        val result = ProcessUtil.execute(arrayOf("ffprobe", "-h"))

        if (result.isSuccess) {
            return success(CheckResultMessageType.ProgramAvailable, "ffprobe")
        }

        return error(CheckResultMessageType.ProgramNotAvailable, "ffprobe", result.exitCode.toString())
    }
}