package com.slouka.app.practice

internal enum class ReviewGrade(val value: Int) {
    AGAIN(1),
    HARD(2),
    GOOD(4),
    EASY(5);

    val isSuccessful: Boolean get() = this == GOOD || this == EASY

    companion object {
        fun fromValue(value: Int): ReviewGrade = entries.first { it.value == value }
    }
}
