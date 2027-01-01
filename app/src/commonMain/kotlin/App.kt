package com.android.consolevandeorganisator

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

public var currentSection = 0

@Preview
@Composable
fun App() {
    MaterialTheme {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFEDE3F7))
        ) {
            // Левая панель навигации
            Column(
                modifier = Modifier
                    .width(280.dp)
                    .fillMaxHeight()
                    .background(Color(0xFF1B4332))
                    .padding(vertical = 20.dp, horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Логотип и название проекта
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    WavesLogo()
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Открытый берег",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = "Пульт организатора",
                            color = Color(0xFFEDE3F7),
                            fontStyle = FontStyle.Italic,
                            fontSize = 12.sp
                        )
                    }
                }

                val sections = listOf(
                    "Главная",
                    "Ресурсы",
                    "Бронирования",
                    "Волонтёры",
                    "Настройки"
                )

                sections.forEachIndexed { index, label ->
                    Button(
                        onClick = { currentSection = index },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFEDE3F7),
                            contentColor = Color(0xFF1B4332)
                        )
                    ) {
                        Text(
                            text = label,
                            modifier = Modifier.fillMaxWidth(),
                            fontSize = 14.sp,
                            textAlign = TextAlign.Start,
                            lineHeight = 18.sp
                        )
                    }
                }
            }

            // Основная рабочая область
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(28.dp),
                contentAlignment = Alignment.TopStart
            ) {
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
