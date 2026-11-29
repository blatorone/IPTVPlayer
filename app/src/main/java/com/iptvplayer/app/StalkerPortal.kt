package com.iptvplayer.app

import com.iptvplayer.shared.data.*
import kotlinx.datetime.toJavaLocalDate

// The portal client moved to the shared code (shared/data/StalkerPortal.kt). Android keeps its
// import status (with Android text ids) and java.time dates for its callers.

internal sealed interface ImportStatus {
    data object Loading : ImportStatus
    data object Failed : ImportStatus
    data class Progress(val loaded: Int, val total: Int?) : ImportStatus
    data class Count(val value: Int) : ImportStatus
    data class Loaded(val value: Int) : ImportStatus
    data class Partial(val value: Int) : ImportStatus
    data class Error(val message: Int) : ImportStatus
}

internal fun parsePortalExpiry(value: String?): java.time.LocalDate? =
    com.iptvplayer.shared.data.parsePortalExpiry(value)?.toJavaLocalDate()

internal fun parseSparklePortalDate(value: String?): java.time.LocalDate? =
    com.iptvplayer.shared.data.parseSparklePortalDate(value)?.toJavaLocalDate()

/** The end of the subscription (java.time, as the Android code uses it). */
internal suspend fun StalkerPortal.loadSubscriptionExpiryDate(token: String): java.time.LocalDate? =
    loadSubscriptionExpiry(token)?.toJavaLocalDate()
