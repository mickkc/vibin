package de.mickkc.vibin.parsing.parsers.genius

import kotlinx.serialization.Serializable

@Serializable
data class GeniusSection(
    val type: String,
    val hits: List<GeniusHit>
)
