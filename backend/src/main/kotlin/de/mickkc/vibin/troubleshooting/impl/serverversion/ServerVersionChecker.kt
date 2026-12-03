package de.mickkc.vibin.troubleshooting.impl.serverversion

import de.mickkc.vibin.troubleshooting.CheckResult
import de.mickkc.vibin.troubleshooting.CheckResultMessageType
import de.mickkc.vibin.troubleshooting.Checker
import de.mickkc.vibin.troubleshooting.impl.Utils.isVersionNumberHigher
import de.mickkc.vibin.troubleshooting.impl.Utils.parseVersionNumber
import de.mickkc.vibin.utils.BuildInfo
import de.mickkc.vibin.utils.DateTimeUtils
import de.mickkc.vibin.utils.http.UserAgentBuilder
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.engine.cio.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.serialization.gson.*
import org.slf4j.LoggerFactory
import kotlin.time.Duration.Companion.hours

object ServerVersionChecker : Checker("server_version") {

    private var lastChecked: Long? = null

    override suspend fun shouldCheck(): Boolean = lastChecked == null || lastChecked!! < DateTimeUtils.now() - 1.hours.inWholeSeconds

    private val logger = LoggerFactory.getLogger(ServerVersionChecker::class.java)

    private val client = HttpClient(CIO) {
        UserAgentBuilder.configureUserAgent(this, "Update-Check")
        install(ContentNegotiation) {
            gson {  }
        }
    }

    override suspend fun check(): CheckResult {
        val newestReleaseResponse = client.get("https://codeberg.org/api/v1/repos/mickkc/vibin/releases") {
            accept(ContentType.Application.Json)
            parameter("draft", false)
            parameter("pre-release", true)
            parameter("page", 1)
            parameter("limit", 1)
        }

        if (!newestReleaseResponse.status.isSuccess()) {
            val errorDescription = "${newestReleaseResponse.status.value} - ${newestReleaseResponse.status.description}"
            logger.error("Error checking server version: $errorDescription\n${newestReleaseResponse.bodyAsText()}")
            return error(CheckResultMessageType.VersionCheckFailed, errorDescription)
        }

        val release = try {
            newestReleaseResponse.body<List<ForgejoRelease>>().singleOrNull()
                ?: return error(CheckResultMessageType.VersionCheckFailed, "No releases found.").also {
                    logger.error("Error checking server version: Codeberg returned no or more than one releases.")
                }
        }
        catch (e: NoTransformationFoundException) {
            logger.error("Error receiving releases from Codeberg.", e)
            return error(CheckResultMessageType.VersionCheckFailed, e.message)
        }

        val currentVersion = parseVersionNumber(BuildInfo.APP_VERSION)
        val releaseVersion = parseVersionNumber(release.name)

        lastChecked = DateTimeUtils.now()

        if (isVersionNumberHigher(releaseVersion, currentVersion)) {
            return info(CheckResultMessageType.UpdateAvailable, release.name)
        }

        return success(CheckResultMessageType.NewestVersion, BuildInfo.APP_VERSION)
    }

}