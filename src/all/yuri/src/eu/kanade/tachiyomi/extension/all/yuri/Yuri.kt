package eu.kanade.tachiyomi.extension.all.yuri

import eu.kanade.tachiyomi.source.model.FilterList
import keiyoushi.annotation.Source
import keiyoushi.network.Fetch
import keiyoushi.network.get
import keiyoushi.source.KeiSource
import keiyoushi.source.model.MangasPage
import keiyoushi.source.model.Page
import keiyoushi.source.model.SChapter
import keiyoushi.source.model.SManga
import keiyoushi.source.model.SMangaUpdate
import keiyoushi.utils.parseAs
import kotlinx.serialization.json.JsonObject
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl

@Source
abstract class Yuri : KeiSource() {

    override val supportsLatest = false

    override suspend fun getPopularMangaList(page: Int): MangasPage = paginate(fetchCatalogue(), page)

    override suspend fun getLatestMangaList(page: Int): MangasPage = throw UnsupportedOperationException()

    override suspend fun getSearchMangaList(page: Int, query: String, filters: FilterList): MangasPage {
        val (exclude, include) = termRegex.findAll(query.lowercase())
            .map { it.value }
            .partition { it.startsWith("-") }
        val included = include.map { it.unquote() }.filter { it.isNotEmpty() }
        val excluded = exclude.map { it.drop(1).unquote() }.filter { it.isNotEmpty() }

        // Terms match any part of an entry, including its aliases and genres
        val matches = fetchCatalogue().filter { entry ->
            val text = entry.toString()
            included.all { text.contains(it, true) } && excluded.none { text.contains(it, true) }
        }

        return paginate(matches, page)
    }

    override suspend fun getMangaByUrl(url: HttpUrl): SManga? {
        if (url.host != baseUrl.toHttpUrl().host) return null
        val (type, id) = url.pathSegments.takeIf { it.size >= 2 } ?: return null
        if (type != "series" && type != "multi") return null
        return fetchManga("/$type/$id").toSManga(baseUrl)
    }

    override suspend fun getMangaUpdate(
        manga: SManga,
        chapters: List<SChapter>,
        fetchDetails: Boolean,
        fetchChapters: Boolean,
    ): SMangaUpdate {
        val dto = fetchManga(manga.url)
        return SMangaUpdate(dto.toSManga(baseUrl), dto.toSChapterList())
    }

    override suspend fun getPageList(chapter: SChapter): List<Page> = client.get("$baseUrl/api${chapter.url}", Fetch.XHR)
        .parseAs<PageListDto>()
        .files
        .mapIndexed { index, file -> Page(index, imageUrl = baseUrl + file) }

    private suspend fun fetchCatalogue() = client.get("$baseUrl/api/all.json", Fetch.XHR).parseAs<List<JsonObject>>()

    private suspend fun fetchManga(path: String) = client.get("$baseUrl/api$path", Fetch.XHR).parseAs<MangaDto>()

    private fun paginate(entries: List<JsonObject>, page: Int): MangasPage {
        val mangas = entries.drop((page - 1) * PAGE_SIZE)
            .take(PAGE_SIZE)
            .map { it.parseAs<MangaDto>().toSManga(baseUrl) }

        return MangasPage(mangas, entries.size > page * PAGE_SIZE)
    }

    private fun String.unquote() = removeSurrounding("\"").replace("\\\"", "\"")

    private val termRegex = Regex("""-?(?:"(?:\\.|[^"\\])*"|[^ ]+)""")

    companion object {
        private const val PAGE_SIZE = 32
    }
}
