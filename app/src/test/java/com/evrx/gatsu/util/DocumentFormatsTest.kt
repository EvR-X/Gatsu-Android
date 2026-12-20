package com.evrx.gatsu.util

import org.junit.Assert.assertEquals
import org.junit.Test

class DocumentFormatsTest {
    @Test
    fun detectsPdf() {
        assertEquals(DocumentKind.PDF, detectKind("manual.pdf", "application/pdf"))
    }

    @Test
    fun detectsEpub() {
        assertEquals(DocumentKind.EPUB, detectKind("book.epub", "application/epub+zip"))
    }

    @Test
    fun detectsImageByMime() {
        assertEquals(DocumentKind.IMAGE, detectKind("photo", "image/jpeg"))
    }

    @Test
    fun detectsOpenDocumentFormats() {
        assertEquals(DocumentKind.ODT, detectKind("notes.odt", null))
        assertEquals(DocumentKind.ODS, detectKind("budget.ods", null))
        assertEquals(DocumentKind.ODP, detectKind("slides.odp", null))
    }

    @Test
    fun detectsLegacyOfficeAndSvg() {
        assertEquals(DocumentKind.DOC, detectKind("report.doc", null))
        assertEquals(DocumentKind.XLS, detectKind("budget.xls", null))
        assertEquals(DocumentKind.PPT, detectKind("slides.ppt", null))
        assertEquals(DocumentKind.IMAGE, detectKind("cover.svg", null))
    }
}
