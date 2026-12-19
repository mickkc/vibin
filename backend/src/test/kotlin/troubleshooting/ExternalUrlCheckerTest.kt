package troubleshooting

import de.mickkc.vibin.config.EnvUtil
import de.mickkc.vibin.config.configureWebSockets
import de.mickkc.vibin.routes.configureTroubleshootingRoutes
import de.mickkc.vibin.troubleshooting.CheckResultMessageType
import de.mickkc.vibin.troubleshooting.CheckResultState
import de.mickkc.vibin.troubleshooting.impl.ExternalUrlChecker
import io.ktor.server.response.*
import io.ktor.server.routing.*
import utils.BaseTestClass
import kotlin.test.Test
import kotlin.test.assertEquals

class ExternalUrlCheckerTest : BaseTestClass(
    modules = { configureWebSockets(); configureTroubleshootingRoutes() }
) {

    @Test
    fun testExternalUrlChecker_NoUrl() = testApp { _ ->
        EnvUtil.overrides.remove(EnvUtil.EXTERNAL_URL.name)
        val result = ExternalUrlChecker.check()

        assertEquals(CheckResultState.Info, result.state)
        assertEquals(CheckResultMessageType.NoExternalUrl, result.type)
    }

    @Test
    fun testExternalUrlChecker_InvalidProtocol() = testApp { _ ->
        EnvUtil.addOverride(EnvUtil.EXTERNAL_URL, "ftp://localhost:80")
        val result = ExternalUrlChecker.check()

        assertEquals(CheckResultState.Error, result.state)
        assertEquals(CheckResultMessageType.UnsupportedProtocol, result.type)
        assertEquals("ftp", result.args.single())
    }

    @Test
    fun testExternalUrlChecker_InvalidUrl() = testApp { _ ->
        EnvUtil.addOverride(EnvUtil.EXTERNAL_URL, "https://invalid.example.com")
        val result = ExternalUrlChecker.check()

        assertEquals(CheckResultState.Error, result.state)
        assertEquals(CheckResultMessageType.ExternalUrlInvalid, result.type)
        assertEquals("https://invalid.example.com", result.args[0])
        assertEquals("invalid.example.com: No address associated with hostname", result.args[1])
    }

    @Test
    fun testExternalUrlChecker_IsLocal() = testApp { client ->
        EnvUtil.addOverride(EnvUtil.EXTERNAL_URL, "http://localhost:80")
        val result = ExternalUrlChecker.checkWithClient(client)

        assertEquals(CheckResultState.Warning, result.state)
        assertEquals(CheckResultMessageType.ExternalUrlIsLocal, result.type)
        assertEquals("localhost/127.0.0.1", result.args.single())
    }

    @Test
    fun testExternalUrlChecker_OtherInstanceUrl() = testApp { client ->
        routing {
            get("/other/api/troubleshooting/check-base-url") {
                call.respondText("I am another instance.")
            }
        }

        EnvUtil.addOverride(EnvUtil.EXTERNAL_URL, "http://localhost:80/other")
        val result = ExternalUrlChecker.checkWithClient(client)

        assertEquals(CheckResultState.Error, result.state)
        assertEquals(CheckResultMessageType.ExternalUrlInvalid, result.type)
        assertEquals("http://localhost:80/other", result.args[0])
        assertEquals("I am another instance.", result.args[1])
    }
}