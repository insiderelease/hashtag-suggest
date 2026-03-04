package com.hashtagsuggest.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hashtagsuggest.ui.theme.InstagramPink
import com.hashtagsuggest.ui.theme.InstagramPurple
import kotlinx.coroutines.delay

/**
 * Schermata Splash che mostra il logo e verifica lo stato della sessione.
 * 
 * @param onSessionChecked Callback chiamato dopo la verifica della sessione
 * @param hasValidSession Se la sessione è valida
 */
@Composable
fun SplashScreen(
    onSessionChecked: (Boolean) -> Unit,
    hasValidSession: Boolean
) {
    // Animazioni
    val scale = remember { Animatable(0f) }
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        // Animazione di entrata
        scale.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 500)
        )
        alpha.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 500)
        )

        // Attendi un po' per mostrare lo splash
        delay(1500)

        // Naviga alla schermata appropriata
        onSessionChecked(hasValidSession)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                    colors = listOf(InstagramPurple, InstagramPink)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Logo animato
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .scale(scale.value)
                    .alpha(alpha.value)
                    .background(
                        color = androidx.compose.ui.graphics.Color.White,
                        shape = androidx.compose.foundation.shape.CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "#",
                    fontSize = 60.sp,
                    fontWeight = FontWeight.Bold,
                    color = InstagramPink
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Nome app
            Text(
                text = "Hashtag Suggest",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = androidx.compose.ui.graphics.Color.White,
                modifier = Modifier.alpha(alpha.value)
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Sottotitolo
            Text(
                text = "Trova profili Instagram interessanti",
                fontSize = 16.sp,
                color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.8f),
                modifier = Modifier.alpha(alpha.value)
            )

            Spacer(modifier = Modifier.height(48.dp))

            // Loading indicator
            CircularProgressIndicator(
                color = androidx.compose.ui.graphics.Color.White,
                modifier = Modifier.alpha(alpha.value)
            )
        }
    }
}
