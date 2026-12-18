package utils

import de.mickkc.vibin.config.configureSecurity
import de.mickkc.vibin.config.configureSerialization
import de.mickkc.vibin.config.configureStatusPages
import io.ktor.client.*
import io.ktor.client.plugins.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.http.*
import io.ktor.serialization.gson.*
import io.ktor.server.application.*
import io.ktor.server.testing.*
import kotlinx.coroutines.runBlocking

open class BaseTestClass(
    val modules: (Application.() -> Unit)? = null
) {

    fun testApp(addDefaultAuthHeader: Boolean = true, test: suspend TestApplicationBuilder.(HttpClient) -> Unit) = testApplication {
        initTestDb()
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