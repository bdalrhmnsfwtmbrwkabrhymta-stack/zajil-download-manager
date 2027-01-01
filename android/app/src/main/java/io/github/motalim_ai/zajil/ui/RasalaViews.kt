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
    var failed by remember { mutableStateOf(false) }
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
            if (failed) {
                Spacer(Modifier.height(10.dp))
                ZText(
                    stringResource(R.string.update_offer_failed),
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
                    failed = false
                    scope.launch {
                        val apk = withContext(Dispatchers.IO) {
                            UpdateFeed.download(
                                offer,
                                File(context.cacheDir, "rassala-${offer.versionCode}.apk"),
                            )
                        }
                        busy = false
                        // فحص الملف قبل ما نفتح المُثبِّت (طلب المالك، 2027-01-01):
                        // أندرويد بيرفض التثبيت فوق نسخة بنفس الرقم أو بباكدج
                        // مختلف، والمستخدم بيشوف «مش بيرضى يتثبت» من غير سبب.
                        // الملف اللي مش نسخة أحدث من نفس التطبيق بيتشال هنا.
                        val usable = apk != null && withContext(Dispatchers.IO) {
                            val info = runCatching {
                                context.packageManager.getPackageArchiveInfo(apk.path, 0)
                            }.getOrNull()
                            val ok = info != null &&
                                info.packageName == context.packageName &&
                                info.longVersionCode > BuildConfig.VERSION_CODE
                            if (!ok) apk.delete()
                            ok
                        }
                        if (usable) AppUpdate.install(context, apk!!) else failed = true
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
