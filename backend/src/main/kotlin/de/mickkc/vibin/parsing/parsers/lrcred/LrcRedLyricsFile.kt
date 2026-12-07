package de.mickkc.vibin.parsing.parsers.lrcred

import kotlinx.serialization.Serializable

@Serializable
data class LrcRedLyricsFileWord(
    val text: String,
    val start_ms: Long,
    val end_ms: Long
)

@Serializable
data class LrcRedLyricsFileLine(
    val text: String,
    val start_ms: Long,
    val end_ms: Long,
    val words: List<LrcRedLyricsFileWord>? = null
)

@Serializable
data class LrcRedLyricsFile(
    val lines: List<LrcRedLyricsFileLine>? = null,
    val plain: String?
)
