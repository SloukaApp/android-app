package com.slouka.app.ui.hints

internal data class HintsViewState(
    val enabled: Boolean = true,
    val seen: Set<String> = emptySet(),
    val active: FeatureHint? = null
) {
    fun offer(hint: FeatureHint): HintsViewState {
        if (!this.enabled || this.active != null || hint.name in this.seen) return this
        return this.copy(active = hint, seen = this.seen + hint.name)
    }

    fun discover(hint: FeatureHint): HintsViewState =
        this.copy(active = this.active?.takeUnless { it == hint }, seen = this.seen + hint.name)
}
