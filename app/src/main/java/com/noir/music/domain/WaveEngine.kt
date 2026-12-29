package com.noir.music.domain

import com.noir.music.data.local.TrackEntity
import com.noir.music.data.local.TrackVersion

object WaveEngine {
    fun buildQueue(tracks: List<TrackEntity>, autoMode: Boolean, manualPrompt: String, limit: Int = 50): List<TrackEntity> {
        if (tracks.isEmpty()) return emptyList()
        if (autoMode) {
            return tracks.sortedWith(
                compareByDescending<TrackEntity> { if (it.isFavorite) 1 else 0 }
                    .thenByDescending { it.playCount }
                    .thenBy { it.title }
            ).take(limit)
        }
        val keywords = manualPrompt.lowercase().split(Regex("""[\s,.;:!?]+""")).filter { it.length >= 3 }
        val targetVersions = buildSet {
            if ("акуст" in keywords || "спокой" in keywords) add(TrackVersion.ACOUSTIC)
            if ("ремикс" in keywords || "remix" in keywords || "бас" in keywords || "электр" in keywords) add(TrackVersion.REMIX)
            if ("жив" in keywords || "live" in keywords) add(TrackVersion.LIVE)
            if ("инструмент" in keywords) add(TrackVersion.INSTRUMENTAL)
        }
        return tracks.sortedByDescending { track ->
            var score = 0
            if (track.isFavorite) score += 3
            score += track.playCount.coerceAtMost(5)
            if (track.version in targetVersions) score += 10
            val text = "${track.title} ${track.artist} ${track.album}".lowercase()
            if (keywords.any { it in text }) score += 6
            score
        }.take(limit)
    }
}
