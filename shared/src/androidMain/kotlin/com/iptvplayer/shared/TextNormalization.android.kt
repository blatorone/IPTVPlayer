package com.iptvplayer.shared

import java.text.Normalizer

actual fun normalizeCompatibility(text: String): String = Normalizer.normalize(text, Normalizer.Form.NFKC)
