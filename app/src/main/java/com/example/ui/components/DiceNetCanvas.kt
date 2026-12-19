package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.DiceOrientation
import com.example.model.DieFacePosition
import com.example.ui.theme.DieBodyDark
import com.example.ui.theme.DieBodyTop
import com.example.ui.theme.DiePairA
import com.example.ui.theme.DiePairB
import com.example.ui.theme.DiePairC
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.IvoryPip
import com.example.ui.theme.MutedSteel

private fun pairColorForFace(face: Int): Color = when (face) {
    1, 6 -> DiePairA // Cyan
    2, 5 -> DiePairB // Mint
    else -> DiePairC // Amber
}

@Composable
fun DiceNetView(
    orientation: DiceOrientation,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // Row 1: BACK
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
        ) {
            NetCell(position = DieFacePosition.BACK, value = orientation.back)
        }

        // Row 2: LEFT - TOP - RIGHT
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NetCell(position = DieFacePosition.LEFT, value = orientation.left)
            NetCell(position = DieFacePosition.TOP, value = orientation.top, isPrimary = true)
            NetCell(position = DieFacePosition.RIGHT, value = orientation.right)
        }

        // Row 3: FRONT
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
        ) {
            NetCell(position = DieFacePosition.FRONT, value = orientation.front)
        }

        // Row 4: BOTTOM
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
        ) {
            NetCell(position = DieFacePosition.BOTTOM, value = orientation.bottom)
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Opposite-sum connector legend
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PairLegendChip("1 ↔ 6", DiePairA)
            PairLegendChip("2 ↔ 5", DiePairB)
            PairLegendChip("3 ↔ 4", DiePairC)
        }

        // Subtle folding indicator
        Canvas(
            modifier = Modifier
                .fillMaxWidth(0.7f)
                .height(8.dp),
        ) {
            drawLine(
                color = HairlineBorder,
                start = Offset(0f, size.height / 2f),
                end = Offset(size.width, size.height / 2f),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)),
            )
        }
        Text(
            text = "Color pairs always sit opposite and sum to 7",
            style = MaterialTheme.typography.bodySmall,
            color = MutedSteel,
        )
    }
}

@Composable
private fun NetCell(
    position: DieFacePosition,
    value: Int,
    isPrimary: Boolean = false,
) {
    val pairColor = pairColorForFace(value)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .size(78.dp)
            .background(
                color = if (isPrimary) DieBodyTop else DieBodyDark,
                shape = RoundedCornerShape(14.dp),
            )
            .border(
                width = if (isPrimary) 2.dp else 1.dp,
                color = pairColor.copy(alpha = if (isPrimary) 1f else 0.55f),
                shape = RoundedCornerShape(14.dp),
            )
            .padding(6.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = position.label,
                style = MaterialTheme.typography.labelSmall,
                color = if (isPrimary) pairColor else MutedSteel,
            )
            Text(
                text = "$value",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = pairColor,
            )
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .aspectRatio(1f)
                .padding(top = 2.dp),
            contentAlignment = Alignment.Center,
        ) {
            DiePipFace(
                value = value,
                accentColor = pairColor.copy(alpha = 0.25f),
                backgroundColor = Color.Transparent,
                pipColor = IvoryPip,
                borderWidth = 0.dp,
            )
        }
    }
}

@Composable
private fun PairLegendChip(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .background(color.copy(alpha = 0.12f), RoundedCornerShape(999.dp))
            .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color, CircleShape),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
        )
    }
}
