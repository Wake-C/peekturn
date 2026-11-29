package app.peekturn.reader.reader

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.readium.r2.shared.publication.Link
import org.readium.r2.shared.util.Url
import org.readium.r2.shared.util.mediatype.MediaType
import org.robolectric.RobolectricTestRunner
import java.util.zip.ZipInputStream

@RunWith(RobolectricTestRunner::class)
class BuiltinBookContentsTest {
    @Test fun bundledContentsLinkDirectlyToTheProseAndItsSections() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val spine = mutableListOf<Link>()
        var contents: Pair<String, Url>? = null
        ZipInputStream(context.assets.open(BuiltinBook.ASSET_PATH)).use { input ->
            while (true) {
                val entry = input.nextEntry ?: break
                if (!entry.name.endsWith(".htm.html")) continue
                val href = requireNotNull(Url(entry.name))
                spine += Link(href, MediaType.XHTML)
                if (entry.name.endsWith("_58585-h-0.htm.html")) contents = input.readBytes().decodeToString() to href
            }
        }
        val (html, frontMatter) = requireNotNull(contents)
        val sections = BuiltinBook.readingContents(html, frontMatter, spine)
        assertEquals("The Coming of the Ship", sections.first().title)
        assertEquals("On Love", sections[1].title)
        assertEquals("The Farewell", sections.last().title)
        assertNotEquals(frontMatter, sections.first().url().removeFragment())
        assertTrue(sections.all { it.url().fragment != null && isSafeNavigationLink(it) })
    }
}
