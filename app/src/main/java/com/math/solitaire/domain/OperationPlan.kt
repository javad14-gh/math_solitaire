package com.math.solitaire.domain

import kotlin.random.Random

/** Families of expressions that can appear on a card, with the level they unlock at. */
enum class ExprType(val unlockLevel: Int, val special: Boolean = false) {
    ADD2(1),                 // a + b
    ADD3(5),                 // a + b + c
    SUB(1),                  // a − b
    MUL(30),                 // a × b
    DIV(40),                 // a ÷ b
    PAREN(60),               // (a ± b) × c
    SQUARE(70, special = true), // a²   (target must be a perfect square)
    SQRT(90, special = true),   // √a   (target is the root)
    CUBE(110, special = true)   // a³   (target must be a perfect cube)
}

/**
 * Decides WHICH kind of expression goes on each card.
 *
 * Old approach: pick uniformly from one big candidate list. Three-term sums have thousands of
 * candidates and × ÷ ( ) have a handful, so new operations almost never showed up.
 *
 * Now: (1) pick a type by weight, then (2) pick an expression of that type. Weights ramp up over
 * [RAMP_LEVELS] levels after a type unlocks; the newest type is guaranteed a few cards per level
 * for [SPOTLIGHT_LEVELS] levels; ², √ and ³ get dedicated categories whose target comes from the
 * type's own pool (so the level's target range can never make them impossible).
 */
object OperationPlan {

    const val RAMP_LEVELS = 15
    const val SPOTLIGHT_LEVELS = 12
    private const val SPOTLIGHT_CARDS_PER_LEVEL = 3
    private const val MAX_DIVIDEND = 999

    val regularTypes: List<ExprType> = ExprType.values().filter { !it.special }
    val specialTypes: List<ExprType> = ExprType.values().filter { it.special }

    // ─── Weights ─────────────────────────────────────────────────────────────

    fun weight(level: Int, type: ExprType): Double {
        if (level < type.unlockLevel) return 0.0
        val ramp = ((level - type.unlockLevel + 1).toDouble() / RAMP_LEVELS).coerceIn(0.0, 1.0)
        val decay = ((level - 5).toDouble() / 55.0).coerceIn(0.0, 1.0)
        return when (type) {
            ExprType.ADD2 -> 1.0 - 0.5 * decay
            ExprType.ADD3 -> 1.0 - 0.75 * decay
            ExprType.SUB -> 1.0
            ExprType.MUL -> ramp
            ExprType.DIV -> 0.8 * ramp
            ExprType.PAREN -> 0.8 * ramp
            ExprType.SQUARE, ExprType.SQRT, ExprType.CUBE -> 0.4 * ramp
        }
    }

    /** Newest "teaching" operation (× ÷ parentheses) that is still inside its spotlight window. */
    fun spotlightRegular(level: Int): ExprType? =
        regularTypes
            .filter { it.unlockLevel >= 30 && level >= it.unlockLevel && level < it.unlockLevel + SPOTLIGHT_LEVELS }
            .maxByOrNull { it.unlockLevel }

    const val spotlightCards = SPOTLIGHT_CARDS_PER_LEVEL

    // ─── Special (², √, ³) categories ───────────────────────────────────────

    /** Which special types get their own category on this level. */
    fun planSpecials(level: Int, numCategories: Int, random: Random): List<ExprType> {
        val cap = maxOf(1, numCategories / 3)
        val out = mutableListOf<ExprType>()
        for (t in specialTypes) {
            if (level < t.unlockLevel || out.size >= cap) continue
            val p = if (level - t.unlockLevel < SPOTLIGHT_LEVELS) 1.0 else 0.6
            if (random.nextDouble() < p) out += t
        }
        return out
    }

    fun specialTargetPool(type: ExprType): List<Int> = when (type) {
        ExprType.SQUARE -> (2..15).map { it * it }
        ExprType.SQRT -> (2..15).toList()
        ExprType.CUBE -> (2..6).map { it * it * it }
        else -> emptyList()
    }

    private fun intRoot(n: Int, power: Int): Int? {
        val r = Math.round(Math.pow(n.toDouble(), 1.0 / power)).toInt()
        var p = 1; repeat(power) { p *= r }
        return if (r >= 2 && p == n) r else null
    }

    private fun specialExpression(type: ExprType, target: Int): String? = when (type) {
        ExprType.SQUARE -> intRoot(target, 2)?.let { "$it²" }
        ExprType.SQRT -> if (target in 2..15) "√${target * target}" else null
        ExprType.CUBE -> intRoot(target, 3)?.let { "$it³" }
        else -> null
    }

    // ─── Candidate pools ────────────────────────────────────────────────────

    /** All expressions of [type] that equal [target]; empty while the type is still locked. */
    fun poolFor(type: ExprType, target: Int, difficulty: String, level: Int): List<String> {
        if (level < type.unlockLevel) return emptyList()
        val list = mutableListOf<String>()
        when (type) {
            ExprType.ADD2 -> for (a in 1..(target / 2)) {
                val b = target - a
                if (b > 0) list.add("$a + $b")
            }
            ExprType.ADD3 -> if (target >= 6) {
                for (a in 1..(target / 3)) for (b in a..((target - a) / 2)) {
                    val c = target - a - b
                    if (c >= b) list.add("$a + $b + $c")
                }
            }
            ExprType.SUB -> {
                val baseOffset = when (difficulty) {
                    "Easy" -> minOf(6, target)
                    "Medium" -> minOf(20, target * 2)
                    "Hard" -> minOf(40, target * 2)
                    else -> minOf(60, target * 3)
                }
                val maxMinuend = when {
                    level <= 10 -> 50
                    level <= 20 -> 70
                    level <= 50 -> 120
                    else -> 200
                }
                val maxOffset = minOf(baseOffset, maxMinuend - target).coerceAtLeast(1)
                for (b in 1..maxOffset) list.add("${target + b} − $b")
            }
            ExprType.MUL -> for (a in 2..12) {
                if (target % a == 0) {
                    val b = target / a
                    if (b >= 2 && a <= b) list.add("$a × $b")
                }
            }
            ExprType.DIV -> for (b in 2..12) {
                val a = target * b
                if (a <= MAX_DIVIDEND) list.add("$a ÷ $b")
            }
            ExprType.PAREN -> for (c in 2..6) {
                if (target % c == 0) {
                    val inner = target / c
                    for (a in 1..(inner / 2)) {
                        val b = inner - a
                        if (a != b) list.add("($a + $b) × $c")
                    }
                    for (b in 1..4) list.add("(${inner + b} − $b) × $c")
                }
            }
            ExprType.SQUARE, ExprType.SQRT, ExprType.CUBE ->
                specialExpression(type, target)?.let { list.add(it) }
        }
        return list.distinct()
    }

    // ─── Expression generation ──────────────────────────────────────────────

    /**
     * [count] distinct expressions equal to [target].
     * [required] types are tried first (one card each, when a candidate exists); the rest of the
     * cards are drawn by type weight.
     */
    fun generateExpressions(
        target: Int,
        count: Int,
        difficulty: String,
        level: Int,
        random: Random,
        required: List<ExprType> = emptyList()
    ): List<String> {
        val chosen = LinkedHashSet<String>()
        val pools = ExprType.values().associateWith {
            poolFor(it, target, difficulty, level).shuffled(random).toMutableList()
        }

        for (t in required) {
            if (chosen.size >= count) break
            pools[t]?.let { p -> if (p.isNotEmpty()) chosen.add(p.removeAt(0)) }
        }

        while (chosen.size < count) {
            var total = 0.0
            for (t in ExprType.values()) if (!pools[t].isNullOrEmpty()) total += weight(level, t)
            if (total <= 0.0) break
            var r = random.nextDouble() * total
            var picked: ExprType? = null
            for (t in ExprType.values()) {
                if (pools[t].isNullOrEmpty()) continue
                r -= weight(level, t)
                if (r <= 0.0) { picked = t; break }
            }
            val type = picked ?: ExprType.values().last { !pools[it].isNullOrEmpty() }
            chosen.add(pools[type]!!.removeAt(0))
        }

        // Safety net (tiny targets): pad with sums, then differences.
        var a = 1
        while (chosen.size < count && a <= target / 2) {
            chosen.add("$a + ${target - a}"); a++
        }
        var s = 1
        while (chosen.size < count && s <= 50) {
            chosen.add("${target + s} − $s"); s++
        }
        return chosen.take(count)
    }
}
