package com.riniso.qvoice.ui

import com.riniso.qvoice.catalog.Catalog

/** Read-only description of the actual APK catalogue, not the inactive remote coordinator.
 * Counts are catalogue entries, not speakers, installed models or filtered results. */
internal data class BundledCatalogueStatus(val version: Int?, val packCount: Int) {
    val unavailable: Boolean get() = version == null
    companion object {
        fun from(catalogue: Catalog): BundledCatalogueStatus =
            if (catalogue.version <= 0) BundledCatalogueStatus(null, 0)
            else BundledCatalogueStatus(catalogue.version, catalogue.entries.size)
    }
}
