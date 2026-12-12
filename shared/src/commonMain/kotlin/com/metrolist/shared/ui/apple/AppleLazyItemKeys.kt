package com.metrolist.shared.ui.apple

/** Identity follows the item across insertions; the ordinal only distinguishes true duplicates. */
internal fun <T> List<T>.appleLazyItemKeys(identity: (T) -> String): List<String> {
    val occurrences = mutableMapOf<String, Int>()
    return map { item ->
        val id = identity(item)
        val occurrence = occurrences[id] ?: 0
        occurrences[id] = occurrence + 1
        "$id:$occurrence"
    }
}
