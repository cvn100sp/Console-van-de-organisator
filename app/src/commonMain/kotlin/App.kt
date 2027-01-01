package com.android.consolevandeorganisator

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import org.jetbrains.skia.Font
import org.jetbrains.skia.FontWeight

public var currentSection = 0

@Composable
fun App() {
    MaterialTheme {
        Box(
            modifier = Modifier.fillMaxSize()
                .background(Color(0xFF123D2A)),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier.padding(2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                WavesLogo()
                Text(
                    text = "Открытый берег",
                    color = Color.White,
                    fontWeight = FontWeight.BOLD
                )

                Button(
                    onClick = { currentSection = 0 }
                ) {
                    Text(text = "Главная")
                }
            }
        }
    }
}

@Composable
private fun WavesLogo(
    modifier: Modifier = Modifier,
    color: Color = Color(0xFF72D5D5)
) {
    Canvas(
        modifier = modifier.size(width = 52.dp, height = 36.dp)
    ) {
        val strokeWidth = 3.5.dp.toPx()
        val waveHeight = size.height / 3f

        repeat(3) { index ->
            val y = waveHeight * (index + 0.5f)
            val path = Path().apply {
                moveTo(0f, y)
                cubicTo(
                    size.width * 0.16f, y - waveHeight * 0.55f,
                    size.width * 0.25f, y - waveHeight * 0.55f,
                    size.width * 0.42f, y
                )
                cubicTo(
                    size.width * 0.58f, y + waveHeight * 0.55f,
                    size.width * 0.68f, y + waveHeight * 0.55f,
                    size.width, y
                )
            }

            drawPath(
                path = path,
                color = color,
                style = Stroke(
                    width = strokeWidth,
                    cap = StrokeCap.Round
                )
            )
        }
    }
}
