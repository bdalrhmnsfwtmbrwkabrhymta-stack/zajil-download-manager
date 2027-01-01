package io.github.motalim_ai.zajil.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import io.github.motalim_ai.zajil.BuildConfig
import io.github.motalim_ai.zajil.R
import io.github.motalim_ai.zajil.update.AppUpdate
import io.github.motalim_ai.zajil.update.UpdateFeed
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * عرض نسخة جديدة — **مش بوابة** (طلب المالك، 2027-01-01): الشاشة الرئيسية
 * شغالة وراه، والمستخدم يختار «تحديث الآن» أو «لاحقًا». «لاحقًا» بيسجّل رقم
 * النسخة فما يتسألش عنها تاني، وقفل النافذة من غير اختيار = «لاحقًا» برضه.
 * مفيش أي حالة بتمنع فتح التطبيق: العرض ده بيظهر بس لما يكون فيه نسخة أحدث
 * متأكَّدة، ولو مفيش شبكة أو السيرفر وقع ما بيظهرش أصلاً.
 */
@Composable
fun UpdateOffer(offer: UpdateFeed.Offer, onLater: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf<UpdateFeed.Reason?>(null) }
    // أندرويد بيرفض التثبيت بعد ما التطبيق يبعت الملف (توقيع، مساحة، إذن) —
    // السبب بيوصل من UpdateReceiver، وهنا بنعرضه في نفس الرسالة.
    var awaitingInstall by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        AppUpdate.state.collect { st ->
            if (st is AppUpdate.State.Failed && awaitingInstall) {
                awaitingInstall = false
                failure = UpdateFeed.Reason.Install
            }
        }
    }
    Dialog(onDismissRequest = { if (!busy) onLater() }) {
        Column(
            Modifier
                .widthIn(max = 400.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(Z.colors.surface)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ZText(
                stringResource(R.string.update_offer_title),
                size = 19.sp,
                weight = FontWeight.Bold,
                align = TextAlign.Center,
            )
            Spacer(Modifier.height(10.dp))
            ZText(
                stringResource(
                    R.string.update_offer_body,
                    offer.versionName.ifEmpty { offer.versionCode.toString() },
                ),
                size = 14.sp,
                color = Z.colors.muted,
                align = TextAlign.Center,
            )
            val reason = failure
            if (reason != null) {
                Spacer(Modifier.height(10.dp))
                ZText(
                    stringResource(
                        when (reason) {
                            UpdateFeed.Reason.Download -> R.string.update_reason_download
                            UpdateFeed.Reason.NotApk -> R.string.update_reason_not_apk
                            UpdateFeed.Reason.WrongApp -> R.string.update_reason_wrong_app
                            UpdateFeed.Reason.NotNewer -> R.string.update_reason_not_newer
                            UpdateFeed.Reason.Install -> R.string.update_reason_install
                        },
                        offer.versionCode,
                        BuildConfig.VERSION_CODE,
                    ),
                    size = 13.sp,
                    color = Z.colors.red,
                    align = TextAlign.Center,
                )
            }
            Spacer(Modifier.height(20.dp))
            MainButton(
                stringResource(if (busy) R.string.update_offer_downloading else R.string.update_offer_now),
                enabled = !busy,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    busy = true
                    failure = null
                    scope.launch {
                        val target = File(context.cacheDir, "rassala-${offer.versionCode}.apk")
                        // التنزيل وفحص الملف في الخلفية، وكل فشل بيرجع سببه
                        // الحقيقي — مش «خطأ» واحدة (طلب المالك، 2027-01-01).
                        val outcome = withContext(Dispatchers.IO) {
                            when (val got = UpdateFeed.fetch(offer, target)) {
                                is UpdateFeed.Outcome.Failed -> got.reason
                                is UpdateFeed.Outcome.Ready -> {
                                    val info = runCatching {
                                        context.packageManager.getPackageArchiveInfo(got.file.path, 0)
                                    }.getOrNull()
                                    val reason = when {
                                        info == null -> UpdateFeed.Reason.NotApk
                                        info.packageName != context.packageName -> UpdateFeed.Reason.WrongApp
                                        info.longVersionCode <= BuildConfig.VERSION_CODE -> UpdateFeed.Reason.NotNewer
                                        else -> null
                                    }
                                    if (reason != null) got.file.delete()
                                    reason
                                }
                            }
                        }
                        busy = false
                        if (outcome == null) {
                            awaitingInstall = true
                            AppUpdate.install(context, target)
                        } else {
                            failure = outcome
                        }
                    }
                },
            )
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                QuietButton(
                    stringResource(R.string.update_offer_later),
                    onClick = { if (!busy) onLater() },
                    modifier = Modifier.width(160.dp),
                )
            }
        }
    }
}
