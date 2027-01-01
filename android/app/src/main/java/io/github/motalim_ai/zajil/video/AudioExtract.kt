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
            val track = (0 until extractor.trackCount).firstOrNull { i ->
                extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME).orEmpty().startsWith("audio/")
            } ?: return null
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
