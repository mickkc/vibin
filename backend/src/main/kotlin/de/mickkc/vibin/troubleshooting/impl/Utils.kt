package de.mickkc.vibin.troubleshooting.impl

import de.mickkc.vibin.config.EnvKey
import de.mickkc.vibin.config.EnvUtil
import de.mickkc.vibin.troubleshooting.CheckResult
import de.mickkc.vibin.troubleshooting.CheckResultMessageType
import de.mickkc.vibin.troubleshooting.CheckResultState
import de.mickkc.vibin.troubleshooting.Checker
import java.io.File

object Utils {

    fun Checker.checkDirectory(
        envKey: EnvKey<File>,
        notWritableState: CheckResultState = CheckResultState.Error,
        notWritableType: CheckResultMessageType = CheckResultMessageType.NotWritable
    ): CheckResult {
        val dir = EnvUtil.getOrNull(envKey)
            ?: return error(CheckResultMessageType.EnvironmentVariableNotSet, envKey.name)

        if (!dir.exists())
            return error(CheckResultMessageType.DoesNotExist, dir.absolutePath)

        if (dir.isFile)
            return error(CheckResultMessageType.IsFileNotDir, dir.absolutePath)

        if (!dir.canRead())
            return error(CheckResultMessageType.NotReadable, dir.absolutePath)

        if (!dir.canWrite())
            return CheckResult(name, notWritableState, notWritableType, listOf(dir.absolutePath))

        return success(CheckResultMessageType.ReadableAndWritable, dir.absolutePath)
    }

    fun parseVersionNumber(str: String): List<Int> {
        return str.split('.').map { it.toInt() }
    }

    fun isVersionNumberHigher(v1: List<Int>, v2: List<Int>): Boolean {
        for (i in 0..2) {
            if (v1[i] > v2[i]) return true
        }
        return false
    }

}