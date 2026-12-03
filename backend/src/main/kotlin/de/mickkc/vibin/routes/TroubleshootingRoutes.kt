package de.mickkc.vibin.routes

import de.mickkc.vibin.dto.SuccessDto
import de.mickkc.vibin.dto.TroubleshootingDto
import de.mickkc.vibin.dto.errors.ErrorDto
import de.mickkc.vibin.mail.MailLayout
import de.mickkc.vibin.mail.MailSender
import de.mickkc.vibin.mail.TextMailContent
import de.mickkc.vibin.templates.TemplateTranslator
import de.mickkc.vibin.troubleshooting.TroubleshootingManager
import de.mickkc.vibin.troubleshooting.impl.ExternalUrlChecker
import io.ktor.openapi.*
import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.html.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.server.routing.openapi.*
import io.ktor.server.websocket.*
import io.ktor.utils.io.*
import io.ktor.websocket.*
import kotlinx.coroutines.channels.consumeEach
import kotlinx.html.html
import kotlinx.html.stream.appendHTML
import org.slf4j.LoggerFactory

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

        getP("/api/troubleshooting/check/{id}") {
            val user = call.getUser()
                ?: unauthorized()

            if (!user.isAdmin)
                forbidden("Only admins can view troubleshooting checks.")

            val language = call.getStringOrDefault("lang", "en")

            val id = call.getStringParameter("id")

            val check = TroubleshootingManager.checkById(id)
                ?: notFound()

            call.respond(check.toDto(language))
        }.describe {
            operationId = "runStatusChecker"
            summary = "Run a specific status checker"
            description = "This endpoint can only be called by administrators."
            tag("Status")
            parameters {
                p("id", "flyway_status")
                q("lang", "en", required = false,
                    description = "Language code, falls back to english when the language is not found.")
            }
            authResponses {
                successResponse<TroubleshootingDto>("The performed check")
                notFoundResponse("Checker")
            }
        }

        getP("/api/troublshooting/mail/test") {
            val user = call.getUser()
                ?: unauthorized()

            if (!user.isAdmin)
                forbidden("Only admins can send test mails.")

            val address = call.parameters["address"]?.takeIf { it.isNotEmpty() }
                ?: user.email?.takeIf { it.isNotEmpty() }
                ?: missingParameter("address")

            MailSender.sendMail(
                to = address,
                subject = TemplateTranslator.getTranslation("mails.test.title"),
                body = buildString {
                    appendHTML().html {
                        insert(MailLayout("mails.test.title")) {
                            headerTextKey = "mails.test.title"
                            content {
                                insert(TextMailContent("mails.test.body")) {}
                            }
                        }
                    }
                }
            )

            call.success()
        }.describe {
            operationId = "sendTestMail"
            summary = "Send a test email"
            description = "This endpoint can only be called by administrators."
            tag("Status")
            parameters {
                q("address", "admin@example.com", required = false,
                    description = "The target email address. Can be omitted or empty to send to the user's email address. " +
                            "If the user does not have an email address, a `MISSING_PARAMETER` response is returned.")
            }
            authResponses {
                successResponse<SuccessDto>("Mail was sent successfully")
                missingParameterResponse("address")
                default {
                    schema = jsonSchema<ErrorDto>()
                    description = "Sending test mail failed."
                }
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