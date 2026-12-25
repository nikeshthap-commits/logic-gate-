package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkGridDot
import com.example.ui.theme.DarkPrimary
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SignalHighDark
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scale = remember { Animatable(0.84f) }
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        scale.animateTo(1f, animationSpec = tween(550, easing = FastOutSlowInEasing))
        alpha.animateTo(1f, animationSpec = tween(420))
        delay(1750L)
        onFinished()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0A0F1A), DarkBackground, Color(0xFF0D1829))
                )
            )
            .safeDrawingPadding()
            .testTag("splash_screen")
    ) {
        // Subtle schematic grid & glowing signal traces
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = 48f
            var x = 24f
            while (x < size.width) {
                var y = 24f
                while (y < size.height) {
                    drawCircle(DarkGridDot.copy(alpha = 0.55f), radius = 1.6f, center = Offset(x, y))
                    y += step
                }
                x += step
            }
            // Decorative schematic lines top and bottom
            drawLine(
                color = DarkPrimary.copy(alpha = 0.22f),
                start = Offset(0f, size.height * 0.22f),
                end = Offset(size.width * 0.42f, size.height * 0.22f),
                strokeWidth = 3f
            )
            drawCircle(DarkPrimary.copy(alpha = 0.4f), radius = 6f, center = Offset(size.width * 0.42f, size.height * 0.22f))
            drawLine(
                color = SignalHighDark.copy(alpha = 0.22f),
                start = Offset(size.width * 0.58f, size.height * 0.78f),
                end = Offset(size.width, size.height * 0.78f),
                strokeWidth = 3f
            )
            drawCircle(SignalHighDark.copy(alpha = 0.4f), radius = 6f, center = Offset(size.width * 0.58f, size.height * 0.78f))
        }

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = Color(0xFF0F172A),
                shadowElevation = 16.dp,
                modifier = Modifier
                    .size(120.dp)
                    .scale(scale.value)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_gatelab_icon_1798193352580),
                    contentDescription = "GateLab Logo",
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(28.dp))
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = Color(0xFFE8EEF7),
                modifier = Modifier.alpha(alpha.value.coerceAtLeast(0.4f))
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = stringResource(R.string.app_tagline),
                style = MaterialTheme.typography.bodyLarge,
                color = Color(0xFF8FA1B9)
            )

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = SignalHighDark.copy(alpha = 0.12f)
            ) {
                Text(
                    text = "100% OFFLINE • ANSI/IEEE SYMBOLS",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                    color = SignalHighDark,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }

            Spacer(modifier = Modifier.height(36.dp))

            Button(
                onClick = onFinished,
                colors = ButtonDefaults.buttonColors(
                    containerColor = DarkPrimary,
                    contentColor = Color(0xFF062028)
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("splash_enter_button")
            ) {
                Text(
                    text = "Open Simulator",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.credit_line),
                style = MaterialTheme.typography.titleSmall.copy(fontFamily = DisplayFontFamily),
                color = Color(0xFFE8EEF7)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Digital Logic Engineering Project",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                color = Color(0xFF6B7F99)
            )
        }
    }
}
