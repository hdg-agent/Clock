package com.hdg.clock.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TimerDigitsInputTest {

    @Test
    fun `initial input is zero`() {
        val input = TimerDigitsInput()
        assertTrue(input.isZero)
        assertEquals(0L, input.durationMillis)
        assertEquals(0, input.hours)
        assertEquals(0, input.minutes)
        assertEquals(0, input.seconds)
    }

    @Test
    fun `leading zero is ignored when empty`() {
        val input = TimerDigitsInput().appendDigit('0').appendDoubleZero()
        assertTrue(input.isZero)
    }

    @Test
    fun `digits fill right to left and compute duration`() {
        val input = TimerDigitsInput()
            .appendDigit('1')
            .appendDigit('2')
            .appendDigit('3')
            .appendDigit('4')
            .appendDigit('5')
        assertFalse(input.isZero)
        assertEquals(1, input.hours)
        assertEquals(23, input.minutes)
        assertEquals(45, input.seconds)
        assertEquals((1 * 3600L + 23 * 60L + 45L) * 1000L, input.durationMillis)
    }

    @Test
    fun `double zero and backspace work correctly`() {
        val input = TimerDigitsInput()
            .appendDigit('5')
            .appendDoubleZero()
        assertEquals(5, input.minutes)
        assertEquals(0, input.seconds)
        assertEquals(300_000L, input.durationMillis)

        val popped = input.backspace()
        assertEquals(50, popped.seconds)
        assertEquals(50_000L, popped.durationMillis)
    }

    @Test
    fun `max six digits ignores seventh digit`() {
        val input = TimerDigitsInput("123456").appendDigit('9')
        assertEquals("123456", input.digits)
    }
}
