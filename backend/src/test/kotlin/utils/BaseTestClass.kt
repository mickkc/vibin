package utils

import de.mickkc.vibin.config.allTables
import de.mickkc.vibin.config.configureSecurity
import de.mickkc.vibin.config.configureSerialization
import de.mickkc.vibin.config.configureStatusPages
import io.ktor.client.HttpClient
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.bearerAuth
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.serialization.gson.gson
import io.ktor.server.application.Application
import io.ktor.server.application.log
import io.ktor.server.testing.TestApplicationBuilder
import io.ktor.server.testing.testApplication
import kotlinx.coroutines.runBlocking
import org.jetbrains.exposed.v1.core.Table

open class BaseTestClass(
    val tables: Array<Table> = allTables,
    val modules: (Application.() -> Unit)? = null
) {

    fun testApp(addDefaultAuthHeader: Boolean = true, test: suspend TestApplicationBuilder.(HttpClient) -> Unit) = testApplication {
        initTestDb(tables)
        application {
            if (modules == null) {
                testModule()
                log.warn("Using all modules for test.")
            }
            else {
                // Default modules:
                configureSecurity()
                configureSerialization()
                configureStatusPages()

                // Test modules:
                modules.invoke(this)
            }
        }
        client = createClient {
            install(ContentNegotiation) {
                gson()
            }
            defaultRequest {
                if (addDefaultAuthHeader)
                    bearerAuth(testToken)
                contentType(ContentType.Application.Json)
            }
        }

        //this.startApplication()

        runBlocking {
            test(client)
        }
    }

}