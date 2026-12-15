package com.riniso.qvoice.catalog

import com.riniso.qvoice.ui.BundledCatalogueStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class BundledCatalogueStatusTest {
    private val asset = listOf(File("src/main/assets/catalog.json"), File("app/src/main/assets/catalog.json"))
        .first { it.isFile }
    private fun bundled() = RemoteCatalogueSchema.parseUntrusted(asset.readBytes()).catalogue

    @Test fun actualCatalogueReportsVersionAndPackCount() {
        val catalog = bundled()
        val view = BundledCatalogueStatus.from(catalog)
        assertEquals(catalog.version, view.version)
        assertEquals(catalog.entries.size, view.packCount)
        assertFalse(view.unavailable)
    }

    @Test fun unreadableCatalogueDoesNotInventVersion() {
        val view = BundledCatalogueStatus.from(Catalog.EMPTY)
        assertEquals(null, view.version)
        assertEquals(0, view.packCount)
        assertTrue(view.unavailable)
    }

    @Test fun validEmptyCatalogueIsNotAReadFailure() {
        val view = BundledCatalogueStatus.from(Catalog(3, emptyList()))
        assertEquals(3, view.version)
        assertEquals(0, view.packCount)
        assertFalse(view.unavailable)
    }

    @Test fun countsPacksNotSpeakers() {
        val pack = bundled().entries.first { it.manifest.speakers.size > 1 }
        assertEquals(1, BundledCatalogueStatus.from(Catalog(5, listOf(pack))).packCount)
    }

    @Test fun invalidVersionCannotAppearAsAvailable() {
        val view = BundledCatalogueStatus.from(Catalog(-1, bundled().entries))
        assertTrue(view.unavailable)
        assertEquals(0, view.packCount)
    }
}
