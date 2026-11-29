package app.peekturn.reader.webimport

import app.peekturn.reader.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WebImportPageStateTest {
    @Test fun lateArticleProbeCannotEnableFailedNavigation() {
        val notFound = ImportUi(title = "404 | NASA Space Place")
            .pageFailed(R.string.web_import_error_page, canReload = false)

        val afterProbe = notFound.pageInspected(CaptureDecision.Import)

        assertEquals(R.string.web_import_error_page, afterProbe.status)
        assertNull(afterProbe.action)
    }

    @Test fun transportFailureOffersReloadUntilANewPageIsInspected() {
        val failed = ImportUi().pageFailed(R.string.web_import_load_failed, canReload = true)

        assertEquals(ImportPageAction.Reload, failed.pageInspected(CaptureDecision.Import).action)
        assertEquals(ImportPageAction.Import, ImportUi().pageInspected(CaptureDecision.Import).action)
    }

    @Test fun unconfirmedArticleOffersCheckInsteadOfImport() {
        val preview = ImportUi().pageInspected(CaptureDecision.Refuse(CaptureRefusal.PREVIEW_ONLY))

        assertEquals(R.string.web_import_preview_only, preview.status)
        assertEquals(ImportPageAction.Check, preview.action)
    }
}
