package de.mickkc.vibin.parsing.parsers.genius

import kotlinx.serialization.Serializable

@Serializable
data class GeniusResponse(
    val sections: List<GeniusSection>
)
