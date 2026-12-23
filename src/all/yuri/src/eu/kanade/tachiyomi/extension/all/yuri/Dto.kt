package eu.kanade.tachiyomi.extension.all.yuri

import keiyoushi.source.model.SChapter
import keiyoushi.source.model.SManga
import keiyoushi.utils.escapeMarkdown
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
class MangaDto(
    private val url: String,
    private val title: String,
    private val author: String?,
    private val artist: String?,
    private val description: String?,
    private val genre: String?,
    private val status: Int = 0,
    @SerialName("thumbnail_url") private val thumbnailUrl: String?,
    private val chapters: List<ChapterDto> = emptyList(),
) {
    fun toSManga(baseUrl: String) = SManga(
        url = url,
        title = title,
        author = author,
        artist = artist,
        description = description?.escapeMarkdown(),
        genres = genre?.split(", ").orEmpty(),
        status = when (status) {
            1 -> SManga.Status.ONGOING
            2 -> SManga.Status.COMPLETED
            else -> SManga.Status.UNKNOWN
        },
        thumbnailUrl = thumbnailUrl?.let { baseUrl + it },
    )

    fun toSChapterList() = chapters.map { it.toSChapter() }
}

@Serializable
class ChapterDto(
    private val url: String,
    private val title: String,
    private val date: Long = 0,
    private val number: Double = -1.0,
    private val scanlator: String?,
) {
    fun toSChapter() = SChapter(
        url = url,
        name = title,
        dateUpload = date,
        // The site sends -1 when the number is only in the title
        number = number.takeIf { it >= 0 } ?: Double.NaN,
        scanlators = listOfNotNull(scanlator?.ifBlank { null }),
    )
}

@Serializable
class PageListDto(
    val files: List<String>,
)
