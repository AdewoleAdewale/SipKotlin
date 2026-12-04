package com.sipcore.mobile

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import com.sipcore.mobile.ui.theme.SIPCoreTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush

class SplashActivity : ComponentActivity() {

    private var navigationJob: Job? = null
    private var hasNavigated = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            SIPCoreTheme {
                SplashScreen()
            }
        }

        navigateOnce()
    }

    private fun navigateOnce() {
        if (hasNavigated || navigationJob?.isActive == true) {
            return
        }

        navigationJob =
            lifecycleScope.launch {
                delay(2200)

                if (
                    hasNavigated ||
                    isFinishing ||
                    isDestroyed
                ) {
                    return@launch
                }

                hasNavigated = true

                val mainIntent =
                    Intent(
                        this@SplashActivity,
                        MainActivity::class.java
                    ).apply {
                        flags =
                            Intent.FLAG_ACTIVITY_CLEAR_TOP or
                                    Intent.FLAG_ACTIVITY_SINGLE_TOP
                    }

                startActivity(mainIntent)
                finish()
            }
    }

    override fun onDestroy() {
        navigationJob?.cancel()
        navigationJob = null
        super.onDestroy()
    }
}

@Composable
fun SplashScreen() {
    val infinite = rememberInfiniteTransition(label = "splashAnim")

    val pulseAlpha by infinite.animateFloat(
        initialValue = 0.70f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    val glowScale by infinite.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowScale"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF070D1B),
                        Color(0xFF0F172A),
                        Color(0xFF091226)
                    )
                )
            )
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(AuroraPalette.Cyan.copy(alpha = 0.20f), Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.15f),
                        radius = size.width * 0.75f * glowScale
                    ),
                    radius = size.width * 0.75f * glowScale,
                    center = Offset(size.width * 0.85f, size.height * 0.15f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(AuroraPalette.Violet.copy(alpha = 0.22f), Color.Transparent),
                        center = Offset(size.width * 0.15f, size.height * 0.85f),
                        radius = size.width * 0.70f * glowScale
                    ),
                    radius = size.width * 0.70f * glowScale,
                    center = Offset(size.width * 0.15f, size.height * 0.85f)
                )
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Elevated glassmorphic logo box
        Box(
            modifier = Modifier
                .size(136.dp)
                .clip(RoundedCornerShape(32.dp))
                .background(Color(0xFF1E293B).copy(alpha = 0.80f))
                .border(
                    BorderStroke(
                        1.5.dp,
                        Brush.linearGradient(
                            listOf(
                                Color.White.copy(alpha = 0.35f),
                                Color.White.copy(alpha = 0.08f)
                            )
                        )
                    ),
                    RoundedCornerShape(32.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.sipcore_logo),
                contentDescription = "SIPCore Logo",
                modifier = Modifier.size(92.dp),
                contentScale = ContentScale.Fit
            )
        }

        Spacer(Modifier.height(32.dp))

        Text(
            text = "SIPCore",
            color = Color.White,
            fontSize = 40.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.sp,
            modifier = Modifier.alpha(pulseAlpha)
        )

        Spacer(Modifier.height(10.dp))

        // Badge pill for enterprise tagline
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(AuroraPalette.Cyan.copy(alpha = 0.14f))
                .border(BorderStroke(1.dp, AuroraPalette.Cyan.copy(alpha = 0.32f)), RoundedCornerShape(50))
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            Text(
                text = "ENTERPRISE SECURE COMMUNICATIONS",
                color = AuroraPalette.Cyan,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.2.sp
            )
        }

        Spacer(Modifier.height(64.dp))

        // Modern 3-dot glowing wave indicator
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(3) { index ->
                val dotAlpha by infinite.animateFloat(
                    initialValue = 0.25f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(
                            durationMillis = 600,
                            delayMillis = index * 180
                        ),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "dot-$index"
                )

                Box(
                    modifier = Modifier
                        .size(if (index == 1) 12.dp else 9.dp)
                        .clip(RoundedCornerShape(100.dp))
                        .background(
                            if (index == 1) AuroraPalette.Cyan.copy(alpha = dotAlpha)
                            else AuroraPalette.Violet.copy(alpha = dotAlpha)
                        )
                )
            }
        }

        Spacer(Modifier.height(72.dp))

        Text(
            text = "POWERED BY SOFTWORKS LLC",
            color = Color.White.copy(alpha = 0.45f),
            fontSize = 11.sp,
            letterSpacing = 1.5.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
