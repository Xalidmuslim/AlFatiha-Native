package app.xalidmuslim.azkar.audio

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import app.xalidmuslim.azkar.content.AzkarReadingItem
import java.io.File
import java.io.IOException
import java.security.MessageDigest

internal data class AzkarAudioSelection(
    val mediaId: String,
    val title: String,
    val uri: String,
    val local: Boolean,
    val sourceNote: String = "",
    val artist: String = "Локальная запись",
    val attribution: String = "",
    val sourceUrl: String = "",
)

internal object AzkarAudioStore {
    private const val maxBytes = 30L * 1024 * 1024

    // A changed wording (including a morning/evening variant) never reuses a stale recording.
    internal fun key(item: AzkarReadingItem): String =
        MessageDigest.getInstance("SHA-256")
            .digest((item.id + "\u0000" + item.arabic).toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it.toInt() and 0xff) }

    private fun localFile(context: Context, item: AzkarReadingItem): File =
        File(File(context.filesDir, "azkar_audio_custom"), key(item) + ".audio")

    fun selection(context: Context, item: AzkarReadingItem): AzkarAudioSelection? {
        AzkarAudioCatalog.trackFor(item)?.let {
            return AzkarAudioSelection(
                mediaId = item.id + "/" + it.fileName,
                title = item.title,
                uri = "asset:///azkar_audio/" + it.fileName,
                local = false,
                sourceNote = it.sourceNote,
                artist = it.reciter,
                attribution = it.attribution,
                sourceUrl = it.sourceUrl,
            )
        }
        val file = localFile(context, item)
        return if (file.isFile && file.length() > 0) {
            AzkarAudioSelection(
                mediaId = "local/" + key(item),
                title = item.title,
                uri = Uri.fromFile(file).toString(),
                local = true,
                sourceNote = "Локальная запись пользователя, не сверена редакцией.",
            )
        } else null
    }

    /** Called on Dispatchers.IO. Copy privately so playback works without a cloud provider. */
    fun importFile(context: Context, item: AzkarReadingItem, uri: Uri) {
        val target = localFile(context, item)
        val parent = requireNotNull(target.parentFile)
        if (!parent.isDirectory && !parent.mkdirs()) throw IOException("Не удалось создать папку")
        val temp = File.createTempFile("azkar-", ".tmp", parent)
        try {
            val input = context.contentResolver.openInputStream(uri)
                ?: throw IOException("Не удалось открыть аудиофайл")
            input.use { from ->
                temp.outputStream().use { to ->
                    val buffer = ByteArray(32 * 1024)
                    var total = 0L
                    while (true) {
                        val count = from.read(buffer)
                        if (count < 0) break
                        total += count
                        if (total > maxBytes) throw IOException("Файл больше 30 МБ")
                        to.write(buffer, 0, count)
                    }
                    if (total == 0L) throw IOException("Пустой аудиофайл")
                }
            }
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(temp.absolutePath)
                val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull() ?: 0L
                val hasAudio = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO)
                if (duration <= 0L || hasAudio != "yes") throw IOException("Не удалось распознать аудио")
            } finally {
                retriever.release()
            }
            if (!temp.renameTo(target)) throw IOException("Не удалось сохранить аудио")
        } finally {
            temp.delete()
        }
    }
}
