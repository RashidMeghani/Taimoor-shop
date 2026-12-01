package com.siddiq.gasshop.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/** First screen: shop name over a gas-cutting themed background (drawn in code, no internet needed). */
@Composable
fun SplashScreen(onDone: () -> Unit) {
    LaunchedEffect(Unit) {
        delay(2800)
        onDone()
    }
    Box(
        Modifier
            .fillMaxSize()
            .clickable { onDone() }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawRect(
                Brush.verticalGradient(
                    listOf(Color(0xFF0B1118), Color(0xFF1B2631), Color(0xFF3A2410))
                )
            )
            // Workshop floor glow
            drawRect(
                Brush.verticalGradient(
                    listOf(Color.Transparent, Color(0x66FF8F00)),
                    startY = h * 0.65f, endY = h
                )
            )
            // Gas cylinders
            fun cylinder(cx: Float, base: Float, cw: Float, ch: Float, color: Color) {
                drawRoundRect(color, Offset(cx - cw / 2, base - ch), Size(cw, ch), CornerRadius(cw / 2.2f))
                drawRect(Color(0xFF9AA5B1), Offset(cx - cw * 0.15f, base - ch - cw * 0.25f), Size(cw * 0.3f, cw * 0.3f))
                drawRect(Color(0x33000000), Offset(cx - cw / 2, base - ch * 0.55f), Size(cw, ch * 0.05f))
            }
            cylinder(w * 0.12f, h * 0.97f, w * 0.14f, h * 0.30f, Color(0xFF1565C0))
            cylinder(w * 0.28f, h * 0.97f, w * 0.14f, h * 0.26f, Color(0xFFC62828))
            cylinder(w * 0.88f, h * 0.97f, w * 0.14f, h * 0.30f, Color(0xFF2E7D32))
            cylinder(w * 0.72f, h * 0.97f, w * 0.14f, h * 0.26f, Color(0xFF6D4C41))
            // Cutting torch flame
            val fx = w * 0.5f
            val fy = h * 0.80f
            val flame = Path().apply {
                moveTo(fx, fy - h * 0.14f)
                cubicTo(fx + w * 0.10f, fy - h * 0.05f, fx + w * 0.12f, fy, fx, fy + h * 0.06f)
                cubicTo(fx - w * 0.12f, fy, fx - w * 0.10f, fy - h * 0.05f, fx, fy - h * 0.14f)
                close()
            }
            drawPath(flame, Brush.verticalGradient(listOf(Color(0xFFFFD54F), Color(0xFFFF6F00)), fy - h * 0.14f, fy + h * 0.06f))
            val inner = Path().apply {
                moveTo(fx, fy - h * 0.06f)
                cubicTo(fx + w * 0.05f, fy - h * 0.02f, fx + w * 0.05f, fy + h * 0.01f, fx, fy + h * 0.045f)
                cubicTo(fx - w * 0.05f, fy + h * 0.01f, fx - w * 0.05f, fy - h * 0.02f, fx, fy - h * 0.06f)
                close()
            }
            drawPath(inner, Color(0xFF4FC3F7))
            // Sparks
            val sparks = listOf(
                0.40f to 0.70f, 0.60f to 0.68f, 0.46f to 0.62f, 0.56f to 0.60f,
                0.36f to 0.76f, 0.64f to 0.75f, 0.50f to 0.56f
            )
            for ((sx, sy) in sparks) drawCircle(Color(0xFFFFCA28), 4f, Offset(w * sx, h * sy))
        }
        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 28.dp, vertical = 90.dp),
            verticalArrangement = Arrangement.Top,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "Siddiq",
                style = TextStyle(
                    color = Color(0xFFFFB300), fontSize = 46.sp, fontWeight = FontWeight.ExtraBold,
                    shadow = Shadow(Color.Black, Offset(2f, 3f), 8f)
                )
            )
            Text(
                "Gas Cutting Equipments",
                textAlign = TextAlign.Center,
                style = TextStyle(
                    color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold,
                    shadow = Shadow(Color.Black, Offset(2f, 3f), 8f)
                )
            )
            Text(
                "& Regulators",
                textAlign = TextAlign.Center,
                style = TextStyle(
                    color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold,
                    shadow = Shadow(Color.Black, Offset(2f, 3f), 8f)
                )
            )
            Text(
                "Repair Inventory",
                modifier = Modifier.padding(top = 14.dp),
                style = TextStyle(color = Color(0xFFCFD8DC), fontSize = 16.sp, letterSpacing = 2.sp)
            )
        }
    }
}
