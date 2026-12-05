package de.mickkc.vibin.parsing.parsers.genius

import de.mickkc.vibin.db.UserEntity
import de.mickkc.vibin.parsing.LyricMetadata
import de.mickkc.vibin.parsing.LyricsSearchProvider
import de.mickkc.vibin.utils.http.RateLimitedClient
import de.mickkc.vibin.utils.http.RatelimitConfig
import io.ktor.client.*
import io.ktor.client.call.body
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.UserAgent
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.accept
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.serialization.gson.gson
import org.jsoup.Jsoup
import org.slf4j.LoggerFactory

class GeniusScrapingProvider : LyricsSearchProvider, RateLimitedClient(RatelimitConfig(10, 10000, 500)) {

    private val logger = LoggerFactory.getLogger(GeniusScrapingProvider::class.java)

    val client = HttpClient(CIO) {
        install(UserAgent) {
            agent = "Mozilla/5.0 (Windows NT 10.0; rv:123.0) Gecko/20100101 Firefox/123.0"
        }
        install(ContentNegotiation) {
            gson {  }
        }
    }

    override suspend fun searchLyrics(searchQuery: String, user: UserEntity?): List<LyricMetadata>? {

        try {
            val response = waitAndRun { client.get("https://genius.com/api/search/song") {
                parameter("q", searchQuery)
            }}

            if (response.contentType() == ContentType.Text.Html) {
                logger.warn("Request to Genius was interrupted by Cloudflare.")
                return null
            }

            if (!response.status.isSuccess()) {
                logger.error("Error requesting lyrics from Genius: ${response.status.value} - ${response.status.description}\n${response.bodyAsText()}")
                return null
            }

            val responseBody = response.body<GeniusResponseResponse>().response
            val tracks = responseBody.sections.single().hits
                .mapNotNull { if (it.type == "song") it.result else null }
                .filter { it.lyrics_state == "complete" }

            return tracks.map { t ->
                LyricMetadata(
                    title = t.title,
                    artistName = t.artist_names,
                    albumName = null,
                    content = null,
                    id = t.path,
                    synced = false,
                    duration = null
                )
            }
        }
        catch (e: Exception) {
            logger.error("Error searching for lyrics on Genius.", e)
            return null
        }

    }

    override suspend fun searchLyrics(
        trackName: String,
        artistName: String,
        albumName: String,
        duration: Long,
        user: UserEntity?
    ): String? {
        val lyrics = searchLyrics("$artistName - $trackName", user)?.firstOrNull()
            ?: return null

        if (lyrics.id == null) return null
        return getContentById(lyrics.id)
    }

    override suspend fun getContentById(id: String): String? {
        try {
            val response = client.get("https://genius.com/${id.removePrefix("/")}") {
                accept(ContentType.Text.Html)
            }

            if (!response.status.isSuccess()) {
                logger.error("Error requesting lyric content from Genius: ${response.status.value} - ${response.status.description}\n${response.bodyAsText()}")
                return null
            }

            val doc = Jsoup.parse(response.bodyAsText())

            if (doc.select(".cloudflare_content").any()) {
                logger.error("Request to Genius was interrupted by Cloudflare.")
                return null
            }

            val lyricsContent = doc
                .select("[data-lyrics-container=\"true\"]")
                .joinToString("\n") { it.wholeText().trim() }
                .takeIf { it.isNotBlank() }
                ?.replace(Regex("^\\d+ Contributors?\\s*.+ Lyrics"), "")
                ?.trim()

            return lyricsContent
        }
        catch (e: Exception) {
            logger.error("Error fetching lyrics content from Genius.", e)
            return null
        }
    }
}
