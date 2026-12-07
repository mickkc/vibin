package de.mickkc.vibin.parsing.parsers.lrcred

import kotlinx.serialization.Serializable

@Serializable
data class LrcRedResponse(
    val hits: List<LrcRedHit>
)
