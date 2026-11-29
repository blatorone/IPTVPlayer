package com.iptvplayer.shared.data

import kotlinx.datetime.LocalDate

// A saved portal with its channel list, categories, catalogue pages and guide choice, shared by
// Android and iOS (moved from PortalStorage.kt; the expiry is a kotlinx.datetime date now).

class SavedPortal(
    val address: String,
    val mac: String,
    val channels: List<StalkerChannel>,
    val genres: Map<String, String>,
    val catalogs: Map<PortalSection, PortalCatalog>,
    val epgChannelIds: Set<String> = emptySet(),
    val subscriptionExpiry: LocalDate? = null,
    val enabled: Boolean = true,
    val reachable: Boolean? = null,
    /** True only when the app disabled the source after an unsuccessful check. */
    val autoDisabled: Boolean = false
) {
    val identity: String by lazy {
        sha256Hex("$address\n${normalizePortalMac(mac)}".encodeToByteArray())
    }
}
