package com.example.androidproject

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

/**
 * Indító képernyő: animált cím, közben a ViewModel eldönti, hogy az automatikus bejelentkezés sikerült-e.
 * Siker esetén a Home-ra, egyébként a Login-ra navigál.
 */
@Composable
fun SplashScreen(
    onNavigateToHome: () -> Unit,
    onNavigateToLogin: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SplashViewModel = viewModel()
) {
    // A ViewModel döntése (Home / Login); amíg null, még dolgozik az ellenőrzés.
    val destination by viewModel.destination.collectAsStateWithLifecycle()

    // Animációs értékek: áttetszőség és méret (0,8-ról 1-re nő, közben előtűnik).
    val alpha = remember { Animatable(0f) }
    val scale = remember { Animatable(0.8f) }

    LaunchedEffect(Unit) {
        alpha.animateTo(1f, tween(durationMillis = 900, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(Unit) {
        scale.animateTo(1f, tween(durationMillis = 900, easing = FastOutSlowInEasing))
    }

    // Amint megvan a döntés, meghívja a megfelelő navigációs callback-et.
    LaunchedEffect(destination) {
        when (destination) {
            SplashDestination.Home -> onNavigateToHome()
            SplashDestination.Login -> onNavigateToLogin()
            null -> Unit
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            // A kijelzett cím.
            text = "AndroidProject", // cseréld az app nevére
            style = MaterialTheme.typography.displaySmall,
            modifier = Modifier
                .alpha(alpha.value)
                .scale(scale.value)
        )
    }
}