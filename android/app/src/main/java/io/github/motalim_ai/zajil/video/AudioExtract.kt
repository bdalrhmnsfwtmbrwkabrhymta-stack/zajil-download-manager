package io.github.motalim_ai.zajil.video

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import java.io.File

/**
 * يفصل الصوت من ملف فيه صورة وصوت، ويكتبه M4A — بدون أي إعادة ترميز
 * (طلب المستخدم، 2027-01-01): تيك توك ومنصات تانية مابتوفّرش stream صوت
 * لوحده، فبننزّل الفيديو ونسحب منه التراك الصوتي زي ما هو.
 *
 * MediaExtractor + MediaMuxer من أندرويد نفسه: النسخ بتاع الـsamples
 * حرفيًا، فالصوت بيطلع بنفس الجودة وبسرعة القرص.
 *
 * بيرجّع الملف الجديد، أو null لو مفيش تراك صوت في الملف.
 */
object AudioExtract {

    fun from(video: File, out: File): File? = runCatching {
        val extractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        try {
            extractor.setDataSource(video.absolutePath)
            // أفضل تراك صوت مش أول واحد (طلب المالك، 2027-01-01): الفيديو
            // ممكن يكون فيه أكتر من تراك صوت، وأول واحد مش دايمًا الأعلى —
            // فبنختار الأعلى في عدد القنوات ثم في الـbitrate، والنسخ نفسه
            // حرفي زي ما هو (مفيش gain ولا downmix).
            fun score(i: Int): Int {
                val f = extractor.getTrackFormat(i)
                val ch = if (f.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) f.getInteger(MediaFormat.KEY_CHANNEL_COUNT) else 0
                val br = if (f.containsKey(MediaFormat.KEY_BIT_RATE)) f.getInteger(MediaFormat.KEY_BIT_RATE) / 1000 else 0
                return ch * 1_000_000 + br
            }
            val track = (0 until extractor.trackCount)
                .filter { i ->
                    extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME).orEmpty().startsWith("audio/")
                }
                .maxByOrNull { score(it) } ?: return null
            extractor.selectTrack(track)
            val format = extractor.getTrackFormat(track)
            muxer = MediaMuxer(out.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val outTrack = muxer.addTrack(format)
            muxer.start()
            val maxSize = format.getIntegerOrDefault(MediaFormat.KEY_MAX_INPUT_SIZE, 512 * 1024)
            val buffer = java.nio.ByteBuffer.allocateDirect(maxSize)
            val info = MediaCodec.BufferInfo()
            while (true) {
                info.offset = 0
                info.size = extractor.readSampleData(buffer, 0)
                if (info.size < 0) break
                info.presentationTimeUs = extractor.sampleTime
                info.flags = if (extractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC != 0) {
                    MediaCodec.BUFFER_FLAG_KEY_FRAME
                } else {
                    0
                }
                muxer.writeSampleData(outTrack, buffer, info)
                extractor.advance()
            }
            muxer.stop()
            if (out.length() > 1024) out else null
        } finally {
            runCatching { muxer?.release() }
            runCatching { extractor.release() }
        }
    }.getOrNull()

    private fun MediaFormat.getIntegerOrDefault(key: String, fallback: Int): Int =
        if (containsKey(key)) getInteger(key) else fallback
}
