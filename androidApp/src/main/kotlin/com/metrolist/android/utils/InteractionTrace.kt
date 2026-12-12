package com.metrolist.android.utils

import android.os.Trace
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.layout.layout
import com.metrolist.android.BuildConfig

internal inline fun <T> traceInteractionWork(name: String, block: () -> T): T {
    if (!BuildConfig.DEBUG) return block()
    Trace.beginSection(name)
    return try {
        block()
    } finally {
        Trace.endSection()
    }
}

// These sections measure CPU recording/measurement, not RenderThread or GPU completion.
internal fun Modifier.traceInteractionRendering(name: String): Modifier {
    if (!BuildConfig.DEBUG) return this
    return layout { measurable, constraints ->
        val placeable = traceInteractionWork("$name.measure") { measurable.measure(constraints) }
        layout(placeable.width, placeable.height) {
            traceInteractionWork("$name.place") { placeable.placeRelative(0, 0) }
        }
    }.drawWithContent {
        traceInteractionWork("$name.draw") { drawContent() }
    }
}
