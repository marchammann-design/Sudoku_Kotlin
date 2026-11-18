package com.example.sudoku

import kotlin.random.Random

enum class Difficulty(val label: String, val cluesToRemove: Int) {
    EASY("Leicht", 36),       // 45 vorgegebene Zahlen
    MEDIUM("Mittel", 45),     // 36 vorgegebene Zahlen
    HARD("Schwer", 51),       // 30 vorgegebene Zahlen
    EXPERT("Experte", 55)     // 26 vorgegebene Zahlen
}

data class GeneratedPuzzle(
    val puzzle: IntArray,     // 81 Elemente (0 = leer, 1..9 = vorgegeben)
    val solution: IntArray    // 81 Elemente (1..9 = eindeutige Lösung)
)

object SudokuEngine {

    /**
     * Erzeugt ein neues Sudoku mit garantierter eindeutiger Lösung.
     */
    fun generate(difficulty: Difficulty): GeneratedPuzzle {
        val fullBoard = IntArray(81)
        // 1. Diagonale 3x3-Blöcke zufällig füllen (unabhängig voneinander)
        for (box in 0 until 9 step 3) {
            val nums = (1..9).shuffled()
            var idx = 0
            for (r in 0 until 3) {
                for (c in 0 until 3) {
                    fullBoard[(box + r) * 9 + (box + c)] = nums[idx++]
                }
            }
        }
        // 2. Rest des Bretts per Backtracking ausfüllen
        fillBoard(fullBoard, 0)
        val solution = fullBoard.copyOf()
        val puzzle = fullBoard.copyOf()

        // 3. Zufällige Positionen schrittweise leeren und Eindeutigkeit prüfen
        val positions = (0 until 81).shuffled().toMutableList()
        var removed = 0
        val targetRemove = difficulty.cluesToRemove

        for (pos in positions) {
            if (removed >= targetRemove) break
            val backup = puzzle[pos]
            puzzle[pos] = 0

            // Prüfen, ob weiterhin exakt 1 Lösung existiert
            if (countSolutions(puzzle.copyOf(), 2) != 1) {
                puzzle[pos] = backup
            } else {
                removed++
            }
        }

        return GeneratedPuzzle(puzzle = puzzle, solution = solution)
    }

    private fun fillBoard(board: IntArray, index: Int): Boolean {
        var idx = index
        while (idx < 81 && board[idx] != 0) idx++
        if (idx == 81) return true

        val row = idx / 9
        val col = idx % 9
        val candidates = (1..9).shuffled()
        for (num in candidates) {
            if (isValidPlacement(board, row, col, num)) {
                board[idx] = num
                if (fillBoard(board, idx + 1)) return true
                board[idx] = 0
            }
        }
        return false
    }

    /**
     * Zählt die Anzahl der gültigen Lösungen bis zu [limit] (z.B. 2 für Eindeutigkeit).
     * Nutzt MRV-Heuristik (Zelle mit den wenigsten Kandidaten zuerst) für maximale Geschwindigkeit.
     */
    fun countSolutions(board: IntArray, limit: Int = 2): Int {
        var bestIdx = -1
        var minCandidates = 10
        var bestMask = 0

        for (i in 0 until 81) {
            if (board[i] == 0) {
                val r = i / 9
                val c = i % 9
                val mask = getCandidateMask(board, r, c)
                val count = Integer.bitCount(mask)
                if (count == 0) return 0
                if (count < minCandidates) {
                    minCandidates = count
                    bestIdx = i
                    bestMask = mask
                    if (count == 1) break
                }
            }
        }

        if (bestIdx == -1) return 1 // Vollständig gelöst

        var totalSolutions = 0
        for (num in 1..9) {
            if ((bestMask and (1 shl num)) != 0) {
                board[bestIdx] = num
                totalSolutions += countSolutions(board, limit - totalSolutions)
                board[bestIdx] = 0
                if (totalSolutions >= limit) return totalSolutions
            }
        }
        return totalSolutions
    }

    private fun getCandidateMask(board: IntArray, row: Int, col: Int): Int {
        var used = 0
        val rowStart = row * 9
        for (c in 0 until 9) {
            val v = board[rowStart + c]
            if (v != 0) used = used or (1 shl v)
        }
        for (r in 0 until 9) {
            val v = board[r * 9 + col]
            if (v != 0) used = used or (1 shl v)
        }
        val boxRow = (row / 3) * 3
        val boxCol = (col / 3) * 3
        for (r in 0 until 3) {
            for (c in 0 until 3) {
                val v = board[(boxRow + r) * 9 + (boxCol + c)]
                if (v != 0) used = used or (1 shl v)
            }
        }
        return used.inv() and 0x3FE // Bits 1..9
    }

    fun isValidPlacement(board: IntArray, row: Int, col: Int, num: Int): Boolean {
        val currentIdx = row * 9 + col
        val rowStart = row * 9
        for (c in 0 until 9) {
            val idx = rowStart + c
            if (idx != currentIdx && board[idx] == num) return false
        }
        for (r in 0 until 9) {
            val idx = r * 9 + col
            if (idx != currentIdx && board[idx] == num) return false
        }
        val boxRow = (row / 3) * 3
        val boxCol = (col / 3) * 3
        for (r in 0 until 3) {
            for (c in 0 until 3) {
                val idx = (boxRow + r) * 9 + (boxCol + c)
                if (idx != currentIdx && board[idx] == num) return false
            }
        }
        return true
    }

    /**
     * Prüft für jede Zelle, ob ein Regelkonflikt (doppelte Zahl in Zeile/Spalte/Block) vorliegt.
     */
    fun computeConflicts(values: IntArray): BooleanArray {
        val conflicts = BooleanArray(81)
        for (i in 0 until 81) {
            val v = values[i]
            if (v != 0) {
                val r = i / 9
                val c = i % 9
                if (!isValidPlacement(values, r, c, v)) {
                    conflicts[i] = true
                }
            }
        }
        return conflicts
    }
}
