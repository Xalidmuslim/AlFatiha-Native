package app.xalidmuslim.azkar.audio

import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import app.xalidmuslim.azkar.content.AzkarReadingItem
import app.xalidmuslim.azkar.ui.designsystem.AzkarThemeValues
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun AzkarAudioPanel(current: AzkarReadingItem, items: List<AzkarReadingItem>) {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val colors = AzkarThemeValues.colors
    var revision by remember { mutableStateOf(0) }
    val selections = remember(items, revision) { items.mapNotNull { AzkarAudioStore.selection(context, it) } }
    val selected = remember(current.id, current.arabic, revision) { AzkarAudioStore.selection(context, current) }
    var expanded by remember { mutableStateOf(false) }
    var requested by remember { mutableStateOf(false) }
    var player by remember { mutableStateOf<MediaController?>(null) }
    var pending by remember { mutableStateOf<List<AzkarAudioSelection>?>(null) }
    var playing by remember { mutableStateOf(false) }
    var mediaId by remember { mutableStateOf("") }
    var mediaTitle by remember { mutableStateOf("") }
    var speed by remember { mutableStateOf(1f) }
    var repeating by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf("") }
    var importTarget by remember { mutableStateOf<AzkarReadingItem?>(null) }
    var importing by remember { mutableStateOf(false) }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val target = importTarget
        importTarget = null
        if (uri != null && target != null) {
            importing = true
            scope.launch {
                try {
                    withContext(Dispatchers.IO) { AzkarAudioStore.importFile(context, target, uri) }
                    revision += 1
                    notice = "Локальная запись сохранена. Проверьте соответствие арабскому тексту."
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    notice = "Не удалось импортировать аудио. Выберите исправный файл до 30 МБ."
                } finally {
                    importing = false
                }
            }
        }
    }

    // Only connect after user interaction; the reader's cold entry stays unchanged.
    DisposableEffect(context, requested) {
        if (!requested) {
            onDispose { }
        } else {
            val token = SessionToken(context, ComponentName(context, AzkarAudioService::class.java))
            val future = MediaController.Builder(context, token).buildAsync()
            var disposed = false
            future.addListener({
                if (!disposed) {
                    try {
                        player = future.get()
                    } catch (_: Exception) {
                        pending = null
                        notice = "Не удалось открыть аудиоплеер. Попробуйте снова."
                        requested = false
                    }
                }
            }, ContextCompat.getMainExecutor(context))
            onDispose {
                disposed = true
                MediaController.releaseFuture(future)
            }
        }
    }

    DisposableEffect(player) {
        val controller = player
        if (controller == null) {
            onDispose { }
        } else {
            fun sync() {
                mediaId = controller.currentMediaItem?.mediaId.orEmpty()
                mediaTitle = controller.currentMediaItem?.mediaMetadata?.title?.toString().orEmpty()
                playing = controller.playWhenReady &&
                    controller.playbackState != Player.STATE_IDLE &&
                    controller.playbackState != Player.STATE_ENDED
                speed = controller.playbackParameters.speed
                repeating = controller.repeatMode == Player.REPEAT_MODE_ONE
            }
            val listener = object : Player.Listener {
                override fun onEvents(player: Player, events: Player.Events) = sync()
                override fun onPlayerError(error: PlaybackException) {
                    notice = "Запись не воспроизводится. Попробуйте ещё раз."
                }
            }
            controller.addListener(listener)
            sync()
            onDispose { controller.removeListener(listener) }
        }
    }

    LaunchedEffect(player, pending) {
        val controller = player ?: return@LaunchedEffect
        val queue = pending ?: return@LaunchedEffect
        pending = null
        if (queue.isEmpty()) return@LaunchedEffect
        try {
            controller.setMediaItems(queue.map { selection ->
                MediaItem.Builder()
                    .setMediaId(selection.mediaId)
                    .setUri(selection.uri)
                    .setMediaMetadata(MediaMetadata.Builder()
                        .setTitle(selection.title)
                        .setArtist(selection.artist)
                        .build())
                    .build()
            })
            controller.repeatMode = Player.REPEAT_MODE_OFF
            controller.prepare()
            controller.play()
        } catch (_: Exception) {
            notice = "Не удалось запустить запись."
        }
    }

    fun start(queue: List<AzkarAudioSelection>) {
        if (queue.isEmpty()) return
        expanded = true
        notice = ""
        pending = queue
        requested = true
    }

    val same = selected != null && selected.mediaId == mediaId
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp)
            .clip(shape).background(colors.surface).border(1.dp, colors.border, shape)
            .padding(8.dp).testTag("azkar-audio-panel"),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            AudioButton(
                text = if (selected == null) "Аудио пока нет" else if (same && playing) "Ⅱ Пауза" else "▶ Прослушать",
                modifier = Modifier.weight(1f).testTag("azkar-audio-play"),
            ) {
                expanded = true
                if (selected != null) {
                    val controller = player
                    if (same && controller != null && controller.playbackState != Player.STATE_ENDED &&
                        controller.playbackState != Player.STATE_IDLE) {
                        if (playing) controller.pause() else controller.play()
                    } else start(listOf(selected))
                }
            }
            AudioButton(if (expanded) "Скрыть ↑" else "Настройки ↓") {
                expanded = !expanded
                if (expanded) requested = true
            }
        }
        if (expanded) {
            if (selected == null) {
                BasicText("Совпадающая запись ещё не добавлена. Можно выбрать свою запись.",
                    style = AzkarThemeValues.typography.toolbarButton.copy(color = colors.muted))
                AudioButton(if (importing) "Импорт…" else "Добавить аудиофайл", enabled = !importing,
                    modifier = Modifier.fillMaxWidth().testTag("azkar-audio-import")) {
                    importTarget = current
                    importLauncher.launch(arrayOf("audio/*"))
                }
            }
            if (selected != null && !selected.local) {
                BasicText(selected.artist + " · " + selected.attribution,
                    style = AzkarThemeValues.typography.toolbarButton.copy(color = colors.muted))
                AudioButton("Источник этой записи") {
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(selected.sourceUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                }
            }
            if (selected?.sourceNote?.isNotEmpty() == true) {
                BasicText(selected.sourceNote, style = AzkarThemeValues.typography.toolbarButton.copy(color = colors.muted))
            }
            if (mediaTitle.isNotEmpty()) {
                BasicText((if (playing) "Сейчас: " else "Выбрано: ") + mediaTitle,
                    style = AzkarThemeValues.typography.toolbarButton.copy(color = colors.foreground))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AudioButton(if (playing) "Пауза" else "Продолжить", modifier = Modifier.weight(1f),
                        enabled = player != null) {
                        player?.let {
                            if (playing) it.pause() else {
                                if (it.playbackState == Player.STATE_ENDED) it.seekToDefaultPosition()
                                it.play()
                            }
                        }
                    }
                    AudioButton("Стоп", enabled = player != null) {
                        pending = null
                        player?.let { it.stop(); it.clearMediaItems() }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AudioButton(
                    text = when (speed) { 0.5f -> "0,5×"; 0.75f -> "0,75×"; else -> "1×" },
                    enabled = player != null,
                    modifier = Modifier.weight(1f).testTag("azkar-audio-speed"),
                ) {
                    player?.setPlaybackSpeed(when (speed) { 1f -> 0.75f; 0.75f -> 0.5f; else -> 1f })
                }
                AudioButton(if (repeating) "Повтор: вкл." else "Повтор: выкл.",
                    enabled = player != null, modifier = Modifier.weight(1f).testTag("azkar-audio-repeat")) {
                    player?.repeatMode = if (repeating) Player.REPEAT_MODE_OFF else Player.REPEAT_MODE_ONE
                }
            }
            AudioButton("Доступные подряд · ${selections.size} из ${items.size}",
                enabled = selections.isNotEmpty(), modifier = Modifier.fillMaxWidth().testTag("azkar-audio-all")) {
                start(selections)
            }
            BasicText("Прослушивание не изменяет счётчик чтения.",
                style = AzkarThemeValues.typography.toolbarButton.copy(color = colors.muted))
            BasicText("Muhammad Jumah · OpenDua · CC BY 4.0. Aaqib Azeez · Wikimedia Commons · CC0 1.0. Записи без изменения; проверены по каталогу и названию суры, отдельная проверка на слух не проводилась.",
                style = AzkarThemeValues.typography.toolbarButton.copy(color = colors.muted))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AudioButton("Источник") {
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://opendua.org")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                }
                AudioButton("Лицензия") {
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://opendua.org/licence/audio")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                }
            }
            if (notice.isNotBlank()) {
                BasicText(notice, style = AzkarThemeValues.typography.toolbarButton.copy(color = colors.foreground))
            }
        }
    }
}

@Composable
private fun AudioButton(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val colors = AzkarThemeValues.colors
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = modifier.defaultMinSize(minHeight = 42.dp).clip(shape).background(colors.card)
            .border(1.dp, colors.border, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(text, style = AzkarThemeValues.typography.toolbarButton.copy(
            color = if (enabled) colors.foreground else colors.muted,
        ))
    }
}
