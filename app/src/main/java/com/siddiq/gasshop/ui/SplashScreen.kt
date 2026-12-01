package com.siddiq.gasshop.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.siddiq.gasshop.R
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
        Image(
            painter = painterResource(R.drawable.splash_bg),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 28.dp, vertical = 56.dp),
            verticalArrangement = Arrangement.Top,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(R.drawable.logo),
                contentDescription = "Logo",
                modifier = Modifier.size(104.dp).padding(bottom = 10.dp)
            )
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
