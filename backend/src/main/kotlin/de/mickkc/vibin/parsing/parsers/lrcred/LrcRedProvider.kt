package de.mickkc.vibin.parsing.parsers.lrcred

import de.mickkc.vibin.db.UserEntity
import de.mickkc.vibin.parsing.LyricMetadata
import de.mickkc.vibin.parsing.LyricsSearchProvider
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import net.mamoe.yamlkt.Yaml
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import kotlin.math.roundToLong
import kotlin.time.Duration.Companion.milliseconds

class LrcRedProvider(val client: HttpClient) : LyricsSearchProvider {

    private val logger: Logger = LoggerFactory.getLogger(LrcRedProvider::class.java)
    private val yaml = Yaml {  }

    override suspend fun searchLyrics(searchQuery: String, user: UserEntity?): List<LyricMetadata>? {

        try {
            val response = client.get("https://lrc.red/search.json") {
                parameter("q", searchQuery)
            }

            if (!response.status.isSuccess()) {
                val responseText = response.bodyAsText()
                logger.error("Error fetching lyrics from lrc.red: ${response.status.value} - ${response.status.description}\n$responseText")
                return null
            }

            val hits = response.body<LrcRedResponse>().hits
            return hits.map { hit ->
                LyricMetadata(
                    title = hit.title,
                    artistName = hit.artist,
                    albumName = hit.album,
                    content = null,
                    id = hit.isrc,
                    synced = null,
                    duration = hit.duration.times(1000).roundToLong()
                )
            }
        }
        catch (e: Exception) {
            logger.error("Error fetching lyrics from lrc.red.", e)
            return null
        }
    }

    override suspend fun getContentById(id: String): String? {
        try {
            val response = client.get("https://lrc.red/s/$id.lyricsfile.yaml")

            if (!response.status.isSuccess()) {
                val responseText = response.bodyAsText()
                logger.error("Error fetching lyrics content from lrc.red: ${response.status.value} - ${response.status.description}\n$responseText")
                return null
            }

            val yamlText = response.bodyAsText()
            val lrcFile = yaml.decodeFromString(LrcRedLyricsFile.serializer(), yamlText)

            return if (lrcFile.lines.isNullOrEmpty()) {
                lrcFile.plain
            } else {
                lrcFile.lines.joinToString("\n") {
                    val ts = it.start_ms.milliseconds
                    "[${ts.inWholeMinutes.toString().padStart(2, '0')}" +
                            ":${(ts.inWholeSeconds % 60).toString().padStart(2, '0')}" +
                            ".${(ts.inWholeMilliseconds % 1000).toString().take(2).padEnd(2, '0')}]" +
                            " ${it.text}"
                }
            }
        }
        catch (e: Exception) {
            logger.error("Error fetching lyrics content from lrc.red.", e)
            return null
        }
    }

}