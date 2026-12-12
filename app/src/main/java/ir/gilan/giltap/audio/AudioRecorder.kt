package ir.gilan.giltap.audio

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import java.io.File

/**
 * Records one pronunciation clip at a time. Files are kept under
 * `files/audio/drafts/` until the entry is saved; then [AudioStore] moves the
 * clip to `files/audio/<entryId>/`. Nothing ever leaves the device.
 */
class AudioRecorder(private val context: Context) {

    private var recorder: MediaRecorder? = null
    private var target: File? = null

    val isRecording: Boolean get() = recorder != null

    fun start(): Result<File> = runCatching {
        check(recorder == null) { "recorder already running" }
        val dir = File(context.filesDir, "audio/drafts").apply { mkdirs() }
        val file = File(dir, "rec-${System.currentTimeMillis()}.m4a")
        val media = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        media.apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setAudioSamplingRate(44_100)
            setAudioEncodingBitRate(96_000)
            setOutputFile(file.absolutePath)
            prepare()
            start()
        }
        recorder = media
        target = file
        file
    }

    /** Stops and returns the finished clip, or null when nothing was recorded. */
    fun stop(): File? {
        val media = recorder ?: return null
        val file = target
        recorder = null
        target = null
        runCatching { media.stop() }
            .onFailure {
                runCatching { media.reset() }
                file?.delete()
                media.release()
                return null
            }
        runCatching { media.release() }
        if (file == null || !file.exists() || file.length() == 0L) {
            file?.delete()
            return null
        }
        return file
    }

    fun cancel() {
        val media = recorder
        recorder = null
        target?.delete()
        target = null
        if (media != null) {
            runCatching { media.stop() }
            runCatching { media.reset() }
            runCatching { media.release() }
        }
    }
}

object AudioStore {

    private fun entryDir(context: Context, entryId: String): File =
        File(context.filesDir, "audio/$entryId").apply { mkdirs() }

    /**
     * Moves a draft clip into the entry folder and returns the path relative to
     * `filesDir`, as stored in `entries.audioPath`.
     */
    fun adopt(context: Context, entryId: String, draft: File): String? {
        if (!draft.exists()) return null
        return runCatching {
            val target = File(entryDir(context, entryId), "pronunciation.m4a")
            if (target.exists()) target.delete()
            if (!draft.renameTo(target)) {
                draft.copyTo(target, overwrite = true)
                draft.delete()
            }
            target.relativeTo(context.filesDir).path
        }.getOrNull()
    }

    fun deleteDraft(draft: File?) {
        runCatching { draft?.takeIf { it.exists() }?.delete() }
    }
}
