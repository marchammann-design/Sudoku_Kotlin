package com.example.sudoku

import android.content.Context
import android.content.SharedPreferences
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class CellState(
    val index: Int,
    val value: Int = 0,
    val isGiven: Boolean = false,
    val notesMask: Int = 0,     // Bitmaske: Bit (1 shl n) gesetzt => Notiz n aktiv
    val isConflict: Boolean = false
) {
    fun hasNote(n: Int): Boolean = (notesMask and (1 shl n)) != 0
}

data class BoardSnapshot(
    val values: IntArray,
    val notes: IntArray
)

data class GameUiState(
    val cells: List<CellState> = List(81) { CellState(it) },
    val selectedIndex: Int = -1,
    val difficulty: Difficulty = Difficulty.MEDIUM,
    val isNoteMode: Boolean = false,
    val elapsedSeconds: Long = 0L,
    val mistakes: Int = 0,
    val hintsUsed: Int = 0,
    val isWon: Boolean = false,
    val isLoading: Boolean = true,
    val canUndo: Boolean = false,
    val completedDigits: Set<Int> = emptySet()
)

class GameViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private var solution = IntArray(81)
    private var givens = BooleanArray(81)
    private var values = IntArray(81)
    private var notes = IntArray(81)
    private val undoStack = ArrayDeque<BoardSnapshot>()

    private var prefs: SharedPreferences? = null
    private var timerJob: Job? = null

    fun init(context: Context) {
        if (prefs != null) return
        prefs = context.getSharedPreferences("sudoku_paper_prefs", Context.MODE_PRIVATE)
        if (!loadSavedGame()) {
            startNewGame(Difficulty.MEDIUM)
        } else {
            startTimer()
        }
    }

    fun startNewGame(difficulty: Difficulty = _uiState.value.difficulty) {
        timerJob?.cancel()
        _uiState.value = _uiState.value.copy(isLoading = true, isWon = false, selectedIndex = -1)
        viewModelScope.launch {
            val generated = withContext(Dispatchers.Default) {
                SudokuEngine.generate(difficulty)
            }
            solution = generated.solution
            values = generated.puzzle.copyOf()
            givens = BooleanArray(81) { generated.puzzle[it] != 0 }
            notes = IntArray(81)
            undoStack.clear()

            _uiState.value = GameUiState(
                cells = buildCellList(),
                selectedIndex = -1,
                difficulty = difficulty,
                isNoteMode = false,
                elapsedSeconds = 0L,
                mistakes = 0,
                hintsUsed = 0,
                isWon = false,
                isLoading = false,
                canUndo = false,
                completedDigits = computeCompletedDigits()
            )
            saveGame()
            startTimer()
        }
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val current = _uiState.value
                if (!current.isWon && !current.isLoading) {
                    _uiState.value = current.copy(elapsedSeconds = current.elapsedSeconds + 1)
                }
            }
        }
    }

    fun selectCell(index: Int) {
        if (index in 0..80) {
            _uiState.value = _uiState.value.copy(selectedIndex = index)
        }
    }

    fun toggleNoteMode() {
        _uiState.value = _uiState.value.copy(isNoteMode = !_uiState.value.isNoteMode)
    }

    fun inputNumber(number: Int) {
        val state = _uiState.value
        val idx = state.selectedIndex
        if (state.isWon || state.isLoading || idx !in 0..80 || givens[idx]) return

        pushUndo()

        if (state.isNoteMode) {
            // Wenn bereits eine Zahl im Feld steht, erst Zahl löschen und Notiz setzen
            if (values[idx] != 0) {
                values[idx] = 0
            }
            notes[idx] = notes[idx] xor (1 shl number)
            refreshState()
        } else {
            // Gleiche Zahl nochmal antippen löscht sie
            if (values[idx] == number) {
                values[idx] = 0
                refreshState()
                return
            }

            values[idx] = number
            notes[idx] = 0

            // Prüfen, ob ein Regelkonflikt oder Fehler vorliegt
            val r = idx / 9
            val c = idx % 9
            val isRuleConflict = !SudokuEngine.isValidPlacement(values, r, c, number)
            val isWrongComparedToSolution = solution[idx] != 0 && solution[idx] != number
            val newMistakes = if (isRuleConflict || isWrongComparedToSolution) {
                state.mistakes + 1
            } else {
                state.mistakes
            }

            // Automatisch passende Notizen in Zeile, Spalte und 3x3-Block bereinigen
            clearPeerNotes(r, c, number)

            refreshState(mistakes = newMistakes)
        }
    }

    fun eraseSelected() {
        val state = _uiState.value
        val idx = state.selectedIndex
        if (state.isWon || state.isLoading || idx !in 0..80 || givens[idx]) return
        if (values[idx] == 0 && notes[idx] == 0) return

        pushUndo()
        values[idx] = 0
        notes[idx] = 0
        refreshState()
    }

    fun undo() {
        val state = _uiState.value
        if (state.isWon || state.isLoading || undoStack.isEmpty()) return
        val snapshot = undoStack.removeLast()
        values = snapshot.values
        notes = snapshot.notes
        refreshState()
    }

    fun useHint() {
        val state = _uiState.value
        if (state.isWon || state.isLoading) return

        // Entweder ausgewähltes ungelöstes/fehlerhaftes Feld oder erstes freies Feld
        val currentIdx = state.selectedIndex
        val targetIdx = if (currentIdx in 0..80 && !givens[currentIdx] && values[currentIdx] != solution[currentIdx]) {
            currentIdx
        } else {
            (0 until 81).filter { !givens[it] && values[it] != solution[it] }.randomOrNull() ?: return
        }

        pushUndo()
        val correctNum = solution[targetIdx]
        values[targetIdx] = correctNum
        notes[targetIdx] = 0
        clearPeerNotes(targetIdx / 9, targetIdx % 9, correctNum)

        _uiState.value = _uiState.value.copy(selectedIndex = targetIdx)
        refreshState(hintsUsed = state.hintsUsed + 1)
    }

    private fun clearPeerNotes(row: Int, col: Int, number: Int) {
        val bit = (1 shl number).inv()
        for (c in 0 until 9) {
            notes[row * 9 + c] = notes[row * 9 + c] and bit
        }
        for (r in 0 until 9) {
            notes[r * 9 + col] = notes[r * 9 + col] and bit
        }
        val boxRow = (row / 3) * 3
        val boxCol = (col / 3) * 3
        for (r in 0 until 3) {
            for (c in 0 until 3) {
                notes[(boxRow + r) * 9 + (boxCol + c)] = notes[(boxRow + r) * 9 + (boxCol + c)] and bit
            }
        }
    }

    private fun pushUndo() {
        if (undoStack.size >= 60) {
            undoStack.removeFirst()
        }
        undoStack.addLast(BoardSnapshot(values.copyOf(), notes.copyOf()))
    }

    private fun refreshState(
        mistakes: Int = _uiState.value.mistakes,
        hintsUsed: Int = _uiState.value.hintsUsed
    ) {
        val cells = buildCellList()
        val isComplete = cells.all { it.value != 0 && !it.isConflict }
        if (isComplete) {
            timerJob?.cancel()
        }
        _uiState.value = _uiState.value.copy(
            cells = cells,
            mistakes = mistakes,
            hintsUsed = hintsUsed,
            isWon = isComplete,
            canUndo = undoStack.isNotEmpty(),
            completedDigits = computeCompletedDigits()
        )
        saveGame()
    }

    private fun buildCellList(): List<CellState> {
        val ruleConflicts = SudokuEngine.computeConflicts(values)
        return List(81) { i ->
            val v = values[i]
            // Markiere sowohl direkte Regelkonflikte als auch Abweichungen von der eindeutigen Lösung
            val isWrong = v != 0 && (ruleConflicts[i] || (solution[i] != 0 && v != solution[i]))
            CellState(
                index = i,
                value = v,
                isGiven = givens[i],
                notesMask = notes[i],
                isConflict = isWrong
            )
        }
    }

    private fun computeCompletedDigits(): Set<Int> {
        val counts = IntArray(10)
        for (i in 0 until 81) {
            val v = values[i]
            if (v in 1..9 && (solution[i] == 0 || v == solution[i])) {
                counts[v]++
            }
        }
        val completed = mutableSetOf<Int>()
        for (d in 1..9) {
            if (counts[d] >= 9) completed.add(d)
        }
        return completed
    }

    private fun saveGame() {
        val p = prefs ?: return
        val state = _uiState.value
        p.edit()
            .putString("values", values.joinToString(","))
            .putString("solution", solution.joinToString(","))
            .putString("givens", givens.joinToString(",") { if (it) "1" else "0" })
            .putString("notes", notes.joinToString(","))
            .putString("difficulty", state.difficulty.name)
            .putLong("elapsed", state.elapsedSeconds)
            .putInt("mistakes", state.mistakes)
            .putInt("hints", state.hintsUsed)
            .putBoolean("isWon", state.isWon)
            .apply()
    }

    private fun loadSavedGame(): Boolean {
        val p = prefs ?: return false
        val valuesStr = p.getString("values", null) ?: return false
        val solutionStr = p.getString("solution", null) ?: return false
        val givensStr = p.getString("givens", null) ?: return false
        val notesStr = p.getString("notes", null) ?: return false
        val isWon = p.getBoolean("isWon", false)
        if (isWon) return false // Nach gewonnenem Spiel beim Neustart direkt ein frisches Spiel öffnen

        return try {
            val vList = valuesStr.split(",").map { it.toInt() }
            val sList = solutionStr.split(",").map { it.toInt() }
            val gList = givensStr.split(",").map { it == "1" }
            val nList = notesStr.split(",").map { it.toInt() }
            if (vList.size != 81 || sList.size != 81 || gList.size != 81 || nList.size != 81) return false

            values = vList.toIntArray()
            solution = sList.toIntArray()
            givens = gList.toBooleanArray()
            notes = nList.toIntArray()
            undoStack.clear()

            val diffName = p.getString("difficulty", Difficulty.MEDIUM.name) ?: Difficulty.MEDIUM.name
            val diff = Difficulty.entries.find { it.name == diffName } ?: Difficulty.MEDIUM

            _uiState.value = GameUiState(
                cells = buildCellList(),
                selectedIndex = -1,
                difficulty = diff,
                isNoteMode = false,
                elapsedSeconds = p.getLong("elapsed", 0L),
                mistakes = p.getInt("mistakes", 0),
                hintsUsed = p.getInt("hints", 0),
                isWon = false,
                isLoading = false,
                canUndo = false,
                completedDigits = computeCompletedDigits()
            )
            true
        } catch (_: Exception) {
            false
        }
    }
}
