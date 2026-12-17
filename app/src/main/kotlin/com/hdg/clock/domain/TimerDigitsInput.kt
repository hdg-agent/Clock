package com.hdg.clock.domain

private const val MINUTES_START_INDEX = 2
private const val SECONDS_START_INDEX = 4
private const val MAX_DIGITS = 6
private const val DIGIT_BASE = 10
private const val TWO_DIGITS_BASE = 100
private const val SECONDS_PER_MINUTE = 60L
private const val SECONDS_PER_HOUR = 3600L
private const val MILLIS_PER_SECOND = 1000L

data class TimerDigitsInput(
    val digits: String = "",
) {
    val hours: Int
        get() = paddedDigits().substring(0, MINUTES_START_INDEX).toInt()

    val minutes: Int
        get() = paddedDigits().substring(MINUTES_START_INDEX, SECONDS_START_INDEX).toInt()

    val seconds: Int
        get() = paddedDigits().substring(SECONDS_START_INDEX, MAX_DIGITS).toInt()

    val durationMillis: Long
        get() {
            val totalSeconds = hours * SECONDS_PER_HOUR +
                minutes * SECONDS_PER_MINUTE +
                seconds
            return totalSeconds * MILLIS_PER_SECOND
        }

    val isZero: Boolean
        get() = digits.isEmpty()

    fun appendDigit(digit: Char): TimerDigitsInput {
        if (!digit.isDigit()) return this
        if (digits.isEmpty() && digit == '0') return this
        if (digits.length >= MAX_DIGITS) return this
        return TimerDigitsInput(digits + digit)
    }

    fun appendDoubleZero(): TimerDigitsInput {
        if (digits.isEmpty()) return this
        val next = (digits + "00").take(MAX_DIGITS)
        return TimerDigitsInput(next)
    }

    fun backspace(): TimerDigitsInput {
        if (digits.isEmpty()) return this
        return TimerDigitsInput(digits.dropLast(1))
    }

    private fun paddedDigits(): String = digits.padStart(MAX_DIGITS, '0')

    companion object {
        fun fromMillis(millis: Long): TimerDigitsInput {
            val totalSeconds = (millis / MILLIS_PER_SECOND).coerceAtLeast(0L)
            if (totalSeconds == 0L) return TimerDigitsInput()
            val h = (totalSeconds / SECONDS_PER_HOUR).coerceAtMost(TWO_DIGITS_BASE - 1L)
            val m = (totalSeconds % SECONDS_PER_HOUR) / SECONDS_PER_MINUTE
            val s = totalSeconds % SECONDS_PER_MINUTE
            val raw = (h * TWO_DIGITS_BASE * TWO_DIGITS_BASE + m * TWO_DIGITS_BASE + s).toString()
            return TimerDigitsInput(raw.trimStart('0'))
        }

        fun formatPart(value: Int): String = value.toString().padStart(2, '0')

        fun digitBase(): Int = DIGIT_BASE
    }
}
