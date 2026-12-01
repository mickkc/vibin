package de.mickkc.vibin.troubleshooting.impl

import de.mickkc.vibin.config.EnvUtil
import de.mickkc.vibin.troubleshooting.CheckResult
import de.mickkc.vibin.troubleshooting.CheckResultMessageType
import de.mickkc.vibin.troubleshooting.Checker

object EnvironmentVariableChecker : Checker("environment_variables") {

    private val required = listOf(
        EnvUtil.DB_HOST,
        EnvUtil.DB_PORT,
        EnvUtil.DB_USER,
        EnvUtil.DB_PASSWORD,
        EnvUtil.DB_NAME,
        EnvUtil.SETTINGS_ENCRYPTION_KEY
    )

    override suspend fun check(): CheckResult {
        val invalid = required
            .filter {
                EnvUtil.getOrNull(it)
                    ?.takeIf { value ->
                        (value !is String || value.isNotEmpty())
                    } == null
            }

        if (invalid.any())
            return error(CheckResultMessageType.MissingOrInvalidEnv, invalid.joinToString { it.name })

        return success(CheckResultMessageType.EnvSuccess)
    }

}