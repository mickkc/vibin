package de.mickkc.vibin.troubleshooting.impl

import de.mickkc.vibin.auth.CryptoUtil
import de.mickkc.vibin.config.EnvUtil
import de.mickkc.vibin.troubleshooting.CheckResult
import de.mickkc.vibin.troubleshooting.CheckResultMessageType
import de.mickkc.vibin.troubleshooting.Checker
import io.ktor.client.*
import io.ktor.client.engine.cio.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.annotations.TestOnly
import java.net.InetAddress
import java.net.URL

object ExternalUrlChecker : Checker("external_url") {

    val verification = CryptoUtil.createToken()

    private var client = HttpClient(CIO)

    override suspend fun check(): CheckResult {
        val url = EnvUtil.getOrNull(EnvUtil.EXTERNAL_URL)
            ?:return info(CheckResultMessageType.NoExternalUrl)

        try {
            val parsed = URL(url)
            if (parsed.protocol !in listOf("http", "https")) {
                return error(CheckResultMessageType.UnsupportedProtocol, parsed.protocol)
            }

            val addr = withContext(Dispatchers.IO) {
                InetAddress.getByName(parsed.host)
            }

            val response = client.get("${url.removeSuffix("/")}/api/troubleshooting/check-base-url")
            val responseStr = response.bodyAsText()

            if (!response.status.isSuccess() || responseStr != verification) {
                return error(CheckResultMessageType.ExternalUrlInvalid, url, responseStr)
            }

            if (addr.isSiteLocalAddress || addr.isLoopbackAddress || addr.isLinkLocalAddress) {
                return warning(CheckResultMessageType.ExternalUrlIsLocal, addr.toString())
            }

            return success(CheckResultMessageType.ExternalUrlValid, url)
        }
        catch (e: Exception) {
            return error(CheckResultMessageType.ExternalUrlInvalid, url, e.message ?: "Invalid URL")
        }
    }

    @TestOnly
    suspend fun checkWithClient(client: HttpClient): CheckResult {
        val oldClient = ExternalUrlChecker.client
        ExternalUrlChecker.client = client
        return check().also {
            ExternalUrlChecker.client = oldClient
        }
    }
}