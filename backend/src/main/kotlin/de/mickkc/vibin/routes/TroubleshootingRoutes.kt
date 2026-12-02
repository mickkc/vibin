package de.mickkc.vibin.routes

import de.mickkc.vibin.dto.TroubleshootingDto
import de.mickkc.vibin.troubleshooting.TroubleshootingManager
import de.mickkc.vibin.troubleshooting.impl.ExternalUrlChecker
import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.server.routing.openapi.*
import io.ktor.server.websocket.webSocket
import io.ktor.utils.io.*
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import kotlinx.coroutines.channels.consumeEach
import org.slf4j.LoggerFactory
import kotlin.collections.map

@OptIn(ExperimentalKtorApi::class)
fun Application.configureTroubleshootingRoutes()  = routing {
    authenticate("tokenAuth") {
        getP("/api/troubleshooting") {
            val user = call.getUser()
                ?: unauthorized()

            if (!user.isAdmin)
                forbidden("Only admins can view troubleshooting checks.")

            val language = call.getStringOrDefault("lang", "en")
            val checks = TroubleshootingManager.checkAll()
            call.respond(checks.map { it.toDto(language) })
        }.describe {
            operationId = "getTroubleshootingStatus"
            summary = "Get information for troubleshooting"
            description = "This endpoint can only be called by administrators."
            tag("Status")
            parameters {
                q("lang", "en", required = false,
                    description = "Language code, falls back to english when the language is not found.")
            }
            authResponses {
                successResponse<List<TroubleshootingDto>>("A list of all performed checks.")
            }
        }
    }

    get("/api/troubleshooting/check-base-url") {
        call.respondText(ExternalUrlChecker.verification)
    }.describe {
        operationId = "getBaseUrlVerification"
        summary = "Used internally to check if the external URL is valid"
        tag("Status")
        responses {
            successResponse<String>("A verification string")
        }
    }

    webSocket("/api/troubleshooting/ws") {

        val logger = LoggerFactory.getLogger("Troubleshooting WebSocket")

        try {
            incoming.consumeEach { frame ->
                if (frame is Frame.Text) {
                    val text = frame.readText().trim()
                    logger.info("Received text '$text'")
                    outgoing.send(Frame.Text("$text OK"))
                }
            }
        }
        catch (e: Exception) {
            logger.info("Error in troubleshooting WebSocket.", e)
        }
        finally {
            logger.info("Closing troubleshooting Websocket.")
        }
    }.describe {
        operationId = "troubleshootWebSockets"
        summary = "Check if websockets work"
        description = "Responds to every text frame with `<original text> OK`."
        tag("Status")
    }
}