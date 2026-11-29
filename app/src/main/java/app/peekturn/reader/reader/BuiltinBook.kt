package app.peekturn.reader.reader

import org.jsoup.Jsoup
import org.readium.r2.shared.publication.Link
import org.readium.r2.shared.publication.Publication
import org.readium.r2.shared.util.Url
import org.readium.r2.shared.util.getOrElse
import org.readium.r2.shared.util.mediatype.MediaType

/** The public-domain book copied into a fresh library once, then owned by the reader like any import. */
internal object BuiltinBook {
    const val ASSET_PATH = "books/the-prophet.epub"
    const val TITLE = "The Prophet"
    const val AUTHOR = "Kahlil Gibran"

    // This edition's EPUB navigation lists front matter and one body heading. Its own
    // document contents lists the individual sections, with links to their original anchors.
    suspend fun readingContents(publication: Publication): List<Link> {
        if (publication.metadata.identifier != "http://www.gutenberg.org/58585") return emptyList()
        val frontMatter = publication.readingOrder.firstOrNull {
            it.url().toString().endsWith("_58585-h-0.htm.html")
        } ?: return emptyList()
        val page = publication.get(frontMatter) ?: return emptyList()
        val length = page.length().getOrElse { return emptyList() }
            ?.takeIf { it in 1..65_536 } ?: return emptyList()
        val bytes = page.read(0L until length).getOrElse { return emptyList() }
        return readingContents(bytes.decodeToString(), frontMatter.url(), publication.readingOrder)
    }

    internal fun readingContents(html: String, frontMatter: Url, readingOrder: List<Link>): List<Link> {
        val resources = readingOrder.mapTo(mutableSetOf()) { it.url().removeFragment() }
        return Jsoup.parse(html).select("#pgepubid00004 + table a[href]").mapNotNull { anchor ->
            val target = Url(anchor.attr("href"))?.let(frontMatter::resolve) ?: return@mapNotNull null
            if (target.removeFragment() !in resources || !isSafeNavigationUrl(target)) return@mapNotNull null
            val title = anchor.text().takeIf { it.isNotBlank() } ?: return@mapNotNull null
            Link(target, MediaType.XHTML, title = title)
        }
    }
}
