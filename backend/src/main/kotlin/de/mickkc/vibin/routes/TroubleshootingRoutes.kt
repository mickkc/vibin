package de.mickkc.vibin.routes

import de.mickkc.vibin.dto.TroubleshootingDto
import de.mickkc.vibin.troubleshooting.TroubleshootingManager
import de.mickkc.vibin.troubleshooting.impl.ExternalUrlChecker
import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.server.routing.openapi.*
import io.ktor.utils.io.*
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
}