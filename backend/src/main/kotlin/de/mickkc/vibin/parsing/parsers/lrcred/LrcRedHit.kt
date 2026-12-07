package de.mickkc.vibin.parsing.parsers.lrcred

import kotlinx.serialization.Serializable

@Serializable
data class LrcRedHit(
    val isrc: String,
    val title: String,
    val artist: String,
    val album: String,
    val year: Int,
    val duration: Double,
    val cover: String?
)
