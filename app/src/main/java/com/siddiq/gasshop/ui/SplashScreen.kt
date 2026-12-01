package com.siddiq.gasshop.ui

import android.graphics.Typeface
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.text.font.FontFamily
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
                "SIDDIQ",
                style = TextStyle(
                    brush = Brush.verticalGradient(listOf(Color(0xFFFFE9A8), Color(0xFFFFB300), Color(0xFFE65100))),
                    fontSize = 50.sp,
                    fontFamily = FontFamily(Typeface.create("sans-serif-black", Typeface.NORMAL)),
                    letterSpacing = 9.sp,
                    shadow = Shadow(Color.Black, Offset(2f, 4f), 10f)
                )
            )
            Spacer(Modifier.height(10.dp))
            Box(Modifier.width(150.dp).height(2.dp).background(Color(0xFFFFB300)))
            Spacer(Modifier.height(14.dp))
            Text(
                "GAS CUTTING EQUIPMENTS",
                textAlign = TextAlign.Center,
                style = TextStyle(
                    color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif, letterSpacing = 2.sp,
                    shadow = Shadow(Color.Black, Offset(2f, 3f), 8f)
                )
            )
            Text(
                "& REGULATORS",
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp),
                style = TextStyle(
                    color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif, letterSpacing = 4.sp,
                    shadow = Shadow(Color.Black, Offset(2f, 3f), 8f)
                )
            )
            Text(
                "REPAIR INVENTORY",
                modifier = Modifier.padding(top = 16.dp),
                style = TextStyle(color = Color(0xFFCFD8DC), fontSize = 13.sp, letterSpacing = 5.sp, fontWeight = FontWeight.Medium)
            )
        }
    }
}
