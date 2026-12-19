package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.DiceMath
import com.example.model.DiceOrientation
import com.example.model.DieHandedness
import com.example.ui.CubeSenseUiState
import com.example.ui.components.DiceNetView
import com.example.ui.theme.DiePairA
import com.example.ui.theme.DiePairB
import com.example.ui.theme.DiePairC
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MintLock
import com.example.ui.theme.MutedSteel
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceElevated

@Composable
fun NetCalculatorScreen(
    state: CubeSenseUiState,
    onSelectHandedness: (DieHandedness) -> Unit,
    onSelectCalcTop: (Int) -> Unit,
    onSelectCalcFront: (Int) -> Unit,
    onApplySolved: (Int, Int) -> Unit,
    onAdjustDiceCount: (Int) -> Unit,
    onAdjustTargetSum: (Int) -> Unit,
    onAddScore: (Int) -> Unit,
    onResetTotal: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val solved = DiceOrientation.fromTopAndFront(
        top = state.calcTopSelection,
        front = state.calcFrontSelection,
        handedness = state.prefs.handedness,
    )
    val oddsPercent = DiceMath.sumProbability(state.multiDiceCount, state.targetSum) * 100.0
    val expected = DiceMath.expectedValue(state.multiDiceCount)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column {
                Text(
                    text = "Net & Face Math",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "Unfolded live die state, opposite-face solver, and roll odds",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSteel,
                )
            }
        }

        // 1. Live Unfolded Cross Net
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = SlateSurface,
                border = androidx.compose.foundation.BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "LIVE UNFOLDED NET",
                            style = MaterialTheme.typography.labelMedium,
                            color = MutedSteel,
                        )
                        Text(
                            text = state.orientation.summaryCode(),
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan,
                        )
                    }
                    DiceNetView(orientation = state.orientation)
                }
            }
        }

        // 2. Opposite & Adjacent Face Solver
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = SlateSurface,
                border = androidx.compose.foundation.BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "OPPOSITE & HIDDEN FACE SOLVER",
                        style = MaterialTheme.typography.labelMedium,
                        color = MutedSteel,
                    )

                    // Handedness toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        DieHandedness.entries.forEach { hand ->
                            val selected = state.prefs.handedness == hand
                            Surface(
                                onClick = { onSelectHandedness(hand) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) ElectricCyan.copy(alpha = 0.16f) else SlateSurfaceElevated,
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (selected) ElectricCyan else HairlineBorder,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("handedness_${hand.name.lowercase()}"),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                ) {
                                    Text(
                                        text = hand.shortLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) ElectricCyan else MutedSteel,
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = "Pick TOP face (opposite = 7 − top)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSteel,
                    )
                    FaceSelectorRow(
                        selected = state.calcTopSelection,
                        disabledFaces = emptySet(),
                        accent = ElectricCyan,
                        onSelect = onSelectCalcTop,
                        tagPrefix = "calc_top",
                    )

                    Text(
                        text = "Pick FRONT face (adjacent only)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSteel,
                    )
                    FaceSelectorRow(
                        selected = state.calcFrontSelection,
                        disabledFaces = setOf(state.calcTopSelection, 7 - state.calcTopSelection),
                        accent = MintLock,
                        onSelect = onSelectCalcFront,
                        tagPrefix = "calc_front",
                    )

                    if (solved != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(SlateSurfaceElevated, RoundedCornerShape(14.dp))
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            SolvedMiniValue("BOT", solved.bottom, DiePairA)
                            SolvedMiniValue("BACK", solved.back, DiePairB)
                            SolvedMiniValue("LEFT", solved.left, DiePairC)
                            SolvedMiniValue("RIGHT", solved.right, DiePairC)
                        }

                        Button(
                            onClick = { onApplySolved(solved.top, solved.front) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricCyan,
                                contentColor = ObsidianCanvas,
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("apply_solved_orientation_button"),
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Apply to 3D Tracker",
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }
        }

        // 3. Running Score & Multi-Die Odds Calculator
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = SlateSurface,
                border = androidx.compose.foundation.BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = "SCORE CALCULATOR",
                                style = MaterialTheme.typography.labelMedium,
                                color = MutedSteel,
                            )
                            Text(
                                text = "Total: ${state.runningTotal}",
                                style = MaterialTheme.typography.displayMedium,
                                color = MintLock,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilledTonalButton(
                                onClick = { onAddScore(state.orientation.top) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Text("+${state.orientation.top}", style = MaterialTheme.typography.labelLarge)
                            }
                            IconButton(
                                onClick = onResetTotal,
                                modifier = Modifier
                                    .background(SlateSurfaceElevated, RoundedCornerShape(12.dp))
                                    .border(1.dp, HairlineBorder, RoundedCornerShape(12.dp)),
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Reset total", tint = MutedSteel)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        for (v in 1..6) {
                            Surface(
                                onClick = { onAddScore(v) },
                                shape = RoundedCornerShape(10.dp),
                                color = SlateSurfaceElevated,
                                border = androidx.compose.foundation.BorderStroke(1.dp, HairlineBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "+$v",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "MULTI-DIE ODDS",
                        style = MaterialTheme.typography.labelMedium,
                        color = MutedSteel,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        StepperMetricBox(
                            title = "DICE",
                            value = "${state.multiDiceCount}d6",
                            onMinus = { onAdjustDiceCount(-1) },
                            onPlus = { onAdjustDiceCount(1) },
                            modifier = Modifier.weight(1f),
                        )
                        StepperMetricBox(
                            title = "TARGET",
                            value = "${state.targetSum}",
                            onMinus = { onAdjustTargetSum(-1) },
                            onPlus = { onAdjustTargetSum(1) },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(SlateSurfaceElevated, RoundedCornerShape(14.dp))
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text("EXACT CHANCE", style = MaterialTheme.typography.labelSmall, color = MutedSteel)
                            Text(
                                text = "${"%.1f".format(oddsPercent)}%",
                                style = MaterialTheme.typography.headlineSmall,
                                color = SignalAmber,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("AVG SUM", style = MaterialTheme.typography.labelSmall, color = MutedSteel)
                            Text(
                                text = "%.1f".format(expected),
                                style = MaterialTheme.typography.headlineSmall,
                                color = ElectricCyan,
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun FaceSelectorRow(
    selected: Int,
    disabledFaces: Set<Int>,
    accent: androidx.compose.ui.graphics.Color,
    onSelect: (Int) -> Unit,
    tagPrefix: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        for (face in 1..6) {
            val disabled = face in disabledFaces
            val isSelected = face == selected
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        when {
                            isSelected -> accent.copy(alpha = 0.2f)
                            disabled -> ObsidianCanvas.copy(alpha = 0.5f)
                            else -> SlateSurfaceElevated
                        },
                    )
                    .border(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = when {
                            isSelected -> accent
                            disabled -> HairlineBorder.copy(alpha = 0.35f)
                            else -> HairlineBorder
                        },
                        shape = RoundedCornerShape(12.dp),
                    )
                    .clickable(enabled = !disabled) { onSelect(face) }
                    .testTag("${tagPrefix}_$face"),
            ) {
                Text(
                    text = "$face",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = when {
                        isSelected -> accent
                        disabled -> MutedSteel.copy(alpha = 0.3f)
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                )
            }
        }
    }
}

@Composable
private fun SolvedMiniValue(label: String, value: Int, color: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MutedSteel)
        Text(
            "$value",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = color,
        )
    }
}

@Composable
private fun StepperMetricBox(
    title: String,
    value: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .background(SlateSurfaceElevated, RoundedCornerShape(14.dp))
            .border(1.dp, HairlineBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        IconButton(onClick = onMinus) {
            Icon(Icons.Rounded.Remove, contentDescription = "Decrease $title", tint = ElectricCyan)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = MutedSteel)
            Text(value, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        }
        IconButton(onClick = onPlus) {
            Icon(Icons.Rounded.Add, contentDescription = "Increase $title", tint = ElectricCyan)
        }
    }
}
