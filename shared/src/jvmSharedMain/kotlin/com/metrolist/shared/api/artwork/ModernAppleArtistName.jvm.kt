package com.metrolist.shared.api.artwork

import java.text.Normalizer

internal actual fun decomposeAppleArtistName(name: String): String = Normalizer.normalize(name, Normalizer.Form.NFD)
