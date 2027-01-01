package com.android.consolevandeorganisator

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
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

var currentSection by mutableIntStateOf(0)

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
                    Spacer(Modifier.padding(4.dp))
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
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if(index==currentSection) Color(0xFFDCEEDC) else Color(0xFFEDE3F7),
                            contentColor = Color(0xFF1B4332)
                        )
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Маркер показывается только у активного раздела.
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .height(20.dp)
                                    .background(
                                        color = if (currentSection == index) Color(0xFF1B4332) else Color.Transparent,
                                        shape = RoundedCornerShape(2.dp)
                                    )
                            )
                            NavigationIcon(index)
                            Text(
                                text = label,
                                modifier = Modifier.weight(1f),
                                fontSize = 14.sp,
                                textAlign = TextAlign.Start,
                                lineHeight = 18.sp
                            )
                        }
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
private fun NavigationIcon(
    index: Int,
    color: Color = Color(0xFF1B4332)
) {
    Canvas(modifier = Modifier.size(22.dp)) {
        val stroke = 1.8.dp.toPx()
        val left = size.width * 0.12f
        val top = size.height * 0.12f
        val right = size.width * 0.88f
        val bottom = size.height * 0.88f

        when (index) {
            0 -> {
                val roof = Path().apply {
                    moveTo(left, size.height * 0.48f)
                    lineTo(size.width * 0.5f, top)
                    lineTo(right, size.height * 0.48f)
                }
                drawPath(roof, color, style = Stroke(stroke, cap = StrokeCap.Round))
                drawLine(color, Offset(size.width * 0.25f, size.height * 0.43f), Offset(size.width * 0.25f, bottom), stroke)
                drawLine(color, Offset(size.width * 0.75f, size.height * 0.43f), Offset(size.width * 0.75f, bottom), stroke)
                drawLine(color, Offset(size.width * 0.25f, bottom), Offset(size.width * 0.75f, bottom), stroke)
                drawRect(color, topLeft = Offset(size.width * 0.43f, size.height * 0.62f), size = androidx.compose.ui.geometry.Size(size.width * 0.14f, size.height * 0.26f), style = Stroke(stroke))
            }
            1 -> {
                drawRect(color, Offset(size.width * 0.12f, size.height * 0.18f), androidx.compose.ui.geometry.Size(size.width * 0.32f, size.height * 0.28f), style = Stroke(stroke))
                drawRect(color, Offset(size.width * 0.56f, size.height * 0.18f), androidx.compose.ui.geometry.Size(size.width * 0.32f, size.height * 0.28f), style = Stroke(stroke))
                drawRect(color, Offset(size.width * 0.12f, size.height * 0.56f), androidx.compose.ui.geometry.Size(size.width * 0.32f, size.height * 0.28f), style = Stroke(stroke))
                drawRect(color, Offset(size.width * 0.56f, size.height * 0.56f), androidx.compose.ui.geometry.Size(size.width * 0.32f, size.height * 0.28f), style = Stroke(stroke))
            }
            2 -> {
                drawRoundRect(color, Offset(size.width * 0.12f, size.height * 0.2f), androidx.compose.ui.geometry.Size(size.width * 0.76f, size.height * 0.68f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(stroke), style = Stroke(stroke))
                drawLine(color, Offset(size.width * 0.12f, size.height * 0.42f), Offset(size.width * 0.88f, size.height * 0.42f), stroke)
                drawLine(color, Offset(size.width * 0.32f, size.height * 0.1f), Offset(size.width * 0.32f, size.height * 0.3f), stroke)
                drawLine(color, Offset(size.width * 0.68f, size.height * 0.1f), Offset(size.width * 0.68f, size.height * 0.3f), stroke)
            }
            3 -> {
                drawCircle(color, radius = size.width * 0.16f, center = Offset(size.width * 0.5f, size.height * 0.3f), style = Stroke(stroke))
                val body = Path().apply {
                    moveTo(size.width * 0.16f, bottom)
                    cubicTo(size.width * 0.16f, size.height * 0.56f, size.width * 0.32f, size.height * 0.5f, size.width * 0.5f, size.height * 0.5f)
                    cubicTo(size.width * 0.68f, size.height * 0.5f, size.width * 0.84f, size.height * 0.56f, size.width * 0.84f, bottom)
                }
                drawPath(body, color, style = Stroke(stroke, cap = StrokeCap.Round))
            }
            4 -> {
                drawCircle(color, radius = size.width * 0.22f, style = Stroke(stroke))
                drawCircle(color, radius = size.width * 0.08f)
                repeat(8) { i ->
                    val angle = i * (Math.PI / 4.0)
                    val inner = size.width * 0.29f
                    val outer = size.width * 0.42f
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    drawLine(
                        color,
                        Offset(cx + kotlin.math.cos(angle).toFloat() * inner, cy + kotlin.math.sin(angle).toFloat() * inner),
                        Offset(cx + kotlin.math.cos(angle).toFloat() * outer, cy + kotlin.math.sin(angle).toFloat() * outer),
                        stroke,
                        cap = StrokeCap.Round
                    )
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
