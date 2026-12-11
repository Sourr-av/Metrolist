package com.metrolist.shared.api.artwork

import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSString

@OptIn(ExperimentalForeignApi::class)
@Suppress("CAST_NEVER_SUCCEEDS")
internal actual fun decomposeAppleArtistName(name: String): String = (name as NSString).decomposedStringWithCanonicalMapping
