package tw.teddream.dreammusic

import android.util.Log
import android.util.Xml
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class LyricLine(
    val startTimeSec: Double,
    val endTimeSec: Double,
    val text: String
)

data class MediaCardItem(
    val id: String,
    val type: String, // "playlist", "album", "song", "station"
    val rawType: String, // e.g. "library-playlists", "playlists", "library-albums", "albums"
    val title: String,
    val subtitle: String,
    val artworkUrl: String,
    val canEdit: Boolean = false,
    val dateAdded: String = "",
    val lastModifiedDate: String = ""
)

data class TrackItem(
    val id: String,
    val playId: String, // catalogId if available, else library id
    val title: String,
    val artist: String,
    val album: String,
    val artworkUrl: String,
    val durationMs: Long
)

data class ArtistItem(
    val id: String,
    val catalogId: String,
    val name: String,
    val artworkUrl: String
)

data class ArtistDetail(
    val albums: List<MediaCardItem> = emptyList(),
    val topSongs: List<TrackItem> = emptyList()
)

data class SearchResults(
    val artists: List<ArtistItem> = emptyList(),
    val songs: List<TrackItem> = emptyList(),
    val albums: List<MediaCardItem> = emptyList(),
    val playlists: List<MediaCardItem> = emptyList()
)

class AppleMusicApiClient {

    companion object {
        private const val TAG = "AppleMusicApiClient"
        private const val BASE_URL = "https://api.music.apple.com"
        private const val AMP_BASE_URL = "https://amp-api.music.apple.com"
    }

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private suspend fun getJson(
        path: String,
        creds: AuthCredentials,
        baseUrl: String = BASE_URL
    ): JSONObject? =
        withContext(Dispatchers.IO) {
            if (creds.developerToken.isBlank()) return@withContext null
            val requestBuilder = Request.Builder()
                .url("$baseUrl$path")
                .header("Authorization", "Bearer ${creds.developerToken}")
                .header("Origin", "https://music.apple.com")
                .header("Referer", "https://music.apple.com/")
                .header("Accept", "application/json")

            if (creds.musicUserToken.isNotBlank()) {
                requestBuilder.header("Music-User-Token", creds.musicUserToken)
                requestBuilder.header("Media-User-Token", creds.musicUserToken)
            }

            try {
                httpClient.newCall(requestBuilder.build()).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        Log.w(TAG, "GET $baseUrl$path failed: HTTP ${resp.code} ${body.take(200)}")
                        return@withContext null
                    }
                    JSONObject(body)
                }
            } catch (e: Exception) {
                Log.e(TAG, "GET $baseUrl$path error", e)
                null
            }
        }

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private suspend fun executeWrite(
        method: String,
        path: String,
        jsonBody: String?,
        creds: AuthCredentials,
        baseUrl: String = BASE_URL
    ): Boolean =
        withContext(Dispatchers.IO) {
            if (creds.developerToken.isBlank() || creds.musicUserToken.isBlank()) return@withContext false
            val body = jsonBody?.toRequestBody(jsonMediaType)
            val requestBuilder = Request.Builder()
                .url("$baseUrl$path")
                .header("Authorization", "Bearer ${creds.developerToken}")
                .header("Music-User-Token", creds.musicUserToken)
                .header("Media-User-Token", creds.musicUserToken)
                .header("Origin", "https://music.apple.com")
                .header("Referer", "https://music.apple.com/")
                .header("Accept", "application/json")
                .method(method, body)

            try {
                httpClient.newCall(requestBuilder.build()).execute().use { resp ->
                    val respText = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        Log.w(TAG, "$method $baseUrl$path failed: HTTP ${resp.code} ${respText.take(200)}")
                        return@withContext false
                    }
                    true
                }
            } catch (e: Exception) {
                Log.e(TAG, "$method $baseUrl$path error", e)
                false
            }
        }

    suspend fun addTrackToPlaylist(
        playlistId: String,
        trackId: String,
        creds: AuthCredentials
    ): Boolean {
        if (playlistId.isBlank() || trackId.isBlank()) return false
        val itemType = if (trackId.startsWith("i.")) "library-songs" else "songs"
        val payload = JSONObject().apply {
            put(
                "data",
                JSONArray().put(
                    JSONObject().apply {
                        put("id", trackId)
                        put("type", itemType)
                    }
                )
            )
        }.toString()
        val path = "/v1/me/library/playlists/$playlistId/tracks"
        return executeWrite("POST", path, payload, creds, BASE_URL) ||
            executeWrite("POST", path, payload, creds, AMP_BASE_URL)
    }

    suspend fun getSongFavoriteStatus(
        songId: String,
        title: String = "",
        artist: String = "",
        creds: AuthCredentials
    ): Boolean {
        if (creds.musicUserToken.isBlank()) return false
        if (songId.isNotBlank()) {
            val primaryRes = if (songId.startsWith("i.")) "library-songs" else "songs"
            if (checkSingleRating(primaryRes, songId, creds)) return true
            // If library song ID didn't match, resolve catalog ID via search and check catalog rating too
            if (songId.startsWith("i.") && title.isNotBlank()) {
                val catId = findCatalogSongId(title, artist, creds)
                if (catId.isNotBlank() && checkSingleRating("songs", catId, creds)) return true
            }
        } else if (title.isNotBlank()) {
            val catId = findCatalogSongId(title, artist, creds)
            if (catId.isNotBlank() && checkSingleRating("songs", catId, creds)) return true
        }
        return false
    }

    private suspend fun checkSingleRating(
        resource: String,
        id: String,
        creds: AuthCredentials
    ): Boolean {
        val path = "/v1/me/ratings/$resource/$id"
        val json = getJson(path, creds, BASE_URL) ?: getJson(path, creds, AMP_BASE_URL) ?: return false
        val data = json.optJSONArray("data") ?: return false
        if (data.length() == 0) return false
        val value = data.optJSONObject(0)?.optJSONObject("attributes")?.optInt("value", 0) ?: 0
        return value == 1
    }

    private suspend fun findCatalogSongId(
        title: String,
        artist: String,
        creds: AuthCredentials
    ): String {
        val query = listOf(title, artist).filter { it.isNotBlank() }.joinToString(" ")
        if (query.isBlank()) return ""
        val encoded = URLEncoder.encode(query, "UTF-8")
        val json = getJson("/v1/catalog/${creds.storefront}/search?term=$encoded&types=songs&limit=1", creds)
            ?: return ""
        return json.optJSONObject("results")
            ?.optJSONObject("songs")
            ?.optJSONArray("data")
            ?.optJSONObject(0)
            ?.optString("id")
            .orEmpty()
    }

    /**
     * Batch-fetches Apple Music favorite (rating == 1) status for a list of tracks
     * using both catalog song IDs and library song IDs.
     * Returns a set of matching IDs (both track.playId and track.id for favorited tracks).
     */
    suspend fun getSongsFavoriteStatuses(
        tracks: List<TrackItem>,
        creds: AuthCredentials
    ): Set<String> {
        if (tracks.isEmpty() || creds.musicUserToken.isBlank()) return emptySet()

        val catalogIds = linkedSetOf<String>()
        val libraryIds = linkedSetOf<String>()
        for (t in tracks) {
            if (t.playId.isNotBlank()) {
                if (t.playId.startsWith("i.")) libraryIds.add(t.playId) else catalogIds.add(t.playId)
            }
            if (t.id.isNotBlank()) {
                if (t.id.startsWith("i.")) libraryIds.add(t.id) else catalogIds.add(t.id)
            }
        }

        val favRawIds = mutableSetOf<String>()

        suspend fun queryBatch(resource: String, ids: List<String>) {
            for (chunk in ids.chunked(50)) {
                if (chunk.isEmpty()) continue
                val joined = chunk.joinToString(",")
                val path = "/v1/me/ratings/$resource?ids=$joined"
                val json = getJson(path, creds, BASE_URL) ?: getJson(path, creds, AMP_BASE_URL) ?: continue
                val data = json.optJSONArray("data") ?: continue
                for (i in 0 until data.length()) {
                    val obj = data.optJSONObject(i) ?: continue
                    val value = obj.optJSONObject("attributes")?.optInt("value", 0) ?: 0
                    if (value == 1) {
                        val ratedId = obj.optString("id")
                        if (ratedId.isNotBlank()) favRawIds.add(ratedId)
                    }
                }
            }
        }

        if (catalogIds.isNotEmpty()) queryBatch("songs", catalogIds.toList())
        if (libraryIds.isNotEmpty()) queryBatch("library-songs", libraryIds.toList())

        if (favRawIds.isEmpty()) return emptySet()

        // Map back so both track.id and track.playId are recognized as favorited in UI
        val result = mutableSetOf<String>()
        result.addAll(favRawIds)
        for (t in tracks) {
            if (favRawIds.contains(t.id) || favRawIds.contains(t.playId)) {
                if (t.id.isNotBlank()) result.add(t.id)
                if (t.playId.isNotBlank()) result.add(t.playId)
            }
        }
        return result
    }

    suspend fun setSongFavorite(
        songId: String,
        favorite: Boolean,
        creds: AuthCredentials
    ): Boolean {
        if (songId.isBlank()) return false
        val resource = if (songId.startsWith("i.")) "library-songs" else "songs"
        val path = "/v1/me/ratings/$resource/$songId"
        return if (favorite) {
            val payload = JSONObject().apply {
                put("type", "rating")
                put("attributes", JSONObject().apply { put("value", 1) })
            }.toString()
            executeWrite("PUT", path, payload, creds, BASE_URL) ||
                executeWrite("PUT", path, payload, creds, AMP_BASE_URL)
        } else {
            executeWrite("DELETE", path, null, creds, BASE_URL) ||
                executeWrite("DELETE", path, null, creds, AMP_BASE_URL)
        }
    }

    suspend fun getLibraryPlaylists(creds: AuthCredentials): List<MediaCardItem> {
        val json = getJson("/v1/me/library/playlists?limit=50", creds) ?: return emptyList()
        return parseCardArray(json.optJSONArray("data"), defaultType = "playlist")
    }

    suspend fun getRecentlyPlayed(creds: AuthCredentials): List<MediaCardItem> {
        val json = getJson("/v1/me/recent/played?limit=25", creds) ?: return emptyList()
        return parseCardArray(json.optJSONArray("data"), defaultType = "album")
    }

    suspend fun getLibraryArtists(creds: AuthCredentials): List<ArtistItem> {
        val json = getJson("/v1/me/library/artists?limit=50&include=catalog", creds)
            ?: getJson("/v1/me/library/artists?limit=50", creds)
            ?: return emptyList()
        return parseArtistArray(json.optJSONArray("data"))
    }

    suspend fun getArtistDetail(artist: ArtistItem, creds: AuthCredentials): ArtistDetail {
        var resolvedCatalogId = artist.catalogId
        if (resolvedCatalogId.isBlank() && artist.id.startsWith("r.")) {
            val lookup = getJson("/v1/me/library/artists/${artist.id}/catalog", creds)
            resolvedCatalogId = lookup?.optJSONArray("data")?.optJSONObject(0)?.optString("id").orEmpty()
        }

        val albums = if (resolvedCatalogId.isNotBlank()) {
            val catJson = getJson("/v1/catalog/${creds.storefront}/artists/$resolvedCatalogId/albums?limit=50", creds)
            val catAlbums = parseCardArray(catJson?.optJSONArray("data"), defaultType = "album")
            if (catAlbums.isNotEmpty()) {
                catAlbums
            } else {
                val libJson = getJson("/v1/me/library/artists/${artist.id}/albums?limit=50", creds)
                parseCardArray(libJson?.optJSONArray("data"), defaultType = "album")
            }
        } else {
            val libJson = getJson("/v1/me/library/artists/${artist.id}/albums?limit=50", creds)
            parseCardArray(libJson?.optJSONArray("data"), defaultType = "album")
        }

        val topSongs = if (resolvedCatalogId.isNotBlank()) {
            val topJson = getJson("/v1/catalog/${creds.storefront}/artists/$resolvedCatalogId/view/top-songs?limit=10", creds)
            parseTrackArray(topJson?.optJSONArray("data"))
        } else {
            emptyList()
        }

        return ArtistDetail(albums = albums, topSongs = topSongs)
    }

    suspend fun getLibraryAlbums(creds: AuthCredentials): List<MediaCardItem> {
        val json = getJson("/v1/me/library/albums?limit=100", creds) ?: return emptyList()
        return parseCardArray(json.optJSONArray("data"), defaultType = "album")
    }

    suspend fun getCatalogAlbumForLibraryAlbum(
        libraryAlbumId: String,
        creds: AuthCredentials
    ): MediaCardItem? {
        if (libraryAlbumId.isBlank()) return null
        val json = getJson("/v1/me/library/albums/$libraryAlbumId/catalog", creds) ?: return null
        return parseCardArray(json.optJSONArray("data"), defaultType = "album").firstOrNull()
    }

    suspend fun getLibrarySongs(creds: AuthCredentials): List<TrackItem> {
        val json = getJson("/v1/me/library/songs?limit=100", creds) ?: return emptyList()
        return parseTrackArray(json.optJSONArray("data"))
    }

    suspend fun getCollectionTracks(item: MediaCardItem, creds: AuthCredentials): List<TrackItem> {
        val path = when {
            item.rawType == "library-playlists" || item.id.startsWith("p.") ->
                "/v1/me/library/playlists/${item.id}/tracks?limit=100"
            item.type == "playlist" ->
                "/v1/catalog/${creds.storefront}/playlists/${item.id}/tracks?limit=100"
            item.rawType == "library-albums" || item.id.startsWith("l.") ->
                "/v1/me/library/albums/${item.id}/tracks?limit=100"
            item.type == "album" ->
                "/v1/catalog/${creds.storefront}/albums/${item.id}/tracks?limit=100"
            else -> return emptyList()
        }
        val json = getJson(path, creds) ?: return emptyList()
        return parseTrackArray(json.optJSONArray("data"))
    }

    suspend fun getSongLyrics(
        songId: String,
        title: String,
        artist: String,
        creds: AuthCredentials
    ): List<LyricLine> {
        var catalogId = songId.trim()
        if (catalogId.startsWith("i.")) {
            val lookup = getJson("/v1/me/library/songs/$catalogId/catalog", creds)
            catalogId = lookup?.optJSONArray("data")?.optJSONObject(0)?.optString("id").orEmpty()
        }
        // Fallback: resolve catalog song ID by title + artist if missing or non-numeric
        if (catalogId.isBlank() || !catalogId.all { it.isDigit() }) {
            val query = listOf(title, artist).filter { it.isNotBlank() }.joinToString(" ")
            if (query.isNotBlank()) {
                val encoded = URLEncoder.encode(query, "UTF-8")
                val searchJson = getJson("/v1/catalog/${creds.storefront}/search?term=$encoded&types=songs&limit=3", creds)
                val firstId = searchJson?.optJSONObject("results")
                    ?.optJSONObject("songs")
                    ?.optJSONArray("data")
                    ?.optJSONObject(0)
                    ?.optString("id")
                    .orEmpty()
                if (firstId.isNotBlank()) {
                    catalogId = firstId
                }
            }
        }
        if (catalogId.isBlank()) {
            Log.w(TAG, "Lyrics: unable to resolve catalogId for songId=$songId title=$title")
            return emptyList()
        }

        val lyricsPath = "/v1/catalog/${creds.storefront}/songs/$catalogId/lyrics"
        val syllablePath = "/v1/catalog/${creds.storefront}/songs/$catalogId/syllable-lyrics"

        val json = getJson(lyricsPath, creds, AMP_BASE_URL)
            ?: getJson(syllablePath, creds, AMP_BASE_URL)
            ?: getJson(lyricsPath, creds, BASE_URL)
            ?: getJson(syllablePath, creds, BASE_URL)
            ?: return emptyList()

        val ttml = json.optJSONArray("data")
            ?.optJSONObject(0)
            ?.optJSONObject("attributes")
            ?.optString("ttml")
            .orEmpty()
        if (ttml.isBlank()) {
            Log.w(TAG, "Lyrics: empty TTML for catalogId=$catalogId")
            return emptyList()
        }

        val parsed = parseTtmlLyrics(ttml)
        Log.d(TAG, "Lyrics: loaded ${parsed.size} lines for catalogId=$catalogId")
        return parsed
    }

    private fun parseTtmlLyrics(ttml: String): List<LyricLine> {
        val lines = mutableListOf<LyricLine>()
        try {
            val parser = Xml.newPullParser()
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            parser.setInput(StringReader(ttml))

            var inParagraph = false
            var currentBegin = 0.0
            var currentEnd = 0.0
            val textBuilder = StringBuilder()

            var eventType = parser.eventType
            while (eventType != XmlPullParser.END_DOCUMENT) {
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        if (parser.name.equals("p", ignoreCase = true)) {
                            inParagraph = true
                            currentBegin = parseTtmlTime(parser.getAttributeValue(null, "begin"))
                            currentEnd = parseTtmlTime(parser.getAttributeValue(null, "end"))
                            textBuilder.setLength(0)
                        }
                    }
                    XmlPullParser.TEXT -> {
                        if (inParagraph) {
                            textBuilder.append(parser.text)
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        if (parser.name.equals("p", ignoreCase = true) && inParagraph) {
                            inParagraph = false
                            val lineText = textBuilder.toString()
                                .replace(Regex("\\s+"), " ")
                                .trim()
                            if (lineText.isNotEmpty()) {
                                lines.add(
                                    LyricLine(
                                        startTimeSec = currentBegin,
                                        endTimeSec = currentEnd,
                                        text = lineText
                                    )
                                )
                            }
                        }
                    }
                }
                eventType = parser.next()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse TTML lyrics", e)
        }
        return lines
    }

    private fun parseTtmlTime(raw: String?): Double {
        if (raw.isNullOrBlank()) return 0.0
        val value = raw.trim()
        if (value.endsWith("s", ignoreCase = true)) {
            return value.dropLast(1).toDoubleOrNull() ?: 0.0
        }
        val parts = value.split(":")
        return try {
            when (parts.size) {
                3 -> parts[0].toDouble() * 3600.0 + parts[1].toDouble() * 60.0 + parts[2].toDouble()
                2 -> parts[0].toDouble() * 60.0 + parts[1].toDouble()
                1 -> parts[0].toDouble()
                else -> 0.0
            }
        } catch (_: Exception) {
            0.0
        }
    }

    suspend fun findArtistByName(artistName: String, creds: AuthCredentials): ArtistItem? {
        val cleaned = artistName.trim()
        if (cleaned.isBlank()) return null

        suspend fun queryArtist(term: String): ArtistItem? {
            val encoded = URLEncoder.encode(term, "UTF-8")
            val path = "/v1/catalog/${creds.storefront}/search?term=$encoded&types=artists&limit=5"
            val json = getJson(path, creds) ?: return null
            val list = parseArtistArray(
                json.optJSONObject("results")?.optJSONObject("artists")?.optJSONArray("data")
            )
            return list.firstOrNull { it.name.equals(term, ignoreCase = true) } ?: list.firstOrNull()
        }

        queryArtist(cleaned)?.let { return it }

        // Handle collaborations like "Artist A & Artist B" or "Artist A, Artist B"
        val primaryName = cleaned.split("&", ",", "feat.", "Feat.", "ft.", "×")
            .firstOrNull()?.trim().orEmpty()
        if (primaryName.isNotBlank() && primaryName != cleaned) {
            return queryArtist(primaryName)
        }
        return null
    }

    suspend fun findAlbumByName(
        albumName: String,
        artistName: String,
        creds: AuthCredentials
    ): MediaCardItem? {
        val cleanedAlbum = albumName.trim()
        if (cleanedAlbum.isBlank()) return null

        suspend fun queryAlbum(term: String): MediaCardItem? {
            val encoded = URLEncoder.encode(term, "UTF-8")
            val path = "/v1/catalog/${creds.storefront}/search?term=$encoded&types=albums&limit=5"
            val json = getJson(path, creds) ?: return null
            val list = parseCardArray(
                json.optJSONObject("results")?.optJSONObject("albums")?.optJSONArray("data"),
                defaultType = "album"
            )
            return list.firstOrNull {
                it.title.equals(cleanedAlbum, ignoreCase = true) &&
                    (artistName.isBlank() || it.subtitle.contains(artistName.trim(), ignoreCase = true))
            } ?: list.firstOrNull {
                it.title.equals(cleanedAlbum, ignoreCase = true)
            } ?: list.firstOrNull()
        }

        val combined = listOf(cleanedAlbum, artistName.trim()).filter { it.isNotBlank() }.joinToString(" ")
        return queryAlbum(combined) ?: if (artistName.isNotBlank()) queryAlbum(cleanedAlbum) else null
    }

    /**
     * Fetches a fresh batch of related catalog song IDs for infinite Autoplay
     * based on the last played artist/track, excluding recently played IDs.
     */
    suspend fun getAutoplayNextTracks(
        lastSongId: String,
        lastArtist: String,
        excludeIds: Set<String>,
        creds: AuthCredentials
    ): List<String> {
        if (!creds.isAuthorized) return emptyList()
        val candidates = linkedSetOf<String>()

        // 1. Artist's top songs
        if (lastArtist.isNotBlank()) {
            val artist = findArtistByName(lastArtist, creds)
            if (artist != null) {
                val detail = getArtistDetail(artist, creds)
                detail.topSongs.forEach { t ->
                    if (t.playId.isNotBlank() && !t.playId.startsWith("i.")) candidates.add(t.playId)
                }
            }
            // 2. Catalog search for related songs by artist/collaborations
            val encoded = URLEncoder.encode(lastArtist.trim(), "UTF-8")
            val searchJson = getJson(
                "/v1/catalog/${creds.storefront}/search?term=$encoded&types=songs&limit=25",
                creds
            )
            val songs = parseTrackArray(
                searchJson?.optJSONObject("results")?.optJSONObject("songs")?.optJSONArray("data")
            )
            songs.forEach { t ->
                if (t.playId.isNotBlank() && !t.playId.startsWith("i.")) candidates.add(t.playId)
            }
        }

        // 3. Fallback: mix in user's library songs if catalog search returned few results
        if (candidates.size < 8) {
            val libSongs = getLibrarySongs(creds)
            libSongs.forEach { t ->
                if (t.playId.isNotBlank() && !t.playId.startsWith("i.")) candidates.add(t.playId)
            }
        }

        val excluded = excludeIds + lastSongId
        val fresh = candidates.filterNot { excluded.contains(it) }.shuffled()
        return if (fresh.isNotEmpty()) fresh.take(25) else candidates.filterNot { it == lastSongId }.shuffled().take(25)
    }

    suspend fun searchCatalog(query: String, creds: AuthCredentials): SearchResults {
        if (query.isBlank()) return SearchResults()
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        val path = "/v1/catalog/${creds.storefront}/search?term=$encoded&types=artists,songs,albums,playlists&limit=18"
        val json = getJson(path, creds) ?: return SearchResults()
        val results = json.optJSONObject("results") ?: return SearchResults()

        val artists = parseArtistArray(results.optJSONObject("artists")?.optJSONArray("data"))
        val songs = parseTrackArray(results.optJSONObject("songs")?.optJSONArray("data"))
        val albums = parseCardArray(results.optJSONObject("albums")?.optJSONArray("data"), "album")
        val playlists = parseCardArray(results.optJSONObject("playlists")?.optJSONArray("data"), "playlist")
        return SearchResults(artists = artists, songs = songs, albums = albums, playlists = playlists)
    }

    private fun parseArtistArray(array: JSONArray?): List<ArtistItem> {
        if (array == null) return emptyList()
        val list = mutableListOf<ArtistItem>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val id = obj.optString("id")
            if (id.isBlank()) continue
            val attrs = obj.optJSONObject("attributes") ?: continue
            val name = attrs.optString("name").ifBlank { "Unknown Artist" }
            val catalogObj = obj.optJSONObject("relationships")
                ?.optJSONObject("catalog")
                ?.optJSONArray("data")
                ?.optJSONObject(0)
            val catalogId = when {
                !id.startsWith("r.") -> id
                catalogObj != null -> catalogObj.optString("id")
                else -> ""
            }
            val artworkUrl = resolveArtwork(attrs.optJSONObject("artwork"), 300)
                .ifBlank {
                    resolveArtwork(catalogObj?.optJSONObject("attributes")?.optJSONObject("artwork"), 400)
                }

            list.add(
                ArtistItem(
                    id = id,
                    catalogId = catalogId,
                    name = name,
                    artworkUrl = artworkUrl
                )
            )
        }
        return list
    }

    private fun parseCardArray(array: JSONArray?, defaultType: String): List<MediaCardItem> {
        if (array == null) return emptyList()
        val list = mutableListOf<MediaCardItem>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val id = obj.optString("id")
            if (id.isBlank()) continue
            val rawType = obj.optString("type")
            val normType = when {
                rawType.contains("playlist") -> "playlist"
                rawType.contains("album") -> "album"
                rawType.contains("station") -> "station"
                rawType.contains("song") -> "song"
                else -> defaultType
            }
            val attrs = obj.optJSONObject("attributes") ?: continue
            val title = attrs.optString("name").ifBlank { "Untitled" }
            val subtitle = attrs.optString("artistName")
                .ifBlank { attrs.optString("curatorName") }
                .ifBlank { attrs.optJSONObject("description")?.optString("short").orEmpty() }
            val artworkUrl = resolveArtwork(attrs.optJSONObject("artwork"), 300)
            val canEdit = attrs.optBoolean("canEdit", false)
            val dateAdded = attrs.optString("dateAdded")
            val lastModifiedDate = attrs.optString("lastModifiedDate")

            list.add(
                MediaCardItem(
                    id = id,
                    type = normType,
                    rawType = rawType,
                    title = title,
                    subtitle = subtitle,
                    artworkUrl = artworkUrl,
                    canEdit = canEdit,
                    dateAdded = dateAdded,
                    lastModifiedDate = lastModifiedDate
                )
            )
        }
        return list
    }

    private fun parseTrackArray(array: JSONArray?): List<TrackItem> {
        if (array == null) return emptyList()
        val list = mutableListOf<TrackItem>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val id = obj.optString("id")
            if (id.isBlank()) continue
            val attrs = obj.optJSONObject("attributes") ?: continue
            val playParams = attrs.optJSONObject("playParams")
            val catalogId = playParams?.optString("catalogId").orEmpty()
            val playId = catalogId.ifBlank { playParams?.optString("id").orEmpty() }.ifBlank { id }

            list.add(
                TrackItem(
                    id = id,
                    playId = playId,
                    title = attrs.optString("name").ifBlank { "Unknown Song" },
                    artist = attrs.optString("artistName").ifBlank { "Unknown Artist" },
                    album = attrs.optString("albumName"),
                    artworkUrl = resolveArtwork(attrs.optJSONObject("artwork"), 160),
                    durationMs = attrs.optLong("durationInMillis", 0L)
                )
            )
        }
        return list
    }

    private fun resolveArtwork(artwork: JSONObject?, size: Int): String {
        val raw = artwork?.optString("url").orEmpty()
        if (raw.isBlank()) return ""
        return raw
            .replace("{w}", size.toString())
            .replace("{h}", size.toString())
            .replace("{f}", "jpg")
    }
}
