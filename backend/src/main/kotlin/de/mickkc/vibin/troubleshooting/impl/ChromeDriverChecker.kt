package de.mickkc.vibin.troubleshooting.impl

import de.mickkc.vibin.troubleshooting.CheckResult
import de.mickkc.vibin.troubleshooting.CheckResultMessageType
import de.mickkc.vibin.troubleshooting.Checker
import de.mickkc.vibin.utils.ChromeUtils

object ChromeDriverChecker : Checker("chrome_driver") {

    override suspend fun check(): CheckResult {
        if (ChromeUtils.isAvailable) {
            return success(CheckResultMessageType.ProgramAvailable, "Chrome driver")
        }
        return warning(CheckResultMessageType.ProgramNotAvailable, "Chrome driver", "N/A")
    }

}