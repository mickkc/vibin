package de.mickkc.vibin.parsing.parsers.genius

import kotlinx.serialization.Serializable

@Serializable
data class GeniusSong(
    val path: String,
    val title: String,
    val artist_names: String,
    val lyrics_state: String
)
