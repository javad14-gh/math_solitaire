package com.math.solitaire.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OperationMixTest {

    private val generator = LevelGenerator()

    /** symbol on the card -> level where the operation unlocks (must match ExprType). */
    private val unlocks = listOf("×" to 30, "÷" to 40, "(" to 60, "²" to 70, "√" to 90, "³" to 110)

    private fun texts(level: Int) = generator.generateLevel(level).targetWords.map { it.wordText }

    @Test
    fun operationsDoNotAppearBeforeTheyUnlock() {
        for (lvl in 3..139 step 3) {
            val t = texts(lvl)
            for ((symbol, unlock) in unlocks) {
                if (lvl < unlock) {
                    assertFalse("'$symbol' must not appear on level $lvl", t.any { it.contains(symbol) })
                }
            }
        }
    }

    @Test
    fun newestOperationAppearsRightAfterItUnlocks() {
        for ((symbol, unlock) in unlocks) {
            for (lvl in unlock..unlock + 2) {
                assertTrue("'$symbol' must appear on level $lvl", texts(lvl).any { it.contains(symbol) })
            }
        }
    }

    @Test
    fun everyCardEqualsItsTarget() {
        for (lvl in listOf(3, 8, 10, 30, 45, 60, 75, 95, 115, 160, 200)) {
            val level = generator.generateLevel(lvl)
            for (cat in level.targetCategories) {
                for (w in level.targetWords.filter { it.categoryId == cat.id }) {
                    assertEquals("level $lvl: '${w.wordText}'", cat.targetNumber, ExpressionEvaluator.evaluate(w.wordText))
                }
            }
        }
    }

    @Test
    fun earlyLevelsGrowGradually() {
        fun cards(lvl: Int): Int {
            val l = generator.generateLevel(lvl)
            return l.targetWords.size + l.targetCategories.size
        }
        for (lvl in 3..9) {
            assertTrue(
                "level ${lvl + 1} must not be more than 25% bigger than level $lvl",
                cards(lvl + 1) <= cards(lvl) * 1.25
            )
        }
    }
}
