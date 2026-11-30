package app.peekturn.reader.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import app.peekturn.reader.model.Book
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w400dp-h850dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LibrarySearchDesignTest {
    @get:Rule val compose = createComposeRule()
    private val books = listOf(
        Book(1, "The Prophet", "Kahlil Gibran", "/book.epub", lastReadAt = 100),
        Book(2, "Another book", "Other author", "/other.epub")
    )

    private fun show(items: List<Book> = books) {
        compose.setContent { PeekturnTheme {
            Box(Modifier.size(360.dp, 720.dp)) {
                LibraryScreen(items, {}, {}, {}, {})
            }
        } }
    }

    @Test fun searchFocusesDirectlyAndMatchesTheAuthorWithoutDuplicatingTheCurrentBook() {
        show()
        compose.onAllNodesWithText("The Prophet").assertCountEquals(1)
        compose.onNodeWithContentDescription("Search by title or author").performClick()
        compose.onNode(hasSetTextAction()).assertIsFocused().performTextInput("Kahlil")
        compose.onNodeWithText("1 book").assertIsDisplayed()
        compose.onAllNodesWithText("The Prophet").assertCountEquals(1)
        compose.onNodeWithText("Another book").assertDoesNotExist()
        compose.onNodeWithContentDescription("Clear search").performClick()
        compose.onNodeWithText("2 books").assertIsDisplayed()
        compose.onNodeWithText("Another book").assertIsDisplayed()
    }

    @Test fun emptyFilterAndMissingSearchHaveAnExplicitNonDestructiveWayBack() {
        show()
        compose.onNodeWithText("Finished").performClick()
        compose.onNodeWithText("No matching books").assertIsDisplayed()
        compose.onNodeWithText("Show all books").performClick()
        compose.onNodeWithText("The Prophet").assertIsDisplayed()
        compose.onNodeWithContentDescription("Search by title or author").performClick()
        compose.onNode(hasSetTextAction()).performTextInput("missing")
        compose.onNodeWithText("0 books").assertIsDisplayed()
        compose.onNodeWithText("Show all books").performClick()
        compose.onNodeWithText("2 books").assertIsDisplayed()
        compose.onAllNodesWithText("The Prophet").assertCountEquals(1)
    }

    @Test fun restoredSearchKeepsItsQueryAndVisibleBookWithoutRequestingTheField() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent { PeekturnTheme {
            Box(Modifier.size(360.dp, 720.dp)) { LibraryScreen(books, {}, {}, {}, {}) }
        } }
        compose.onNodeWithContentDescription("Search by title or author").performClick()
        compose.onNode(hasSetTextAction()).performTextInput("Prophet")
        restoration.emulateSavedInstanceStateRestore()
        compose.onNode(hasSetTextAction()).assertTextContains("Prophet").assertIsNotFocused()
        compose.onNodeWithText("The Prophet").assertIsDisplayed()
        compose.onNodeWithText("1 book").assertIsDisplayed()
    }

    @Test fun searchAndShelfKeepIndependentScrollPositions() {
        val many = (0 until 40).map { Book(it.toLong(), "Book %02d".format(it), "Author", "/$it.epub") }
        show(many)
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(21)
        compose.onNodeWithText("Book 20").assertIsDisplayed()
        compose.onNodeWithContentDescription("Search by title or author").performClick()
        compose.onNode(hasSetTextAction()).performTextInput("Book 00")
        compose.onNode(hasText("Book 00") and !hasSetTextAction()).assertIsDisplayed()
        compose.onNodeWithContentDescription("Close search").performClick()
        compose.onNodeWithText("Book 20").assertIsDisplayed()
    }
}
