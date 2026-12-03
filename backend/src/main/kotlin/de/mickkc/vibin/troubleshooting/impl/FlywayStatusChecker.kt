package de.mickkc.vibin.troubleshooting.impl

import de.mickkc.vibin.config.EnvUtil
import de.mickkc.vibin.config.EnvUtil.DB_HOST
import de.mickkc.vibin.config.EnvUtil.DB_NAME
import de.mickkc.vibin.config.EnvUtil.DB_PASSWORD
import de.mickkc.vibin.config.EnvUtil.DB_PORT
import de.mickkc.vibin.config.EnvUtil.DB_USER
import de.mickkc.vibin.troubleshooting.CheckResult
import de.mickkc.vibin.troubleshooting.CheckResultMessageType
import de.mickkc.vibin.troubleshooting.Checker
import de.mickkc.vibin.utils.DateTimeUtils
import org.flywaydb.core.Flyway
import org.flywaydb.core.api.MigrationState
import kotlin.time.Duration.Companion.minutes

object FlywayStatusChecker : Checker("flyway_status") {

    private var lastChecked: Long? = null

    override suspend fun shouldCheck(): Boolean = lastChecked == null || lastChecked!! < DateTimeUtils.now() - 5.minutes.inWholeSeconds

    override suspend fun check(): CheckResult {
        val host = EnvUtil.getOrNull(DB_HOST) ?: return error(CheckResultMessageType.EnvironmentVariableNotSet, DB_HOST.name)
        val port = EnvUtil.getOrNull(DB_PORT) ?: return error(CheckResultMessageType.EnvironmentVariableNotSet, DB_PORT.name)
        val user = EnvUtil.getOrNull(DB_USER) ?: return error(CheckResultMessageType.EnvironmentVariableNotSet, DB_USER.name)
        val dbName = EnvUtil.getOrNull(DB_NAME) ?: return error(CheckResultMessageType.EnvironmentVariableNotSet, DB_NAME.name)
        val password = EnvUtil.getOrNull(DB_PASSWORD) ?: return error(CheckResultMessageType.EnvironmentVariableNotSet, DB_PASSWORD.name)

        val flyway = Flyway.configure()
            .dataSource("jdbc:postgresql://$host:$port/$dbName", user, password)
            .load()

        val info = flyway.info()
        val all = info.all()

        lastChecked = DateTimeUtils.now()

        val failed = all.filter { it.state in listOf(MigrationState.FAILED, MigrationState.FUTURE_FAILED, MigrationState.MISSING_FAILED) }

        if (failed.any())
            return error(CheckResultMessageType.MigrationsFailed, failed.size.toString(), failed.joinToString { it.description })

        val pending = info.pending()

        if (pending.any())
            return warning(CheckResultMessageType.MigrationsPending, pending.size.toString(), pending.joinToString { it.description })

        val applied = info.applied()
        return success(CheckResultMessageType.DbUpToDate, applied.size.toString())
    }
}