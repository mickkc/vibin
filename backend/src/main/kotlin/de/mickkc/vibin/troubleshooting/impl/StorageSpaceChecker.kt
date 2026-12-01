package de.mickkc.vibin.troubleshooting.impl

import de.mickkc.vibin.config.EnvUtil
import de.mickkc.vibin.troubleshooting.CheckResult
import de.mickkc.vibin.troubleshooting.CheckResultMessageType
import de.mickkc.vibin.troubleshooting.Checker

object StorageSpaceChecker : Checker("storage_space") {

    private const val WARNING_MB = 1024L
    private const val WARNING_BYTES = WARNING_MB * 1024L * 1024L

    override suspend fun check(): CheckResult {
        val dir = EnvUtil.getOrNull(EnvUtil.MUSIC_DIR)
            ?: return error(CheckResultMessageType.EnvironmentVariableNotSet, EnvUtil.MUSIC_DIR.name)

        val freeBytes = dir.usableSpace
        return if (freeBytes == 0L) {
            error(CheckResultMessageType.FreeSpaceCheckFailed)
        } else if (freeBytes < WARNING_BYTES) {
            warning(CheckResultMessageType.LowFreeStorageSpace, formatBytes(WARNING_BYTES), formatBytes(freeBytes))
        } else {
            success(CheckResultMessageType.FreeStorageSpace, formatBytes(freeBytes))
        }
    }

    fun formatBytes(bytes: Long): String {
        if (bytes < 1024) return "$this B"

        val units = listOf("KB", "MB", "GB", "TB", "PB", "EB")
        var value = bytes.toDouble()
        var unitIndex = -1

        do {
            value /= 1024
            unitIndex++
        } while (value >= 1024 && unitIndex < units.lastIndex)

        return String.format("%.2f %s", value, units[unitIndex])
    }
}