package com.noir.music.network

import com.noir.music.data.local.TrackEntity
import com.noir.music.data.local.TrackVersion
import com.noir.music.domain.VersionDetector
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

enum class AvailabilityStatus(val label: String) {
    CAN_PLAY("Можно слушать"),
    OPEN_SOURCE("Открыть источник"),
    NO_AUDIO("Нет аудио"),
    REPLACEMENT_FOUND("Найдена замена")
}

data class GlobalSearchResult(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val source: String,
    val version: TrackVersion,
    val status: AvailabilityStatus,
    val localTrack: TrackEntity? = null,
    val externalUrl: String? = null
)

class MusicBrainzSearchClient(private val httpClient: OkHttpClient = OkHttpClient()) {
    suspend fun search(query: String, localTracks: List<TrackEntity>): List<GlobalSearchResult> =
        withContext(Dispatchers.IO) {
            val trimmed = query.trim()
            if (trimmed.isEmpty()) return@withContext emptyList()
            val encoded = URLEncoder.encode(trimmed, "UTF-8")
            val url = "https://musicbrainz.org/ws/2/recording/?query=$encoded&fmt=json&limit=20"
            val request = Request.Builder().url(url).header("User-Agent", "NOIR-MUSIC/0.1 (noir-music-android)").build()
            val body = httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext emptyList()
                response.body?.string().orEmpty()
            }
            if (body.isBlank()) return@withContext emptyList()
            val recordings = JSONObject(body).optJSONArray("recordings") ?: return@withContext emptyList()
            buildList {
                for (i in 0 until recordings.length()) {
                    val item = recordings.optJSONObject(i) ?: continue
                    val mbid = item.optString("id")
                    val title = item.optString("title", "Unknown")
                    val artist = item.optJSONArray("artist-credit")?.optJSONObject(0)?.optString("name")
                        ?.takeIf { it.isNotBlank() } ?: "Unknown Artist"
                    val album = item.optJSONArray("releases")?.optJSONObject(0)?.optString("title")
                        ?.takeIf { it.isNotBlank() } ?: "Single / Catalog"
                    val version = VersionDetector.detect(title, album)
                    val key = VersionDetector.canonicalKey(title, artist)
                    val exactLocal = localTracks.firstOrNull {
                        VersionDetector.canonicalKey(it.title, it.artist) == key && it.version == version
                    }
                    val replacementLocal = if (exactLocal == null) {
                        localTracks.firstOrNull { VersionDetector.canonicalKey(it.title, it.artist) == key }
                    } else null
                    val (status, localMatch) = when {
                        exactLocal != null -> AvailabilityStatus.CAN_PLAY to exactLocal
                        replacementLocal != null -> AvailabilityStatus.REPLACEMENT_FOUND to replacementLocal
                        else -> AvailabilityStatus.NO_AUDIO to null
                    }
                    add(
                        GlobalSearchResult(
                            id = "mb:$mbid",
                            title = title,
                            artist = artist,
                            album = album,
                            source = if (localMatch != null) "Local + MusicBrainz" else "MusicBrainz",
                            version = version,
                            status = status,
                            localTrack = localMatch,
                            externalUrl = if (mbid.isNotBlank()) "https://musicbrainz.org/recording/$mbid" else null
                        )
                    )
                }
            }
        }
}
