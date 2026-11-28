package de.mickkc.vibin.troubleshooting.impl

import de.mickkc.vibin.troubleshooting.CheckResult
import de.mickkc.vibin.troubleshooting.CheckResultMessageType
import de.mickkc.vibin.troubleshooting.Checker
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.slf4j.LoggerFactory

object DatabaseConnectionChecker : Checker("database_connection") {

    private val logger = LoggerFactory.getLogger(DatabaseConnectionChecker::class.java)

    override suspend fun check(): CheckResult {
        try {
            val check = transaction { exec("SELECT 1") { it.next() } } ?: false

            return if (!check)
                error(CheckResultMessageType.DatabaseConnectionFailed)
            else
                success(CheckResultMessageType.DatabaseConnected)
        }
        catch (e: Exception) {
            logger.error("Error checking database connection.", e)
            return error(CheckResultMessageType.DatabaseConnectionFailed)
        }
    }
}