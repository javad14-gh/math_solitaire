package com.math.solitaire.domain

import com.math.solitaire.data.model.Category
import com.math.solitaire.data.model.LevelData
import com.math.solitaire.data.model.SolitaireCard
import com.math.solitaire.data.model.Word
import kotlin.random.Random

/**
 * Difficulty Progression:
 * - Levels 1-3: Easy (Tutorial)
 * - Levels 4-7: Gradual introduction of Medium difficulty
 * - Levels 8-10: Hard to VeryHard
 * - Levels 11-20: Mixed difficulty (Medium, Hard, VeryHard)
 * - Levels 21+: Repeating 10-level cycle, mostly Hard and VeryHard with occasional Medium levels.
 *
 * Difficulty Factors:
 * - Number of categories: 5 → 10
 * - Words per category: 4 → 6
 * - Tableau cards: 14 → 26
 * - Target numbers: 6-24 → 144-225 as levels progress
 *
 * Math Operations:
 * - Easy: Addition
 * - Medium: Addition, Subtraction, Multiplication, Squares
 * - Hard: All previous + Division, Square Roots, Cubes, Parentheses
 * - VeryHard: All operations
 *
 * Each level is randomly generated and checked for solvability using DFS.
 */
class LevelGenerator {

    // ─── Public API ─────────────────────────────────────────────────────────

    fun generateLevel(
        levelNumber: Int,
        lastUsedCategoryIds: Set<String> = emptySet(),
    ): LevelData {
        if (levelNumber == 1) return buildTutorialLevel1()
        if (levelNumber == 2) return buildTutorialLevel2()
        val difficultyLevel = getDifficultyForLevel(levelNumber)

        val numCategories = when (difficultyLevel) {
            "Easy"     -> minOf(10, 5 + scaleFor(levelNumber, 1, 8))
            "Medium"   -> minOf(10, 6 + scaleFor(levelNumber, 11, 20))
            "Hard"     -> minOf(10, 7 + scaleFor(levelNumber, 31, 60))
            else       -> 10 // VeryHard
        }

        val wordsPerCategory = when (difficultyLevel) {
            "Easy"     -> 4
            "Medium"   -> 5
            "Hard"     -> 6
            else       -> 6
        }

        val steppedCounts = if (levelNumber <= 50) {
            when (difficultyLevel) {
                "Easy" -> listOf(1, 2, 3, 4)
                "Medium" -> listOf(2, 3, 4, 5)
                "Hard" -> listOf(3, 4, 5, 6)
                else -> listOf(4, 5, 6, 7)
            }
        } else {
            when (difficultyLevel) {
                "Easy" -> listOf(2, 3, 4, 5)
                "Medium" -> listOf(3, 4, 5, 6)
                "Hard" -> listOf(4, 5, 6, 7)
                else -> listOf(5, 6, 7, 8)
            }
        }

        var attempts = 0
        while (attempts < 200) {
            val seed = (levelNumber.toLong() * 0x5DEECE66DL) xor (attempts.toLong() * 0x517CC1B7L)
            val random = Random(seed)

            // 1. Generate target numbers for this level
            val targets = generateTargets(levelNumber, numCategories, random, lastUsedCategoryIds)

            // 2. Build Category and Word objects
            val categories = targets.map { num ->
                Category(
                    id = "cat_$num",
                    name = formatNumber(num),
                    difficulty = difficultyLevel,
                    targetNumber = num
                )
            }

            val words = mutableListOf<Word>()
            for (cat in categories) {
                val expressions = generateExpressions(cat.targetNumber, wordsPerCategory, difficultyLevel,levelNumber, random)
                expressions.forEachIndexed { idx, expr ->
                    words.add(
                        Word(
                            id = "${cat.id}_$idx",
                            categoryId = cat.id,
                            wordText = expr,
                            difficulty = difficultyLevel,
                            expression = expr
                        )
                    )
                }
            }

            // 3. Build deck
            val cards = mutableListOf<SolitaireCard>()
            categories.forEach { cat ->
                cards.add(
                    SolitaireCard(
                        id = "cat_${cat.id}",
                        text = cat.name,
                        categoryId = cat.id,
                        isCategory = true,
                        isFaceUp = false,
                        category = cat
                    )
                )
            }
            words.forEach { w ->
                cards.add(
                    SolitaireCard(
                        id = "word_${w.id}",
                        text = w.wordText,
                        categoryId = w.categoryId,
                        isCategory = false,
                        isFaceUp = false,
                        word = w
                    )
                )
            }

            val shuffled = cards.shuffled(random)

            // 4. Deal to 4 tableau columns with stepped counts
            val tableaus = List(4) { mutableListOf<SolitaireCard>() }
            var cardIdx = 0
            for (col in 0..3) {
                val count = steppedCounts[col]
                for (i in 0 until count) {
                    if (cardIdx < shuffled.size) {
                        tableaus[col].add(shuffled[cardIdx++])
                    }
                }
            }

            // 5. Flip bottom card of each column face-up
            for (col in 0..3) {
                val list = tableaus[col]
                if (list.isNotEmpty()) {
                    val lastIdx = list.size - 1
                    list[lastIdx] = list[lastIdx].copy(isFaceUp = true)
                }
            }

            val stock = if (cardIdx < shuffled.size) shuffled.drop(cardIdx) else emptyList()

            // 6. Solvability check
            val categoryWordCounts = words.groupBy { it.categoryId }.mapValues { it.value.size }
            if (verifySolvability(words.size, categoryWordCounts, tableaus, stock)) {
                return LevelData(
                    levelNumber = levelNumber,
                    difficulty = difficultyLevel,
                    targetCategories = categories,
                    targetWords = words,
                    initialTableau = tableaus,
                    initialStock = stock,
                )
            }
            attempts++
        }

        // Fallback (non-verified but valid)
        return buildFallback(levelNumber, difficultyLevel, numCategories, wordsPerCategory, steppedCounts)
    }


    // ─── Hand-made tutorial levels (levels 1 and 2) ─────────────────────────

    private class TutorialKit(prefix: String, targets: List<Int>, exprs: List<List<String>>) {
        val cats = targets.mapIndexed { i, n ->
            Category("${prefix}_cat_$i", n.toString(), "Easy", targetNumber = n)
        }
        val words = exprs.mapIndexed { ci, list ->
            list.mapIndexed { wi, t -> Word("${prefix}_w_${ci}_$wi", cats[ci].id, t, "Easy") }
        }

        fun cat(i: Int, up: Boolean) =
            SolitaireCard("cat_${cats[i].id}", cats[i].name, cats[i].id, true, up, category = cats[i])

        fun word(c: Int, w: Int, up: Boolean) =
            SolitaireCard("word_${words[c][w].id}", words[c][w].wordText, cats[c].id, false, up, word = words[c][w])
    }

    /** Level 1: 3 targets x 3 expressions (12 cards). Teaches: target card -> slot, expression -> slot, draw from deck. */
    private fun buildTutorialLevel1(): LevelData {
        val k = TutorialKit(
            "tut",
            targets = listOf(10, 8, 5),
            exprs = listOf(
                listOf("4 + 6", "12 \u2212 2", "7 + 3"),
                listOf("5 + 3", "11 \u2212 3", "6 + 2"),
                listOf("2 + 3", "9 \u2212 4", "1 + 4")
            )
        )
        val tableau = listOf(
            listOf(k.word(0, 0, false), k.cat(0, true)),
            listOf(k.word(1, 1, false), k.word(0, 1, false), k.cat(1, true)),
            listOf(k.cat(2, false), k.word(1, 0, true)),
            listOf(k.word(2, 0, true))
        )
        val stock = listOf(k.word(0, 2, false), k.word(1, 2, false), k.word(2, 1, false), k.word(2, 2, false))
        return LevelData(
            levelNumber = 1,
            difficulty = "Easy",
            targetCategories = k.cats,
            targetWords = k.words.flatten(),
            initialTableau = tableau,
            initialStock = stock
        )
    }

    /** Level 2: teaches stacking on a same-target card, using an empty column, and deck -> column. */
    private fun buildTutorialLevel2(): LevelData {
        val k = TutorialKit(
            "tut2",
            targets = listOf(9, 7, 12),
            exprs = listOf(
                listOf("4 + 5", "12 \u2212 3", "6 + 3"),
                listOf("3 + 4", "10 \u2212 3", "5 + 2"),
                listOf("5 + 7", "15 \u2212 3", "8 + 4")
            )
        )
        val tableau = listOf(
            listOf(k.cat(1, false), k.word(0, 0, true)),
            listOf(k.word(0, 1, true)),
            listOf(k.word(1, 0, false), k.word(2, 0, true)),
            listOf(k.word(1, 1, false), k.cat(0, true))
        )
        val stock = listOf(
            k.word(2, 1, false), k.word(0, 2, false), k.word(1, 2, false),
            k.word(2, 2, false), k.cat(2, false)
        )
        return LevelData(
            levelNumber = 2,
            difficulty = "Easy",
            targetCategories = k.cats,
            targetWords = k.words.flatten(),
            initialTableau = tableau,
            initialStock = stock
        )
    }

    // ─── Math Expression Generator ───────────────────────────────────────────

    /**
     * Generates [count] distinct math expressions that equal [target].
     * Uses allowed operations based on difficulty.
     */
    private fun generateExpressions(
        target: Int,
        count: Int,
        difficulty: String,
        levelNumber: Int,
        random: Random
    ): List<String> {
        val results = mutableSetOf<String>()
        val candidates = buildCandidates(target, difficulty, levelNumber)
        val shuffled = candidates.shuffled(random)

        for (expr in shuffled) {
            if (results.size >= count) break
            results.add(expr)
        }

        // If not enough unique expressions, pad with addition variants
        var a = 1
        while (results.size < count && a <= target / 2) {
            val b = target - a
            if (b > 0) {
                results.add("$a + $b")
            }
            a++
        }

        // If still needed, pad with subtraction
        var s = 1
        while (results.size < count && s <= 50) {
            val big = target + s
            results.add("$big − $s")
            s++
        }

        return results.take(count)
    }

    private fun buildCandidates(target: Int, difficulty: String, levelNumber: Int): List<String> {
        val list = mutableListOf<String>()

        // 1. Two-term Addition: a + b = target with a <= b (avoids commutative duplicates)
        for (a in 1..(target / 2)) {
            val b = target - a
            if (b > 0) list.add("$a + $b")
        }

        // 2. Three-term Addition for targets >= 6 (1 <= a <= b <= c)
        if (target >= 6) {
            for (a in 1..(target / 3)) {
                for (b in a..((target - a) / 2)) {
                    val c = target - a - b
                    if (c >= b) {
                        list.add("$a + $b + $c")
                    }
                }
            }
        }

        // 3. Subtraction: a − b = target
        val maxOffset = when (difficulty) {
            "Easy"     -> minOf(6, target)
            "Medium"   -> minOf(20, target * 2)
            "Hard"     -> minOf(40, target * 2)
            else       -> minOf(60, target * 3)
        }
        for (b in 1..maxOffset) {
            val a = target + b
            list.add("$a − $b")
        }

        // 4. Multiplication: a × b = target with 2 <= a <= b
        if (difficulty in listOf("Medium", "Hard", "VeryHard") && levelNumber >= 30) {
            for (a in 2..12) {
                if (target % a == 0) {
                    val b = target / a
                    if (b >= 2 && a <= b) {
                        list.add("$a × $b")
                    }
                }
            }
        }

        // 5. Division: a ÷ b = target
        if (difficulty in listOf("Hard", "VeryHard") && levelNumber >= 40) {
            for (b in 2..12) {
                val a = target * b
                if (a <= 144) list.add("$a ÷ $b")
            }
        }

        // 6. Powers & Roots
        // Perfect Square: a² = target
        if (difficulty in listOf("Medium", "Hard", "VeryHard") && levelNumber >= 70) {
            for (root in 2..12) {
                if (root * root == target) {
                    list.add("${root}²")
                }
            }
        }
        // Square Root: √a = target
        if (difficulty in listOf("Hard", "VeryHard") && target in 2..12) {
            list.add("√${target * target}")
        }
        // Cube: a³ = target
        if (difficulty in listOf("Hard", "VeryHard")) {
            for (root in 2..5) {
                if (root * root * root == target) {
                    list.add("${root}³")
                }
            }
        }

        // 7. Compound with Parentheses: (a + b) × c = target or (a − b) × c = target
        if (difficulty in listOf("Hard", "VeryHard") && levelNumber >= 60) {
            for (c in 2..6) {
                if (target % c == 0) {
                    val sumOrDiff = target / c
                    // (a + b) * c
                    for (a in 1..(sumOrDiff / 2)) {
                        val b = sumOrDiff - a
                        if (a != b) {
                            list.add("($a + $b) × $c")
                        }
                    }
                    // (a − b) * c
                    for (b in 1..4) {
                        val a = sumOrDiff + b
                        list.add("($a − $b) × $c")
                    }
                }
            }
        }

        return list.distinct()
    }

    // ─── Target Number Generator ─────────────────────────────────────────────

    private fun generateTargets(
        levelNumber: Int,
        count: Int,
        random: Random,
        lastUsedIds: Set<String>
    ): List<Int> {
        val range = when (levelNumber) {
            in 1..20     -> 6..24
            in 21..50    -> 8..50
            in 51..80     -> 8..100
            in 81..150       -> 12..144
            else -> 144..225
        }

        val pool = range.toMutableList().shuffled(random).toMutableList()
        // Prefer not repeating last level's numbers
        val preferred = pool.filter { "cat_$it" !in lastUsedIds }
        val source = if (preferred.size >= count) preferred else pool

        return source.take(count).sorted()
    }

    // ─── Helper: format target number for display ─────────────────────────────

    private fun formatNumber(n: Int): String = n.toString()

    // ─── Difficulty Curve ─────────────────────────────────────────────────────

    companion object {
        fun getDifficultyForLevel(levelNumber: Int): String {
            return when {
                levelNumber <= 3 -> "Easy" // Tutorial / Warmup
                levelNumber in 4..7 -> when (levelNumber) {
                    4 -> "Easy"
                    else -> "Medium"
                }
                levelNumber in 8..10 -> when (levelNumber) {
                    8, 9 -> "Hard"
                    else -> "VeryHard" // Level 10 milestone
                }
                levelNumber in 11..20 -> {
                    val cycle = (levelNumber - 11) % 10
                    // 11:Orta, 12:Orta, 13:Zor, 14:Orta, 15:Zor, 16:Zor, 17:Zor, 18:Orta, 19:Zor, 20:CokZor
                    when (cycle) {
                        0, 1, 3, 7 -> "Medium"
                        9 -> "VeryHard"
                        else -> "Hard"
                    }
                }
                else -> {
                    // Levels 21+: Endgame challenge (mostly Zor and CokZor with occasional Orta breather)
                    val cycle = (levelNumber - 21) % 10
                    when (cycle) {
                        0, 4 -> "Medium"
                        2, 5, 7 -> "Hard"
                        else -> "VeryHard"
                    }
                }
            }
        }
    }

    private fun scaleFor(levelNumber: Int, rangeStart: Int, rangeEnd: Int): Int {
        val span = (rangeEnd - rangeStart).coerceAtLeast(1)
        val pos = (levelNumber - rangeStart).coerceIn(0, span)
        return (pos.toFloat() / span * 2).toInt()
    }

    // ─── Fallback Level ───────────────────────────────────────────────────────

    private fun buildFallback(
        levelNumber: Int,
        difficultyLevel: String,
        numCategories: Int,
        wordsPerCategory: Int,
        steppedCounts: List<Int>
    ): LevelData {
        val random = Random(levelNumber.toLong() * 0x5DEECE66DL)
        val targets = generateTargets(levelNumber, numCategories, random, emptySet())
        val categories = targets.map { num ->
            Category(id = "cat_$num", name = formatNumber(num), difficulty = difficultyLevel, targetNumber = num)
        }
        val words = mutableListOf<Word>()
        for (cat in categories) {
            val expressions = generateExpressions(cat.targetNumber, wordsPerCategory, difficultyLevel, levelNumber, random)
            expressions.forEachIndexed { idx, expr ->
                words.add(Word("${cat.id}_$idx", cat.id, expr, difficultyLevel, expr))
            }
        }
        val cards = mutableListOf<SolitaireCard>()
        categories.forEach { cat ->
            cards.add(SolitaireCard("cat_${cat.id}", cat.name, cat.id,true, false, category = cat))
        }
        words.forEach { w ->
            cards.add(SolitaireCard("word_${w.id}", w.wordText, w.categoryId, false, false, word = w))
        }
        val shuffled = cards.shuffled(random)
        val tableaus = List(4) { mutableListOf<SolitaireCard>() }
        var idx = 0
        for (col in 0..3) {
            repeat(steppedCounts[col]) {
                if (idx < shuffled.size) tableaus[col].add(shuffled[idx++])
            }
        }
        for (col in 0..3) {
            val list = tableaus[col]
            if (list.isNotEmpty()) {
                val li = list.size - 1
                list[li] = list[li].copy(isFaceUp = true)
            }
        }
        val stock = if (idx < shuffled.size) shuffled.drop(idx) else emptyList()
        return LevelData(levelNumber, difficultyLevel, categories, words, tableaus, stock, isFallback = true)
    }

    // ─── Solvability Simulation (DFS) ────────────────────────────────────────

    private fun verifySolvability(
        totalWordsToMatch: Int,
        categoryWordCounts: Map<String, Int>,
        initialTableaus: List<List<SolitaireCard>>,
        initialStock: List<SolitaireCard>
    ): Boolean {
        val visited = mutableSetOf<String>()
        return solveDfs(
            tableaus = initialTableaus,
            stock = initialStock,
            waste = emptyList(),
            activeSlots = emptyMap(),
            completedCategories = emptySet(),
            matchedCount = 0,
            visited = visited,
            totalWordsToMatch = totalWordsToMatch,
            categoryWordCounts = categoryWordCounts
        )
    }

    private fun generateStateKey(
        tableaus: List<List<SolitaireCard>>,
        stock: List<SolitaireCard>,
        waste: List<SolitaireCard>,
        activeSlots: Map<String, Int>
    ): String {
        val tStr = tableaus.joinToString(";") { col ->
            col.joinToString(",") { card -> "${card.id}:${if (card.isFaceUp) "U" else "D"}" }
        }
        val sStr = stock.joinToString(",") { it.id }
        val wStr = waste.joinToString(",") { it.id }
        val aStr = activeSlots.entries.sortedBy { it.key }.joinToString(",") { "${it.key}:${it.value}" }
        return "T:$tStr|S:$sStr|W:$wStr|A:$aStr"
    }

    private fun solveDfs(
        tableaus: List<List<SolitaireCard>>,
        stock: List<SolitaireCard>,
        waste: List<SolitaireCard>,
        activeSlots: Map<String, Int>,
        completedCategories: Set<String>,
        matchedCount: Int,
        visited: MutableSet<String>,
        totalWordsToMatch: Int,
        categoryWordCounts: Map<String, Int>
    ): Boolean {
        if (matchedCount >= totalWordsToMatch) return true
        if (visited.size > 8000) return false

        val stateKey = generateStateKey(tableaus, stock, waste, activeSlots)
        if (visited.contains(stateKey)) return false
        visited.add(stateKey)

        // 1. Play bottom Tableau card
        for (colIdx in 0..3) {
            val col = tableaus[colIdx]
            val bottomCard = col.lastOrNull() ?: continue
            if (bottomCard.isFaceUp) {
                if (bottomCard.isCategory) {
                    if (activeSlots.size < 4 && !activeSlots.containsKey(bottomCard.categoryId) && !completedCategories.contains(bottomCard.categoryId)) {
                        val nextTableaus = tableaus.mapIndexed { idx, list ->
                            if (idx == colIdx) {
                                val nl = list.toMutableList().also { it.removeAt(it.size - 1) }
                                if (nl.isNotEmpty()) nl[nl.size - 1] = nl[nl.size - 1].copy(isFaceUp = true)
                                nl
                            } else list
                        }
                        if (solveDfs(nextTableaus, stock, waste, activeSlots + (bottomCard.categoryId to 0), completedCategories, matchedCount, visited, totalWordsToMatch, categoryWordCounts)) return true
                    }
                } else {
                    if (activeSlots.containsKey(bottomCard.categoryId)) {
                        val nextTableaus = tableaus.mapIndexed { idx, list ->
                            if (idx == colIdx) {
                                val nl = list.toMutableList().also { it.removeAt(it.size - 1) }
                                if (nl.isNotEmpty()) nl[nl.size - 1] = nl[nl.size - 1].copy(isFaceUp = true)
                                nl
                            } else list
                        }
                        val cur = activeSlots[bottomCard.categoryId] ?: 0
                        val req = categoryWordCounts[bottomCard.categoryId] ?: 4
                        val newM = cur + 1
                        val isComplete = newM >= req
                        val nextSlots = if (isComplete) activeSlots - bottomCard.categoryId else activeSlots + (bottomCard.categoryId to newM)
                        val nextCompleted = if (isComplete) completedCategories + bottomCard.categoryId else completedCategories
                        if (solveDfs(nextTableaus, stock, waste, nextSlots, nextCompleted, matchedCount + 1, visited, totalWordsToMatch, categoryWordCounts)) return true
                    }
                }
            }
        }

        // 2. Play top Waste card
        val topWaste = waste.lastOrNull()
        if (topWaste != null) {
            if (topWaste.isCategory) {
                if (activeSlots.size < 4 && !activeSlots.containsKey(topWaste.categoryId) && !completedCategories.contains(topWaste.categoryId)) {
                    val nw = waste.toMutableList().also { it.removeAt(it.size - 1) }
                    if (solveDfs(tableaus, stock, nw, activeSlots + (topWaste.categoryId to 0), completedCategories, matchedCount, visited, totalWordsToMatch, categoryWordCounts)) return true
                }
            } else {
                if (activeSlots.containsKey(topWaste.categoryId)) {
                    val nw = waste.toMutableList().also { it.removeAt(it.size - 1) }
                    val cur = activeSlots[topWaste.categoryId] ?: 0
                    val req = categoryWordCounts[topWaste.categoryId] ?: 4
                    val newM = cur + 1
                    val isComplete = newM >= req
                    val nextSlots = if (isComplete) activeSlots - topWaste.categoryId else activeSlots + (topWaste.categoryId to newM)
                    val nextCompleted = if (isComplete) completedCategories + topWaste.categoryId else completedCategories
                    if (solveDfs(tableaus, stock, nw, nextSlots, nextCompleted, matchedCount + 1, visited, totalWordsToMatch, categoryWordCounts)) return true
                }
            }
        }

        // 3. Tableau-to-Tableau moves
        for (colIdx in 0..3) {
            val col = tableaus[colIdx]
            if (col.isEmpty()) continue
            val lastCard = col.last()
            if (!lastCard.isFaceUp) continue
            val targetCatId = lastCard.categoryId
            var startIdx = col.size - 1
            while (startIdx > 0) {
                val prevCard = col[startIdx - 1]
                if (!prevCard.isFaceUp || prevCard.categoryId != targetCatId) break
                startIdx--
            }
            val groupToMove = col.subList(startIdx, col.size)
            val hasFaceDownUnder = startIdx > 0 && !col[startIdx - 1].isFaceUp
            val hasDifferentFaceUpUnder = startIdx > 0 && col[startIdx - 1].isFaceUp && col[startIdx - 1].categoryId != targetCatId

            for (tIdx in 0..3) {
                if (tIdx == colIdx) continue
                val targetCol = tableaus[tIdx]
                if (targetCol.isEmpty()) {
                    if (hasFaceDownUnder || hasDifferentFaceUpUnder) {
                        val nt = tableaus.mapIndexed { idx, list ->
                            when (idx) {
                                colIdx -> { val nl = list.subList(0, startIdx).toMutableList(); if (nl.isNotEmpty()) nl[nl.size - 1] = nl[nl.size - 1].copy(isFaceUp = true); nl }
                                tIdx   -> groupToMove.toList()
                                else   -> list
                            }
                        }
                        if (solveDfs(nt, stock, waste, activeSlots, completedCategories, matchedCount, visited, totalWordsToMatch, categoryWordCounts)) return true
                    }
                } else {
                    val tb = targetCol.last()
                    if (tb.isFaceUp && tb.categoryId == targetCatId && (hasFaceDownUnder || hasDifferentFaceUpUnder)) {
                        val nt = tableaus.mapIndexed { idx, list ->
                            when (idx) {
                                colIdx -> { val nl = list.subList(0, startIdx).toMutableList(); if (nl.isNotEmpty()) nl[nl.size - 1] = nl[nl.size - 1].copy(isFaceUp = true); nl }
                                tIdx   -> { val nl = list.toMutableList().also { it.addAll(groupToMove) }; nl }
                                else   -> list
                            }
                        }
                        if (solveDfs(nt, stock, waste, activeSlots, completedCategories, matchedCount, visited, totalWordsToMatch, categoryWordCounts)) return true
                    }
                }
            }
        }

        // 4. Waste-to-Tableau
        if (topWaste != null && !topWaste.isCategory) {
            for (tIdx in 0..3) {
                val targetCol = tableaus[tIdx]
                val tb = targetCol.lastOrNull()
                val canStack = (tb != null && tb.isFaceUp && tb.categoryId == topWaste.categoryId) || tb == null
                if (canStack) {
                    val nw = waste.toMutableList().also { it.removeAt(it.size - 1) }
                    val nt = tableaus.mapIndexed { idx, list ->
                        if (idx == tIdx) list.toMutableList().also { it.add(topWaste) } else list
                    }
                    if (solveDfs(nt, stock, nw, activeSlots, completedCategories, matchedCount, visited, totalWordsToMatch, categoryWordCounts)) return true
                }
            }
        }

        // 5. Draw from stock
        if (stock.isNotEmpty()) {
            val nextStock = stock.toMutableList()
            val drawn = nextStock.removeAt(0)
            val nextWaste = waste.toMutableList()
            nextWaste.add(drawn.copy(isFaceUp = true))
            if (solveDfs(tableaus, nextStock, nextWaste, activeSlots, completedCategories, matchedCount, visited, totalWordsToMatch, categoryWordCounts)) {
                return true
            }
        }

        // 6. Recycle waste
        if (stock.isEmpty() && waste.isNotEmpty()) {
            val nextStock = waste.map { it.copy(isFaceUp = false) }
            if (solveDfs(tableaus, nextStock, emptyList(), activeSlots, completedCategories, matchedCount, visited, totalWordsToMatch, categoryWordCounts)) {
                return true
            }
        }

        return false
    }
}
