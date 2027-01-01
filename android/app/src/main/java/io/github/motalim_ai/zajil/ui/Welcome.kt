package io.github.motalim_ai.zajil.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import io.github.motalim_ai.zajil.R

/**
 * شاشة الترحيب من تصميم المصمم: صورة واحدة كاملة زي ما هي، ولمسة في أي مكان
 * تكمّل. بتظهر مرة واحدة على أول تشغيل ([io.github.motalim_ai.zajil.downloads.AppPrefs.welcomed])
 * ومفيش أي عنصر تاني فوقها — مفيش تغيير في التصميم (طلب المالك، 2027-01-01).
 */
@Composable
fun WelcomeScreen(onStart: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xFF010C2A))
            .clickable(interactionSource = interaction, indication = null) { onStart() },
    ) {
        Image(
            painter = painterResource(R.drawable.rassala_welcome),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )
    }
}
