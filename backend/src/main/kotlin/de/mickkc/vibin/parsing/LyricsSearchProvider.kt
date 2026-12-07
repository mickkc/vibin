package de.mickkc.vibin.parsing

import de.mickkc.vibin.db.UserEntity
import de.mickkc.vibin.parsing.parsers.BaseMetadataProvider

interface LyricsSearchProvider : BaseMetadataProvider {
    suspend fun searchLyrics(searchQuery: String, user: UserEntity?): List<LyricMetadata>?

    suspend fun searchLyrics(trackName: String, artistName: String, albumName: String, duration: Long, user: UserEntity?): String? {
        try {
            val lyric = searchLyrics("$artistName - $trackName", user)?.firstOrNull() ?: return null
            if (lyric.content != null) return lyric.content
            if (lyric.id == null) return null
            return getContentById(lyric.id)
        }
        catch (e: Exception) {
            return null
        }
    }

    open suspend fun getContentById(id: String): String? = null
}