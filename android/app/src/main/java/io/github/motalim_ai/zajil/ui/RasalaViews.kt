package io.github.motalim_ai.zajil.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.motalim_ai.zajil.R
import io.github.motalim_ai.zajil.update.AppUpdate
import io.github.motalim_ai.zajil.update.ReleaseUpdate
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The screen that stands between the user and the app when the owner published
 * a newer release (owner's request, 2027-01-01). It only appears when a newer
 * version is confirmed *and* its APK is there — the check that got us here
 * ([ReleaseUpdate.blocking]) answers null for everything else, so no network
 * and no server never keep the app shut.
 */
@Composable
fun BlockedUpdate(latest: ReleaseUpdate.Latest) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    Box(
        Modifier.fillMaxSize().background(Z.colors.sunken).padding(28.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.widthIn(max = 420.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            ZText(
                stringResource(R.string.update_block_title),
                size = 20.sp,
                weight = FontWeight.Bold,
                align = TextAlign.Center,
            )
            Spacer(Modifier.height(12.dp))
            ZText(
                stringResource(R.string.update_block_body),
                size = 14.5.sp,
                color = Z.colors.muted,
                align = TextAlign.Center,
            )
            if (failed) {
                Spacer(Modifier.height(10.dp))
                ZText(
                    stringResource(R.string.update_block_failed),
                    size = 13.sp,
                    color = Z.colors.red,
                    align = TextAlign.Center,
                )
            }
            Spacer(Modifier.height(22.dp))
            MainButton(
                stringResource(if (busy) R.string.update_block_downloading else R.string.update_block_button),
                onClick = {
                    busy = true
                    failed = false
                    scope.launch {
                        val apk = withContext(Dispatchers.IO) {
                            ReleaseUpdate.download(
                                latest,
                                File(context.cacheDir, "rassala-${latest.versionCode}.apk"),
                            )
                        }
                        busy = false
                        if (apk != null) {
                            AppUpdate.install(context, apk)
                        } else {
                            failed = true
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !busy,
            )
        }
    }
}
