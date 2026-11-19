package com.example.sudoku

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel

// Klassische Papier- & Zeitungs-Farbpalette
private val PaperBackground = Color(0xFFF6F1E7)       // Warmes Zeitungs-/Buchpapier
private val PaperCard = Color(0xFFEFE8D8)             // Leicht abgesetztes Creme
private val PaperAltBox = Color(0xFFF2ECE0)           // Dezente Schattierung für alternierende 3x3-Blöcke
private val PaperPeerHighlight = Color(0xFFE5DCC8)    // Zeile / Spalte / Block der Auswahl
private val PaperSameNumber = Color(0xFFD5C4A1)       // Gleiche Zahl auf dem Brett hervorgehoben
private val PaperSelectedCell = Color(0xFFE0C590)     // Aktuell ausgewähltes Feld (warmer Ocker-Ton)
private val PaperConflictBg = Color(0xFFF2D6D3)       // Sanftes Stempel-Rosa bei Fehlern
private val InkBlack = Color(0xFF1E1C1A)              // Drucktinte für vorgegebene Zahlen & Rahmen
private val InkMuted = Color(0xFF6E655C)              // Gedämpfte Tinte für Untertitel & Notizen
private val PenBlue = Color(0xFF1B4B78)               // Füllfederhalter-Dunkelblau für eigene Einträge
private val StampRed = Color(0xFFA82828)              // Stempel-Rot für Konflikte
private val BorderThin = Color(0xFFB5AA99)            // Feine innere Gitterlinien

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val vm: GameViewModel = viewModel()
            LaunchedEffect(Unit) {
                vm.init(applicationContext)
            }
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = PaperBackground
                ) {
                    SudokuPaperScreen(vm)
                }
            }
        }
    }
}

@Composable
fun SudokuPaperScreen(vm: GameViewModel) {
    val state by vm.uiState.collectAsState()
    var showNewGameDialog by remember { mutableStateOf(false) }
    var showStatsDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // 1. Zeitungs-Kopfzeile
        NewspaperHeader(
            difficulty = state.difficulty,
            elapsedSeconds = state.elapsedSeconds,
            mistakes = state.mistakes,
            isChoosingDifficulty = state.isChoosingDifficulty,
            onStatsClick = { showStatsDialog = true },
            onNewGameClick = { showNewGameDialog = true }
        )

        // 2. 9x9 Sudoku-Raster oder Start-Auswahl
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .padding(vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            if (state.isLoading) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = InkBlack, strokeWidth = 2.5.dp)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Neues Rätsel wird gedruckt…",
                        fontFamily = FontFamily.Serif,
                        fontStyle = FontStyle.Italic,
                        color = InkMuted,
                        fontSize = 15.sp
                    )
                }
            } else {
                SudokuPaperGrid(
                    cells = state.cells,
                    selectedIndex = state.selectedIndex,
                    onCellClick = { vm.selectCell(it) }
                )
            }
        }

        // 3. Werkzeugleiste (Rückgängig, Radierer, Bleistift-Notizen, Tipp) & Zahlenleiste 1-9
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ActionToolbar(
                canUndo = state.canUndo,
                isNoteMode = state.isNoteMode,
                onUndo = { vm.undo() },
                onErase = { vm.eraseSelected() },
                onToggleNote = { vm.toggleNoteMode() },
                onHint = { vm.useHint() }
            )

            Spacer(modifier = Modifier.height(12.dp))

            NumberInputBar(
                completedDigits = state.completedDigits,
                isNoteMode = state.isNoteMode,
                onNumberClick = { vm.inputNumber(it) }
            )

            Spacer(modifier = Modifier.height(6.dp))
        }
    }

    // Dialog: Schwierigkeitsgrad wählen (beim App-Start oder über "Neues Spiel")
    if (showNewGameDialog || state.isChoosingDifficulty) {
        NewGamePaperDialog(
            currentDifficulty = state.difficulty,
            isInitialStart = state.isChoosingDifficulty,
            onSelectDifficulty = { diff ->
                showNewGameDialog = false
                vm.startNewGame(
                    difficulty = diff,
                    countAbandon = !state.isChoosingDifficulty
                )
            },
            onDismiss = {
                if (!state.isChoosingDifficulty) {
                    showNewGameDialog = false
                }
            }
        )
    }

    // Dialog: Lokale Nutzer-Statistik
    if (showStatsDialog) {
        StatisticsPaperDialog(
            stats = state.stats,
            initialDifficulty = state.difficulty,
            onResetStats = { vm.resetStatistics() },
            onDismiss = { showStatsDialog = false }
        )
    }

    // Dialog: Rätsel gelöst! (mit direkter Auswahl des nächsten Schwierigkeitsgrads)
    if (state.isWon) {
        VictoryPaperDialog(
            difficulty = state.difficulty,
            elapsedSeconds = state.elapsedSeconds,
            mistakes = state.mistakes,
            hintsUsed = state.hintsUsed,
            isNewBestTime = state.isNewBestTime,
            stats = state.stats,
            onOpenStats = { showStatsDialog = true },
            onPlayAgain = { nextDiff -> vm.startNewGame(nextDiff, countAbandon = false) }
        )
    }
}

@Composable
private fun NewspaperHeader(
    difficulty: Difficulty,
    elapsedSeconds: Long,
    mistakes: Int,
    isChoosingDifficulty: Boolean,
    onStatsClick: () -> Unit,
    onNewGameClick: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "SUDOKU",
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 26.sp,
                    letterSpacing = 2.5.sp,
                    color = InkBlack
                )
                Text(
                    text = "Klassische Papier-Edition",
                    fontFamily = FontFamily.Serif,
                    fontStyle = FontStyle.Italic,
                    fontSize = 11.5.sp,
                    color = InkMuted
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(PaperCard)
                        .border(1.dp, InkBlack, RoundedCornerShape(4.dp))
                        .clickable { onStatsClick() }
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = "Statistik",
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.5.sp,
                        color = InkBlack
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(PaperCard)
                        .border(1.dp, InkBlack, RoundedCornerShape(4.dp))
                        .clickable { onNewGameClick() }
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = "Neues Spiel",
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.5.sp,
                        color = InkBlack
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        // Doppellinie wie in einer klassischen Tageszeitung
        HorizontalDivider(thickness = 1.5.dp, color = InkBlack)
        Spacer(modifier = Modifier.height(1.5.dp))
        HorizontalDivider(thickness = 0.5.dp, color = InkBlack)
        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isChoosingDifficulty) "Stufe: —" else "Stufe: ${difficulty.label}",
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                color = InkBlack
            )
            Text(
                text = "Fehler: $mistakes",
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                color = if (mistakes > 0) StampRed else InkMuted
            )
            Text(
                text = "Zeit: ${formatTime(elapsedSeconds)}",
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                color = InkBlack
            )
        }
    }
}

@Composable
private fun SudokuPaperGrid(
    cells: List<CellState>,
    selectedIndex: Int,
    onCellClick: (Int) -> Unit
) {
    val selectedRow = if (selectedIndex in 0..80) selectedIndex / 9 else -1
    val selectedCol = if (selectedIndex in 0..80) selectedIndex % 9 else -1
    val selectedBox = if (selectedIndex in 0..80) (selectedRow / 3) * 3 + (selectedCol / 3) else -1
    val selectedValue = if (selectedIndex in 0..80) cells[selectedIndex].value else 0

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PaperBackground)
            .border(2.5.dp, InkBlack)
    ) {
        // 9x9 Zellen
        Column(modifier = Modifier.fillMaxSize()) {
            for (r in 0 until 9) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    for (c in 0 until 9) {
                        val idx = r * 9 + c
                        val cell = cells[idx]
                        val boxIdx = (r / 3) * 3 + (c / 3)
                        val isSelected = idx == selectedIndex
                        val isPeer = selectedIndex in 0..80 && (r == selectedRow || c == selectedCol || boxIdx == selectedBox)
                        val isSameNumber = selectedValue != 0 && cell.value == selectedValue && !isSelected
                        val isAltBox = boxIdx % 2 == 1

                        val bgColor = when {
                            isSelected -> PaperSelectedCell
                            cell.isConflict -> PaperConflictBg
                            isSameNumber -> PaperSameNumber
                            isPeer -> PaperPeerHighlight
                            isAltBox -> PaperAltBox
                            else -> PaperBackground
                        }

                        SudokuCellView(
                            cell = cell,
                            backgroundColor = bgColor,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            onClick = { onCellClick(idx) }
                        )
                    }
                }
            }
        }

        // Gitterlinien darüber zeichnen (feine Zellenlinien + dicke 3x3-Blocklinien)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cellW = w / 9f
            val cellH = h / 9f

            // Feine Linien
            val thinStroke = 1.dp.toPx()
            for (i in 1..8) {
                if (i % 3 != 0) {
                    drawLine(
                        color = BorderThin,
                        start = Offset(i * cellW, 0f),
                        end = Offset(i * cellW, h),
                        strokeWidth = thinStroke
                    )
                    drawLine(
                        color = BorderThin,
                        start = Offset(0f, i * cellH),
                        end = Offset(w, i * cellH),
                        strokeWidth = thinStroke
                    )
                }
            }

            // Dicke 3x3-Blocklinien
            val thickStroke = 2.2.dp.toPx()
            for (i in listOf(3, 6)) {
                drawLine(
                    color = InkBlack,
                    start = Offset(i * cellW, 0f),
                    end = Offset(i * cellW, h),
                    strokeWidth = thickStroke
                )
                drawLine(
                    color = InkBlack,
                    start = Offset(0f, i * cellH),
                    end = Offset(w, i * cellH),
                    strokeWidth = thickStroke
                )
            }
        }
    }
}

@Composable
private fun SudokuCellView(
    cell: CellState,
    backgroundColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .background(backgroundColor)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        if (cell.value != 0) {
            val textColor = when {
                cell.isConflict -> StampRed
                cell.isGiven -> InkBlack
                else -> PenBlue
            }
            Text(
                text = cell.value.toString(),
                fontFamily = FontFamily.Serif,
                fontWeight = if (cell.isGiven) FontWeight.Bold else FontWeight.Normal,
                fontSize = 22.sp,
                color = textColor,
                textAlign = TextAlign.Center
            )
        } else if (cell.notesMask != 0) {
            // 3x3 Mini-Raster für Bleistift-Kandidaten (1..9)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(1.5.dp),
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                for (nr in 0 until 3) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (nc in 0 until 3) {
                            val digit = nr * 3 + nc + 1
                            val hasNote = cell.hasNote(digit)
                            Text(
                                text = if (hasNote) digit.toString() else " ",
                                fontFamily = FontFamily.Serif,
                                fontSize = 8.5.sp,
                                lineHeight = 9.sp,
                                color = InkMuted,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionToolbar(
    canUndo: Boolean,
    isNoteMode: Boolean,
    onUndo: () -> Unit,
    onErase: () -> Unit,
    onToggleNote: () -> Unit,
    onHint: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PaperToolButton(
            label = "Rückgängig",
            iconText = "↶",
            enabled = canUndo,
            isActive = false,
            modifier = Modifier.weight(1f),
            onClick = onUndo
        )
        PaperToolButton(
            label = "Löschen",
            iconText = "⌫",
            enabled = true,
            isActive = false,
            modifier = Modifier.weight(1f),
            onClick = onErase
        )
        PaperToolButton(
            label = if (isNoteMode) "Notiz: AN" else "Notizen",
            iconText = "✎",
            enabled = true,
            isActive = isNoteMode,
            modifier = Modifier.weight(1f),
            onClick = onToggleNote
        )
        PaperToolButton(
            label = "Tipp",
            iconText = "★",
            enabled = true,
            isActive = false,
            modifier = Modifier.weight(1f),
            onClick = onHint
        )
    }
}

@Composable
private fun PaperToolButton(
    label: String,
    iconText: String,
    enabled: Boolean,
    isActive: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bg = when {
        isActive -> InkBlack
        else -> PaperCard
    }
    val fg = when {
        isActive -> PaperBackground
        !enabled -> BorderThin
        else -> InkBlack
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .border(1.dp, if (enabled || isActive) InkBlack else BorderThin, RoundedCornerShape(6.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = iconText,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = fg
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontFamily = FontFamily.Serif,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = fg,
            maxLines = 1
        )
    }
}

@Composable
private fun NumberInputBar(
    completedDigits: Set<Int>,
    isNoteMode: Boolean,
    onNumberClick: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        for (num in 1..9) {
            val isCompleted = completedDigits.contains(num) && !isNoteMode
            val bgColor = if (isCompleted) PaperBackground else PaperCard
            val borderColor = if (isCompleted) BorderThin else InkBlack
            val textColor = when {
                isCompleted -> BorderThin
                isNoteMode -> InkMuted
                else -> PenBlue
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .aspectRatio(0.75f)
                    .clip(RoundedCornerShape(6.dp))
                    .background(bgColor)
                    .border(1.2.dp, borderColor, RoundedCornerShape(6.dp))
                    .clickable { onNumberClick(num) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = num.toString(),
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    color = textColor
                )
            }
        }
    }
}

@Composable
private fun StatisticsPaperDialog(
    stats: UserStats,
    initialDifficulty: Difficulty,
    onResetStats: () -> Unit,
    onDismiss: () -> Unit
) {
    var selectedDiff by remember { mutableStateOf(initialDifficulty) }
    var confirmReset by remember { mutableStateOf(false) }
    val diffStats = stats.byDifficulty[selectedDiff] ?: DifficultyStats(selectedDiff)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PaperBackground,
        titleContentColor = InkBlack,
        textContentColor = InkBlack,
        title = {
            Column {
                Text(
                    text = "Spieler-Statistik",
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                HorizontalDivider(thickness = 1.2.dp, color = InkBlack)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Serien-Übersicht (global über alle Stufen)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(PaperCard)
                        .border(1.dp, BorderThin, RoundedCornerShape(6.dp))
                        .padding(vertical = 8.dp, horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${stats.currentStreak}",
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = PenBlue
                        )
                        Text(
                            text = "Aktuelle Serie",
                            fontFamily = FontFamily.Serif,
                            fontSize = 11.sp,
                            color = InkMuted
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${stats.bestStreak}",
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = InkBlack
                        )
                        Text(
                            text = "Beste Serie",
                            fontFamily = FontFamily.Serif,
                            fontSize = 11.sp,
                            color = InkMuted
                        )
                    }
                }

                // Tabs für die 4 Schwierigkeitsgrade
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Difficulty.entries.forEach { diff ->
                        val isSelected = diff == selectedDiff
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (isSelected) InkBlack else PaperCard)
                                .border(1.dp, InkBlack, RoundedCornerShape(4.dp))
                                .clickable { selectedDiff = diff }
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = diff.label,
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.5.sp,
                                color = if (isSelected) PaperBackground else InkBlack,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Kennzahlen der gewählten Stufe
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(PaperCard)
                        .border(1.dp, InkBlack, RoundedCornerShape(6.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatRow("Begonnene Spiele", "${diffStats.gamesStarted}")
                    StatRow("Gelöste Rätsel", "${diffStats.gamesWon} (${diffStats.winRatePercent} %)")
                    StatRow("Fehlerfrei gelöst", "${diffStats.flawlessWins}")
                    HorizontalDivider(thickness = 0.5.dp, color = BorderThin)
                    StatRow(
                        "Beste Zeit",
                        if (diffStats.bestTimeSeconds > 0L) formatTime(diffStats.bestTimeSeconds) else "—"
                    )
                    StatRow(
                        "Durchschnittszeit",
                        if (diffStats.averageTimeSeconds > 0L) formatTime(diffStats.averageTimeSeconds) else "—"
                    )
                }

                if (confirmReset) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Wirklich zurücksetzen?",
                            fontFamily = FontFamily.Serif,
                            fontSize = 12.sp,
                            color = StampRed
                        )
                        TextButton(onClick = {
                            onResetStats()
                            confirmReset = false
                        }) {
                            Text(
                                text = "Ja, löschen",
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                                color = StampRed
                            )
                        }
                    }
                }
            }
        },
        dismissButton = {
            if (!confirmReset) {
                TextButton(onClick = { confirmReset = true }) {
                    Text(
                        text = "Zurücksetzen",
                        fontFamily = FontFamily.Serif,
                        color = InkMuted,
                        fontSize = 12.5.sp
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Schließen",
                    fontFamily = FontFamily.Serif,
                    color = InkBlack,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    )
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontFamily = FontFamily.Serif,
            fontSize = 13.5.sp,
            color = InkMuted
        )
        Text(
            text = value,
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
            fontSize = 13.5.sp,
            color = InkBlack
        )
    }
}

@Composable
private fun NewGamePaperDialog(
    currentDifficulty: Difficulty,
    isInitialStart: Boolean,
    onSelectDifficulty: (Difficulty) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!isInitialStart) onDismiss() },
        containerColor = PaperBackground,
        titleContentColor = InkBlack,
        textContentColor = InkBlack,
        title = {
            Column {
                Text(
                    text = if (isInitialStart) "Schwierigkeitsgrad wählen" else "Neues Rätsel wählen",
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                HorizontalDivider(thickness = 1.dp, color = InkBlack)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (isInitialStart) {
                        "Willkommen! Wähle eine Schwierigkeitsstufe für dein neues Sudoku:"
                    } else {
                        "Jedes Sudoku wird frisch generiert und hat garantiert eine eindeutige Lösung:"
                    },
                    fontFamily = FontFamily.Serif,
                    fontSize = 13.sp,
                    color = InkMuted
                )
                Spacer(modifier = Modifier.height(4.dp))
                Difficulty.entries.forEach { diff ->
                    val isCurrent = !isInitialStart && diff == currentDifficulty
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isCurrent) PaperSelectedCell else PaperCard)
                            .border(1.dp, InkBlack, RoundedCornerShape(6.dp))
                            .clickable { onSelectDifficulty(diff) }
                            .padding(vertical = 12.dp, horizontal = 14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = diff.label,
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = InkBlack
                            )
                            Text(
                                text = "${81 - diff.cluesToRemove} Vorgaben",
                                fontFamily = FontFamily.Serif,
                                fontStyle = FontStyle.Italic,
                                fontSize = 13.sp,
                                color = InkMuted
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (!isInitialStart) {
                TextButton(onClick = onDismiss) {
                    Text(
                        text = "Abbrechen",
                        fontFamily = FontFamily.Serif,
                        color = InkBlack,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    )
}

@Composable
private fun VictoryPaperDialog(
    difficulty: Difficulty,
    elapsedSeconds: Long,
    mistakes: Int,
    hintsUsed: Int,
    isNewBestTime: Boolean,
    stats: UserStats,
    onOpenStats: () -> Unit,
    onPlayAgain: (Difficulty) -> Unit
) {
    val diffStats = stats.byDifficulty[difficulty]
    AlertDialog(
        onDismissRequest = {},
        containerColor = PaperBackground,
        titleContentColor = InkBlack,
        textContentColor = InkBlack,
        title = {
            Column {
                Text(
                    text = if (isNewBestTime) "Neuer Rekord!" else "Rätsel gelöst!",
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    color = if (isNewBestTime) PenBlue else InkBlack
                )
                Spacer(modifier = Modifier.height(4.dp))
                HorizontalDivider(thickness = 1.5.dp, color = InkBlack)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Herzlichen Glückwunsch! Du hast das Sudoku vollständig und fehlerfrei gelöst.",
                    fontFamily = FontFamily.Serif,
                    fontSize = 14.sp,
                    color = InkBlack
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "• Schwierigkeit: ${difficulty.label}",
                    fontFamily = FontFamily.Serif,
                    fontSize = 13.5.sp
                )
                Text(
                    text = "• Zeit: ${formatTime(elapsedSeconds)}" +
                        if (isNewBestTime) " (Neue Bestzeit!)" else "",
                    fontFamily = FontFamily.Serif,
                    fontWeight = if (isNewBestTime) FontWeight.Bold else FontWeight.Normal,
                    fontSize = 13.5.sp
                )
                if (diffStats != null && diffStats.bestTimeSeconds > 0L) {
                    Text(
                        text = "• Beste Zeit (${difficulty.label}): ${formatTime(diffStats.bestTimeSeconds)}",
                        fontFamily = FontFamily.Serif,
                        fontSize = 13.sp,
                        color = InkMuted
                    )
                }
                Text(
                    text = "• Fehler: $mistakes  |  Tipps: $hintsUsed",
                    fontFamily = FontFamily.Serif,
                    fontSize = 13.5.sp
                )
                Text(
                    text = "• Aktuelle Siegesserie: ${stats.currentStreak}",
                    fontFamily = FontFamily.Serif,
                    fontSize = 13.5.sp
                )

                Spacer(modifier = Modifier.height(6.dp))
                HorizontalDivider(thickness = 0.8.dp, color = BorderThin)
                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = "Nächstes Spiel starten:",
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = InkBlack
                )

                // 2x2 Auswahl für den nächsten Schwierigkeitsgrad direkt im Gewinn-Dialog
                val diffs = Difficulty.entries
                for (row in 0 until 2) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (col in 0 until 2) {
                            val d = diffs[row * 2 + col]
                            val isSameDiff = d == difficulty
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isSameDiff) InkBlack else PaperCard)
                                    .border(1.dp, InkBlack, RoundedCornerShape(6.dp))
                                    .clickable { onPlayAgain(d) }
                                    .padding(vertical = 9.dp, horizontal = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = d.label,
                                    fontFamily = FontFamily.Serif,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    color = if (isSameDiff) PaperBackground else InkBlack
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onOpenStats) {
                Text(
                    text = "Statistik ansehen",
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.SemiBold,
                    color = InkBlack
                )
            }
        }
    )
}

private fun formatTime(seconds: Long): String {
    val mins = seconds / 60
    val secs = seconds % 60
    return "%02d:%02d".format(mins, secs)
}
