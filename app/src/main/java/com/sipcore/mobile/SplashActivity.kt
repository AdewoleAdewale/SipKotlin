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
    val infinite =
        rememberInfiniteTransition(
            label = "pulse"
        )

    val alpha by infinite.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec =
            infiniteRepeatable(
                animation = tween(1400),
                repeatMode = RepeatMode.Reverse
            ),
        label = "alpha"
    )

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .background(SIPCoreColors.DarkBlue),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier =
                Modifier
                    .size(135.dp)
                    .clip(RoundedCornerShape(34.dp))
                    .background(
                        Color.White.copy(alpha = 0.12f)
                    ),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter =
                    painterResource(
                        id = R.drawable.sipcore_logo
                    ),
                contentDescription = "SIPCore Logo",
                modifier = Modifier.size(92.dp),
                contentScale = ContentScale.Fit
            )
        }

        Spacer(Modifier.height(30.dp))

        Text(
            text = "SIPCore",
            color = Color.White,
            fontSize = 42.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.alpha(alpha)
        )

        Spacer(Modifier.height(12.dp))

        Text(
            text = "Enterprise Secure Communications",
            color =
                Color.White.copy(
                    alpha = 0.78f
                ),
            fontSize = 16.sp
        )

        Spacer(Modifier.height(60.dp))

        Row(
            horizontalArrangement =
                Arrangement.spacedBy(10.dp),
            verticalAlignment =
                Alignment.CenterVertically
        ) {
            repeat(3) { index ->
                val dotAlpha by infinite.animateFloat(
                    initialValue = 0.25f,
                    targetValue = 1f,
                    animationSpec =
                        infiniteRepeatable(
                            animation =
                                tween(
                                    durationMillis = 600,
                                    delayMillis = index * 180
                                ),
                            repeatMode = RepeatMode.Reverse
                        ),
                    label = "dot-$index"
                )

                Box(
                    modifier =
                        Modifier
                            .size(
                                if (index == 1) {
                                    14.dp
                                } else {
                                    10.dp
                                }
                            )
                            .clip(
                                RoundedCornerShape(100.dp)
                            )
                            .background(
                                Color.White.copy(
                                    alpha = dotAlpha
                                )
                            )
                )
            }
        }

        Spacer(Modifier.height(90.dp))

        Text(
            text = "POWERED BY SOFTWORKS LLC",
            color =
                Color.White.copy(
                    alpha = 0.55f
                ),
            fontSize = 12.sp,
            letterSpacing = 1.sp
        )
    }
}
