package com.dadeyar.studio.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.dadeyar.studio.R
import kotlinx.coroutines.delay

@Composable
fun SplashScreenOverlay(
    visible: Boolean,
    onFinished: () -> Unit
) {
    val scale = remember { Animatable(0.86f) }
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        alpha.animateTo(1f, animationSpec = tween(520, easing = FastOutSlowInEasing))
        scale.animateTo(1.0f, animationSpec = tween(720, easing = FastOutSlowInEasing))
        delay(1150L)
        onFinished()
    }

    AnimatedVisibility(
        visible = visible,
        exit = fadeOut(animationSpec = tween(420))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        listOf(Color(0xFF0E1B3D), Color(0xFF070C1B), Color(0xFF03060E))
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .padding(32.dp)
                    .alpha(alpha.value)
                    .scale(scale.value)
            ) {
                Box(
                    modifier = Modifier
                        .size(260.dp)
                        .clip(RoundedCornerShape(44.dp))
                        .border(
                            width = 2.dp,
                            brush = Brush.linearGradient(
                                listOf(Color(0xFF22D3EE), Color(0xFF3B82F6), Color(0xFF6366F1))
                            ),
                            shape = RoundedCornerShape(44.dp)
                        )
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.splash_brand_logo),
                        contentDescription = "داده‌یار استادیو",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Spacer(Modifier.height(26.dp))
                Text(
                    text = "داده‌یار استادیو",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "راهکار های داده یار • استودیوی جامع تبلیغات و موشن‌گرافیک",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF67E8F9)
                )
                Spacer(Modifier.height(24.dp))
                LinearProgressIndicator(
                    modifier = Modifier
                        .width(220.dp)
                        .height(5.dp)
                        .clip(CircleShape),
                    color = Color(0xFF22D3EE),
                    trackColor = Color(0xFF1E293B)
                )
            }
        }
    }
}
