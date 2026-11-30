package com.iptvplayer.app

import android.content.Context
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MediaSource
import com.iptvplayer.shared.data.UserAgents

/**
 * The player's connections carry the User-Agent of the stream's source (or the general one); without
 * one set, they stay as before (the system default).
 */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
internal fun userAgentMediaSourceFactory(context: Context): MediaSource.Factory {
    val http = DefaultHttpDataSource.Factory()
    val resolving = ResolvingDataSource.Factory(DefaultDataSource.Factory(context, http)) { spec ->
        UserAgents.forUrl(spec.uri.toString())?.let { spec.withAdditionalHeaders(mapOf("User-Agent" to it)) } ?: spec
    }
    return DefaultMediaSourceFactory(resolving)
}
