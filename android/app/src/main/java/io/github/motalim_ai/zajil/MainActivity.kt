package io.github.motalim_ai.zajil

import android.content.Intent
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import io.github.motalim_ai.zajil.browser.BrowserController
import io.github.motalim_ai.zajil.browser.Finds
import io.github.motalim_ai.zajil.browser.Found
import io.github.motalim_ai.zajil.browser.MediaKind
import io.github.motalim_ai.zajil.downloads.CopiedLinks
import io.github.motalim_ai.zajil.downloads.Links
import io.github.motalim_ai.zajil.downloads.Notifications
import io.github.motalim_ai.zajil.ui.Offer
import io.github.motalim_ai.zajil.ui.Source
import io.github.motalim_ai.zajil.ui.ZajilScreen
import io.github.motalim_ai.zajil.ui.ZajilTheme
import io.github.motalim_ai.zajil.ui.isDark
import io.github.motalim_ai.zajil.downloads.SalahAlarm
import io.github.motalim_ai.zajil.ui.UpdateOffer
import io.github.motalim_ai.zajil.ui.AppFontChoice
import io.github.motalim_ai.zajil.ui.LocalAppFont
import io.github.motalim_ai.zajil.ui.WelcomeScreen
import io.github.motalim_ai.zajil.ui.familyFor
import io.github.motalim_ai.zajil.update.UpdateFeed
import io.github.motalim_ai.zajil.video.VideoPages
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ZajilActivity() {
    /** The in-app browser (A6): its WebView lives as long as this window. */
    private val browser by lazy { BrowserController(this) }

    /** How many times a link was opened in the browser from a sheet: the screen goes to «Browse». */
    private val browseRequests = mutableIntStateOf(0)

    override val browses = true

    override fun openInBrowser(url: String) {
        browser.open(url)
        browseRequests.intValue++
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // التذكير الدوري بيتظبط كل مرة التطبيق يفتح، فلو المستخدم قفله أو غيّر
        // الفاصل، الحالة المحفوظة هي اللي بتسري.
        runCatching {
            val p = downloads.prefs.prefs.value
            SalahAlarm.schedule(this, if (p.salahReminders) p.salahIntervalMinutes else 0)
        }
        // منع تصوير الشاشة وتسجيلها في نسخة الإصدار بس (طلب المالك، 2027-01-01):
        // سكرين شوت = أسود، وتسجيل الشاشة = أسود، وما يظهرش في معاينة التطبيقات.
        // نسخة debug سايبة مفتوحة عشان الهارنس يقدر يصوّر ويوثّق.
        if (!BuildConfig.DEBUG) {
            window.setFlags(
                android.view.WindowManager.LayoutParams.FLAG_SECURE,
                android.view.WindowManager.LayoutParams.FLAG_SECURE,
            )
        }
        // نسخة معدّلة ما تشتغلش (طلب المالك، 2027-01-01): البصمة دي بتاعة
        // مفتاح المالك اللي كل نسخة اتسلّمت موقّعة بيه. أي توقيع تاني =
        // التطبيق بيتقفل قبل ما يعرض أي حاجة.
        if (!BuildConfig.DEBUG && !hasOwnerSignature()) {
            finish()
            return
        }
        // A page's own download: offered in the sheet, never started by the page.
        lifecycleScope.launch {
            browser.requests.collect { (url, link) -> offer.value = Offer(url, Source.Browser, link) }
        }
        enableEdgeToEdge()
        setContent {
            val prefs by downloads.prefs.prefs.collectAsStateWithLifecycle()
            val dark = isDark(prefs.look)
            // The status bar's icons follow the app's look, which may not be the system's.
            LaunchedEffect(dark) {
                val style = if (dark) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
            ZajilTheme(prefs.look) {
                // الخط المختار في الإعدادات بيوصل لكل نص عبر ZText.
                CompositionLocalProvider(
                    LocalAppFont provides familyFor(AppFontChoice.fromId(prefs.font)),
                ) {
                // نسخة جديدة: عرض اختياري، **مش بوابة** (طلب المالك، 2027-01-01).
                // مرة واحدة في اليوم على الأكثر، ولو المستخدم قال «لاحقًا» ما
                // بنسألش عن نفس النسخة تاني. السيرفر الأول وGitHub بعده،
                // والاتنين فشلوا = مفيش رسالة والتطبيق يفتح عادي.
                var offered by remember { mutableStateOf<UpdateFeed.Offer?>(null) }
                LaunchedEffect(Unit) {
                    // كل مرة يتفتح التطبيق: لو فيه نسخة أحدث، العرض بيظهر
                    // (طلب المستخدم، 2027-01-01). مفيش «مرة في اليوم» ولا
                    // نسخة مرفوضة مخزّنة — «لاحقًا» بتخفي العرض للفتحة دي بس.
                    val found = withContext(Dispatchers.IO) {
                        UpdateFeed.latest(BuildConfig.VERSION_CODE)
                    }
                    if (found != null) offered = found
                }
                val waiting = offered
                if (!prefs.welcomed) {
                    // شاشة الترحيب من تصميم المصمم: أول حاجة يشوفها التطبيق مرة
                    // واحدة، ولمسة في أي مكان تكمّل (طلب المالك، 2027-01-01).
                    WelcomeScreen(onStart = { downloads.prefs.update { it.copy(welcomed = true) } })
                } else {
                    ZajilScreen(
                        actions = this,
                        onNewLink = { offer.value = Offer(null, Source.Typed) },
                        // The home's «Clipboard» tile: the user asks for the copied link, as with the Quick Settings tile.
                        onClipboard = {
                            offer.value = when (val copied = CopiedLinks.read(this, onlyNew = false) { false }) {
                                is CopiedLinks.Copied.Link -> Offer(copied.url, Source.Tile)
                                else -> Offer(null, Source.Typed)
                            }
                        },
                        browser = browser,
                        onFound = ::download,
                        browseRequests = browseRequests.intValue,
                    )
                    Sheets()
                }
                if (waiting != null) {
                    // «لاحقًا»: يختفي في الفتحة دي، ويرجع أول ما يتفتح تاني.
                    UpdateOffer(waiting) { offered = null }
                }
                }
            }
        }
        if (savedInstanceState == null) handle(intent)
        // Zajil's own update, at most once a day if the user leaves it on:
        // only the signed update file is asked for; the card offers it.
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    override fun onStart() {
        super.onStart()
        // What stopped with the app or the phone resumes once Zajil is open,
        // and a queue that could not start in the background starts now.
        Notifications.hideStopped(this)
        downloads.resumeInterrupted()
    }

    override fun onResume() {
        super.onResume()
        browser.onResume()
        lookAtClipboardSoon()
    }

    override fun onPause() {
        browser.onPause()
        super.onPause()
    }

    override fun onDestroy() {
        browser.destroy()
        super.onDestroy()
    }

    /**
     * A video the browser found, after the user's tap (A6): a video site's
     * page and a playlist go to yt-dlp's sheet, a file to the new-download
     * sheet; each with the page and, for the page's own site, its cookies.
     */
    private fun download(found: Found) {
        when (found) {
            is Found.SitePage -> readVideo(found.url, browser.linkFor(found.url))
            is Found.Media -> when (found.kind) {
                MediaKind.Hls, MediaKind.Dash -> readVideo(found.url, browser.linkFor(found.url), browser.page.value?.title)
                MediaKind.File -> offer.value = Offer(found.url, Source.Browser, browser.linkFor(found.url))
            }
            is Found.Element -> found.src?.let { src ->
                if (Finds.kindOf(src) == MediaKind.Hls) {
                    readVideo(src, browser.linkFor(src), browser.page.value?.title)
                } else {
                    offer.value = Offer(src, Source.Browser, browser.linkFor(src))
                }
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) lookAtClipboardSoon()
    }

    /**
     * Android lets an app read the clipboard only while its window has the
     * focus: a link copied since Zajil last looked is offered, once, a
     * moment after the window has it (some phones answer nothing at the
     * instant itself: then once more a little later). Nothing is read in the
     * background, nor while a sheet is open.
     */
    private fun lookAtClipboardSoon() {
        val view = window.decorView
        view.removeCallbacks(lookAtClipboard)
        view.removeCallbacks(lookAgain)
        view.postDelayed(lookAtClipboard, 250)
    }

    private val lookAgain = Runnable { lookAtClipboard(retry = false) }
    private val lookAtClipboard = Runnable { lookAtClipboard(retry = true) }

    private fun lookAtClipboard(retry: Boolean) {
        if (!hasWindowFocus() || offer.value != null || videoSheet.value != null) return
        when (val copied = CopiedLinks.read(this, onlyNew = true) { link -> downloads.list.value.any { it.url == link } }) {
            CopiedLinks.Copied.Unavailable -> if (retry) window.decorView.postDelayed(lookAgain, 750)
            is CopiedLinks.Copied.Link -> offer.value = Offer(copied.url, Source.Clipboard)
            CopiedLinks.Copied.Seen, CopiedLinks.Copied.NoLink -> {}
        }
    }

    private fun handle(intent: Intent?) {
        when {
            intent == null -> {}
            intent.action == Intent.ACTION_SEND && intent.type?.startsWith("text/") == true -> {
                // «Share to Zajil»: the link is offered; nothing downloads
                // until the user taps «Start». A video page opens its
                // format sheet, which asks the same.
                val text = intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString().orEmpty() +
                    " " + intent.getStringExtra(Intent.EXTRA_SUBJECT).orEmpty()
                val link = Links.first(text)
                if (link != null && VideoPages.isVideoPage(link)) {
                    offer.value = null
                    readVideo(link)
                } else {
                    offer.value = Offer(link, Source.Shared)
                }
                setIntent(Intent(this, MainActivity::class.java))
            }
        }
    }
}

/** بصمة شهادة التوقيع بتاعة مفتاح المالك (SHA-256، حروف كبيرة). */
private const val OWNER_SIGNATURE_SHA256 =
    "A671DC5514E925C6DF83B75B4CBCBC0F311CE1341397BF2040E553F522E98088"

/** هل التطبيق موقّع بمفتاح المالك؟ أي فشل في القراءة = نعم، عشان ما نقفلش نسخة سليمة. */
private fun android.content.Context.hasOwnerSignature(): Boolean = runCatching {
    // getPackageInfo(GET_SIGNING_CERTIFICATES) من أندرويد ٩ (API 28).
    if (android.os.Build.VERSION.SDK_INT < 28) return@runCatching true
    val info = packageManager.getPackageInfo(packageName, android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES)
    val signer = info.signingInfo?.apkContentsSigners?.firstOrNull() ?: return@runCatching true
    val digest = java.security.MessageDigest.getInstance("SHA-256").digest(signer.toByteArray())
    digest.joinToString("") { "%02X".format(it) } == OWNER_SIGNATURE_SHA256
}.getOrDefault(true)
