package de.mickkc.vibin.parsing

import de.mickkc.vibin.db.UserEntity
import de.mickkc.vibin.parsing.parsers.*
import de.mickkc.vibin.parsing.parsers.deezer.DeezerProvider
import de.mickkc.vibin.parsing.parsers.genius.GeniusScrapingProvider
import de.mickkc.vibin.parsing.parsers.itunes.ItunesProvider
import de.mickkc.vibin.parsing.parsers.lastfm.LastFmProvider
import de.mickkc.vibin.parsing.parsers.lrclib.LrcLibProvider
import de.mickkc.vibin.parsing.parsers.lrcred.LrcRedProvider
import de.mickkc.vibin.parsing.parsers.metadata.MetadataProvider
import de.mickkc.vibin.parsing.parsers.preparser.PreParseException
import de.mickkc.vibin.parsing.parsers.preparser.PreParser
import de.mickkc.vibin.parsing.parsers.preparser.impl.JAudioTaggerPreParser
import de.mickkc.vibin.parsing.parsers.preparser.impl.ffprobe.FfprobePreParser
import de.mickkc.vibin.parsing.parsers.spotify.SpotifyProvider
import de.mickkc.vibin.parsing.parsers.spotify.SpotifyScrapingProvider
import de.mickkc.vibin.parsing.parsers.theaudiodb.TheAudioDbProvider
import de.mickkc.vibin.repos.AlbumRepo
import de.mickkc.vibin.settings.Settings
import de.mickkc.vibin.settings.server.*
import de.mickkc.vibin.utils.http.UserAgentBuilder
import io.ktor.client.*
import io.ktor.client.engine.cio.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.serialization.gson.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.slf4j.LoggerFactory
import java.io.File
import java.net.InetAddress
import java.net.MalformedURLException
import java.net.URL
import kotlin.io.encoding.Base64

object Parser {

    private val logger = LoggerFactory.getLogger(Parser::class.java)

    private val client = HttpClient(CIO) {
        UserAgentBuilder.configureUserAgent(this, "Metadata")
        install(ContentNegotiation) {
            gson {
                serializeNulls()
            }
        }
    }

    private val metadataParser = MetadataProvider()
    private val iTunesProvider = ItunesProvider(client)
    private val deezerProvider = DeezerProvider(client)
    private val spotifyProvider = SpotifyProvider(client)
    private val spotifyScrapingProvider = SpotifyScrapingProvider()
    private val theAudioDbProvider = TheAudioDbProvider(client)
    private val lastFmProvider = LastFmProvider(client)

    val fileParsers = mapOf<String, FileParser>(
        "Metadata" to metadataParser,
        "iTunes" to iTunesProvider,
        "Deezer" to deezerProvider,
        "Spotify" to spotifyProvider,
        "Spotify (Scraping)" to spotifyScrapingProvider,
        "Last.fm" to lastFmProvider
    )

    val trackSearchProviders = mapOf<String, TrackSearchProvider>(
        "iTunes" to iTunesProvider,
        "Deezer" to deezerProvider,
        "Spotify" to spotifyProvider,
        "Spotify (Scraping)" to spotifyScrapingProvider,
        "Last.fm" to lastFmProvider
    )

    val artistSearchProviders = mapOf<String, ArtistSearchProvider>(
        "Deezer" to deezerProvider,
        "TheAudioDb" to theAudioDbProvider,
        "Spotify" to spotifyProvider,
        "Spotify (Scraping)" to spotifyScrapingProvider,
        "Last.fm" to lastFmProvider
    )

    val albumSearchProviders = mapOf<String, AlbumSearchProvider>(
        "Deezer" to deezerProvider,
        "iTunes" to iTunesProvider,
        "Spotify" to spotifyProvider,
        "Spotify (Scraping)" to spotifyScrapingProvider,
        "Last.fm" to lastFmProvider
    )

    val lyricsSearchProviders = mapOf<String, LyricsSearchProvider>(
        "LrcLib" to LrcLibProvider(client),
        "Genius" to GeniusScrapingProvider(),
        "lrc.red" to LrcRedProvider(client)
    )

    val preParsers = mapOf<String, PreParser>(
        "JAudioTagger" to JAudioTaggerPreParser,
        "ffprobe" to FfprobePreParser
    )

    /**
     * Tries to parse the given file using the configured primary and fallback metadata sources.
     *
     * @param file The audio file to parse.
     * @param user The user searching for tracks, used for loading API credentials
     * @return The parsed TrackMetadata, or null if parsing failed with both sources.
     */
    suspend fun parse(file: File, user: UserEntity?): TrackMetadata {

        val sources = listOf(Settings.get(PrimaryMetadataSource), Settings.get(FallbackMetadataSource))
        val preParsed = preParse(file) ?: throw PreParseException("Could not preparse file.")

        for (source in sources) {
            val metadata = fileParsers[source]?.parse(preParsed, user)
            if (metadata != null) {
                return TrackMetadata(preParsed, metadata)
            }
        }

        return TrackMetadata(null, TrackInfoMetadata(
            title = file.nameWithoutExtension,
            artists = emptyList(),
            album = AlbumRepo.UNKNOWN_ALBUM_NAME,
            explicit = false,
            coverImageUrl = null
        ))
    }

    /**
     * Returns the keys (names) of all providers inside the Map that are available.
     *
     * @param providers A map containing all providers
     * @return The keys of all available providers.
     */
    private fun getAvailableProviderKeys(providers: Map<String, BaseMetadataProvider>, user: UserEntity?): Set<String> {
        return providers.mapNotNull { if (it.value.isAvailable(user)) it.key else null }.toSet()
    }

    fun getAvailableFileProviders(user: UserEntity?) = getAvailableProviderKeys(fileParsers, user)
    fun getAvailableTrackSearchProviders(user: UserEntity?) =  getAvailableProviderKeys(trackSearchProviders, user)
    fun getAvailableArtistSearchProviders(user: UserEntity?) = getAvailableProviderKeys(artistSearchProviders, user)
    fun getAvailableAlbumSearchProviders(user: UserEntity?) = getAvailableProviderKeys(albumSearchProviders, user)
    fun getAvailableLyricsSearchProviders(user: UserEntity?) = getAvailableProviderKeys(lyricsSearchProviders, user)
    fun getAvailablePreParsers(user: UserEntity?) = getAvailableProviderKeys(preParsers, user)

    /**
     * Searches a track provider for tracks using a search query
     *
     * @see trackSearchProviders
     * @param query The search query
     * @param provider The name of the provider
     * @param user The user searching for tracks, used for loading API credentials
     */
    suspend fun searchTrack(query: String, provider: String, user: UserEntity?): List<TrackInfoMetadata>? {
        val parser = trackSearchProviders[provider]?.takeIf { it.isAvailable(user) } ?: return null

        return try {
            parser.searchTrack(query, user)
        }
        catch (e: Exception) {
            logger.error("Error searching track '$query' with provider '$provider': ${e.message}", e)
            null
        }
    }

    /**
     * Searches an artist provider for artists using a search query
     *
     * @see artistSearchProviders
     * @param query The search query
     * @param provider The name of the provider
     * @param user The user searching for artists, used for loading API credentials
     */
    suspend fun searchArtist(query: String, provider: String, user: UserEntity?): List<ArtistMetadata>? {
        val parser = artistSearchProviders[provider]?.takeIf { it.isAvailable(user) } ?: return null

        return try {
            parser.searchArtist(query, user)
        }
        catch (e: Exception) {
            logger.error("Error searching artist '$query' with provider '$provider': ${e.message}", e)
            null
        }
    }

    /**
     * Searches [ArtistMetadataSource] for artists and selects the first result according to the [ArtistMetadataFetchType].
     * When no artist is found or matches [ArtistMetadataFetchType], null is returned.
     *
     * @param query The search query
     * @param user The user searching for artists, used for loading API credentials
     */
    suspend fun searchArtistAuto(query: String, user: UserEntity?): ArtistMetadata? {
        val type = Settings.get(ArtistMetadataFetchType)
        if (type == MetadataFetchingType.NONE) return null

        val provider = Settings.get(ArtistMetadataSource)
        val parser = artistSearchProviders[provider]?.takeIf { it.isAvailable(user) } ?: return null

        return try {
            val results = parser.searchArtist(query, user)
            if (results == null || results.isEmpty()) {
                null
            } else {
                when (type) {
                    MetadataFetchingType.EXACT_MATCH -> results.firstOrNull { it.name == query }
                    MetadataFetchingType.CASE_INSENSITIVE_MATCH -> results.firstOrNull { it.name.equals(query, ignoreCase = true) }
                    MetadataFetchingType.FIRST_RESULT -> results.first()
                    else -> null
                }
            }
        }
        catch (e: Exception) {
            logger.error("Error searching artist '$query' with provider '$provider': ${e.message}", e)
            null
        }
    }

    /**
     * Searches an album provider for albums using a search query
     *
     * @see albumSearchProviders
     * @param query The search query
     * @param provider The name of the provider
     * @param user The user searching for albums, used for loading API credentials
     */
    suspend fun searchAlbum(query: String, provider: String, user: UserEntity?): List<AlbumMetadata>? {
        val parser = albumSearchProviders[provider]?.takeIf { it.isAvailable(user) } ?: return null

        return try {
            parser.searchAlbum(query, user)
        }
        catch (e: Exception) {
            logger.error("Error searching album '$query' with provider '$provider': ${e.message}", e)
            null
        }
    }

    /**
     * Searches [ArtistMetadataSource] for albums and selects the first result according to the [AlbumMetadataFetchType].
     * When no artist is found or matches [AlbumMetadataFetchType], null is returned.
     *
     * @param query The search query
     * @param user The user searching for albums, used for loading API credentials
     */
    suspend fun searchAlbumAuto(query: String, user: UserEntity?): AlbumMetadata? {
        val type = Settings.get(AlbumMetadataFetchType)
        if (type == MetadataFetchingType.NONE) return null

        val provider = Settings.get(ArtistMetadataSource)
        val parser = albumSearchProviders[provider]?.takeIf { it.isAvailable(user) } ?: return null

        return try {
            val results = parser.searchAlbum(query, user)
            if (results == null || results.isEmpty()) {
                null
            } else {
                when (type) {
                    MetadataFetchingType.EXACT_MATCH -> results.firstOrNull { it.title == query }
                    MetadataFetchingType.CASE_INSENSITIVE_MATCH -> results.firstOrNull { it.title.equals(query, ignoreCase = true) }
                    MetadataFetchingType.FIRST_RESULT -> results.first()
                    else -> null
                }
            }
        }
        catch (e: Exception) {
            logger.error("Error searching album '$query' with provider '$provider': ${e.message}", e)
            null
        }
    }

    /**
     * Searches a lyric provider for lyrics using a search query
     *
     * @see lyricsSearchProviders
     * @param query The search query
     * @param provider The name of the provider
     * @param user The user searching for lyrics, used for loading API credentials
     */
    suspend fun searchLyrics(query: String, provider: String, user: UserEntity?): List<LyricMetadata>? {
        val parser = lyricsSearchProviders[provider]?.takeIf { it.isAvailable(user) } ?: return null

        return try {
            parser.searchLyrics(query, user)
        }
        catch (e: Exception) {
            logger.error("Error searching lyrics for '$query' with provider '$provider': ${e.message}", e)
            null
        }
    }

    suspend fun getLyricsContent(provider: String, id: String, user: UserEntity?): String? {
        val parser = lyricsSearchProviders[provider]?.takeIf { it.isAvailable(user) } ?: return null

        return try {
            parser.getContentById(id)
        } catch (e: Exception) {
            logger.error("Error getting lyric content for id '$id' from $provider.", e)
            null
        }
    }

    /**
     * Searches [LyricsMetadataSource] for lyrics for tracks with a specific title, artist, album and duration and returns
     * the content as either plain text or .lrc formatted text.
     * When no lyrics where found, null is returned.
     *
     * @see parse
     * @param trackMetadata The metadata for the track containing `title`, `artists`, `album` and `duration`
     * @param user The user searching for lyrics, used for loading API credentials
     */
    suspend fun searchLyricsAuto(trackMetadata: TrackMetadata, user: UserEntity?): String? {

        if (trackMetadata.trackInfo.artists.isNullOrEmpty() || trackMetadata.trackInfo.album == null || trackMetadata.fileInfo?.durationMs == null) {
            return null
        }

        val provider = Settings.get(LyricsMetadataSource)
        val parser = lyricsSearchProviders[provider]?.takeIf { it.isAvailable(user) } ?: return null

        return try {
            parser.searchLyrics(
                trackName = trackMetadata.trackInfo.title,
                artistName = trackMetadata.trackInfo.artists.first(),
                albumName = trackMetadata.trackInfo.album,
                duration = trackMetadata.fileInfo.durationMs,
                user = user
            )
        }
        catch (e: Exception) {
            logger.error("Error searching lyrics for '${trackMetadata.trackInfo.title}' by '${trackMetadata.trackInfo.artists.first()}' with provider '$provider': ${e.message}", e)
            null
        }
    }

    suspend fun preParse(file: File, providerOverride: String? = null): PreparseData? {
        val provider = providerOverride ?: Settings.get(PreParserMetadataSource)
        val parser = preParsers[provider]?.takeIf { it.isAvailable(null) } ?: return null

        return try {
            parser.preParse(file)
        }
        catch (e: Exception) {
            logger.error("Error preparsing file ${file.absolutePath}.", e)
            return null
        }
    }

    suspend fun downloadCoverImage(url: String): ByteArray? {

        if (url.isBlank()) return null

        if (url.startsWith("data:")) {
            val base64Data = url.substringAfter("base64,")
            return try {
                Base64.decode(base64Data)
            } catch (e: IllegalArgumentException) {
                logger.error("Failed to decode base64 cover image data: ${e.message}", e)
                null
            }
        }

        try {
            val parsedUrl = URL(url)
            if (parsedUrl.protocol !in listOf("http", "https")) {
                logger.warn("Non-http(s) url provided to downloadCoverImage: $url")
                return null
            }

            val addr = withContext(Dispatchers.IO) {
                InetAddress.getByName(parsedUrl.host)
            }
            if (addr.isSiteLocalAddress || addr.isLoopbackAddress || addr.isLinkLocalAddress) {
                logger.warn("Local/Loopback address provided to downloadCoverImage: $url")
                return null
            }
        }
        catch (e: MalformedURLException) {
            logger.warn("Malformed url provided to downloadCoverImage: $url", e)
            return null
        }

        return try {
            val response = client.get(url)
            if (response.status.isSuccess()) {
                response.bodyAsBytes()
            } else {
                val error = response.bodyAsText()
                logger.error("Failed to download cover image from $url: ${response.status}. Response: $error")
                null
            }
        } catch (e: Exception) {
            logger.error("Error downloading cover image from $url: ${e.message}", e)
            null
        }
    }
}