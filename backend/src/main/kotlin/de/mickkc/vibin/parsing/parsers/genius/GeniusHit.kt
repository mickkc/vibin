package de.mickkc.vibin.parsing.parsers.genius

import kotlinx.serialization.Serializable

@Serializable
data class GeniusHit(
    val type: String,
    val result: GeniusSong
)
