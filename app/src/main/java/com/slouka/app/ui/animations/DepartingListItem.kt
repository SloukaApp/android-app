package com.slouka.app.ui.animations

internal fun <T> List<T>.retainDepartingItem(previous: List<T>, id: String?, itemId: (T) -> String): List<T> {
    if (id == null || this.any { itemId(it) == id }) return this

    val index = previous.indexOfFirst { itemId(it) == id }
    if (index < 0) return this

    return this.toMutableList().apply { add(index.coerceAtMost(size), previous[index]) }
}
