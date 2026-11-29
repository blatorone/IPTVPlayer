package com.iptvplayer.app

import com.iptvplayer.shared.data.*

// The parsed channel descriptions are kept in a file (moved here from LiveChannelCatalogue.kt,
// which is shared now); same file format and behaviour as before.

internal fun loadChannelDescriptions(file: java.io.File, version: String) {
    if (!file.exists()) return
    runCatching {
        file.bufferedReader(Charsets.UTF_8).useLines { lines -> importChannelDescriptions(lines, version) }
    }
}

internal fun saveChannelDescriptions(file: java.io.File, version: String) {
    if (!channelDescriptionsChanged()) return
    runCatching {
        val lines = exportChannelDescriptions(version)
        val temporary = java.io.File(file.path + ".tmp")
        temporary.bufferedWriter(Charsets.UTF_8).use { writer ->
            for (line in lines) {
                writer.write(line)
                writer.write("\n")
            }
        }
        if (!temporary.renameTo(file)) {
            file.delete()
            temporary.renameTo(file)
        }
    }
}
