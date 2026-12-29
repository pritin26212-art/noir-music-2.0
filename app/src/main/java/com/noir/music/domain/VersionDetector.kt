package com.noir.music.domain

import com.noir.music.data.local.TrackVersion

object VersionDetector {
    private val rules: List<Pair<Regex, TrackVersion>> = listOf(
        Regex("""\b(instrumental|minus|karaoke)\b""", RegexOption.IGNORE_CASE) to TrackVersion.INSTRUMENTAL,
        Regex("""\b(acoustic|unplugged)\b""", RegexOption.IGNORE_CASE) to TrackVersion.ACOUSTIC,
        Regex("""\b(live|concert|mtv unplugged)\b""", RegexOption.IGNORE_CASE) to TrackVersion.LIVE,
        Regex("""\b(remix|rmx|edit|flip|bootleg|vip)\b""", RegexOption.IGNORE_CASE) to TrackVersion.REMIX,
        Regex("""\b(remaster|remastered|20\d\d remaster)\b""", RegexOption.IGNORE_CASE) to TrackVersion.REMASTERED,
        Regex("""\b(explicit|uncensored|dirty)\b""", RegexOption.IGNORE_CASE) to TrackVersion.EXPLICIT,
        Regex("""\b(clean|radio edit|censored)\b""", RegexOption.IGNORE_CASE) to TrackVersion.CLEAN
    )

    fun detect(title: String, album: String? = null): TrackVersion {
        val haystack = buildString {
            append(title)
            if (!album.isNullOrBlank()) {
                append(' ')
                append(album)
            }
        }
        return rules.firstOrNull { (regex, _) -> regex.containsMatchIn(haystack) }?.second
            ?: TrackVersion.ORIGINAL
    }

    fun canonicalKey(title: String, artist: String): String {
        val cleanTitle = title
            .replace(Regex("""[\(\[].*?[\)\]]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
            .lowercase()
        val cleanArtist = artist.trim().lowercase()
        return "$cleanArtist::$cleanTitle"
    }
}
