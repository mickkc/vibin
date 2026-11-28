package de.mickkc.vibin.dto

import de.mickkc.vibin.troubleshooting.CheckResultState
import io.ktor.openapi.JsonSchema
import kotlinx.serialization.Serializable

@Serializable
data class TroubleshootingDto(

    @JsonSchema.Example("\"Success\"")
    val state: CheckResultState,

    @JsonSchema.Example("\"Migration status\"")
    val name: String,

    @JsonSchema.Example("\"Database is up to date (15 migrations in total).\"")
    val message: String
)
