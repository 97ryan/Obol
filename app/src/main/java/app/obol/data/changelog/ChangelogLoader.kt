package app.obol.data.changelog

import android.content.Context
import app.obol.R
import app.obol.domain.model.ChangelogEntry
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class ChangelogDto(
    val version: String,
    val date: String,
    val title: String,
    val highlights: List<String>
)

object ChangelogParser {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    fun parse(rawJson: String): List<ChangelogEntry> {
        val dtos = json.decodeFromString<List<ChangelogDto>>(rawJson)
        return dtos.map { dto ->
            ChangelogEntry(
                version = dto.version,
                date = dto.date,
                title = dto.title,
                highlights = dto.highlights
            )
        }
    }
}

class ChangelogLoader(private val context: Context) {
    fun loadEntries(): List<ChangelogEntry> {
        return runCatching {
            val raw = context.resources.openRawResource(R.raw.changelog)
                .bufferedReader()
                .use { it.readText() }
            ChangelogParser.parse(raw)
        }.getOrDefault(emptyList())
    }
}
