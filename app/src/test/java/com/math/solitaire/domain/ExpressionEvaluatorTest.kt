package com.math.solitaire.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExpressionEvaluatorTest {

    @Test
    fun basicOperations() {
        assertEquals(10, ExpressionEvaluator.evaluate("4 + 6"))
        assertEquals(10, ExpressionEvaluator.evaluate("12 − 2"))
        assertEquals(12, ExpressionEvaluator.evaluate("6 × 2"))
        assertEquals(3, ExpressionEvaluator.evaluate("12 ÷ 4"))
        assertEquals(11, ExpressionEvaluator.evaluate("1 + 5 + 5"))
    }

    @Test
    fun parenthesesPowersAndRoots() {
        assertEquals(14, ExpressionEvaluator.evaluate("(3 + 4) × 2"))
        assertEquals(25, ExpressionEvaluator.evaluate("5²"))
        assertEquals(27, ExpressionEvaluator.evaluate("3³"))
        assertEquals(12, ExpressionEvaluator.evaluate("√144"))
    }

    @Test
    fun invalidInputReturnsNull() {
        assertNull(ExpressionEvaluator.evaluate("7 ÷ 2"))
        assertNull(ExpressionEvaluator.evaluate("JOKER"))
        assertNull(ExpressionEvaluator.evaluate(""))
    }
}
