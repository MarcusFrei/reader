package com.example.bookreader.ui.reader

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.bookreader.core.gestures.ReaderAction
import com.example.bookreader.core.settings.ReaderSettings
import com.example.bookreader.core.settings.ScrollMode
import com.example.bookreader.core.settings.ThemeOpt
import com.example.bookreader.core.util.isInTimeRange
import com.example.bookreader.device.HardwareKeyDispatcher
import com.example.bookreader.ui.common.findActivity
import com.example.bookreader.ui.reader.chrome.ExitGuard
import com.example.bookreader.ui.reader.chrome.HintBadge
import com.example.bookreader.ui.reader.chrome.ReaderBottomBar
import com.example.bookreader.ui.reader.chrome.ReaderTopBar
import com.example.bookreader.ui.reader.chrome.SleepTimer
import com.example.bookreader.ui.reader.chrome.SleepTimerDialog
import com.example.bookreader.ui.reader.chrome.SleepTimerEffect
import com.example.bookreader.ui.reader.gestures.EdgeStrips
import com.example.bookreader.ui.reader.gestures.EdgeSwipeController
import com.example.bookreader.ui.reader.gestures.tapZones
import com.example.bookreader.ui.reader.paged.FontSet
import com.example.bookreader.ui.reader.paged.PagedBody
import com.example.bookreader.ui.reader.scroll.ScrollBody
import com.example.bookreader.ui.reader.settings.AdvancedSettingsDialog
import com.example.bookreader.ui.reader.settings.ReaderOnlyOptions
import com.example.bookreader.ui.reader.settings.SettingsSheet
import com.example.bookreader.ui.reader.settings.TocDialog
import com.example.bookreader.ui.reader.system.ApplyBrightness
import com.example.bookreader.ui.reader.system.ApplyOrientation
import com.example.bookreader.ui.reader.system.KeepScreenOn
import com.example.bookreader.ui.reader.system.SystemBarsVisibility
import com.example.bookreader.ui.reader.system.edgeGestureExclusion
import com.example.bookreader.ui.reader.system.rememberBrightnessController
import com.example.bookreader.ui.reader.system.rememberMinuteOfDay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.delay

private enum class ReaderDialog { SETTINGS, ADVANCED, TOC }

private const val SAVE_POSITION_DEBOUNCE_MS = 600L
private const val ZOOM_FACTOR = 1.4f

/**
 * Оболочка читалки: собирает тело (страницы или ленту), жесты, панели и диалоги.
 * Сама почти ничего не делает — каждая обязанность вынесена в отдельный компонент.
 */
@Composable
internal fun ReaderShell(
    vm: ReaderViewModel,
    ready: LoadState.Ready,
    settings: ReaderSettings,
    hasBookSettings: Boolean,
    title: String,
    fonts: FontSet,
    keys: HardwareKeyDispatcher,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val content = ready.content
    val totalBlocks = content.blocks.size
    val body = remember {
        BodyState(ready.startBlock.coerceIn(0, (totalBlocks - 1).coerceAtLeast(0)), ready.startOffset)
    }

    var showUi by remember { mutableStateOf(false) }
    var dialog by remember { mutableStateOf<ReaderDialog?>(null) }
    var zoomed by remember { mutableStateOf(false) }
    var hint by remember { mutableStateOf<String?>(null) }
    val sleepTimer = remember { SleepTimer() }

    // ── окно и система ──
    val brightness = rememberBrightnessController(activity)
    ApplyBrightness(brightness, settings.brightness)
    ApplyOrientation(activity, settings.orientation)
    KeepScreenOn(settings.keepScreenOn && !sleepTimer.fired)
    SystemBarsVisibility(activity, visible = showUi)
    SleepTimerEffect(sleepTimer)
    ExitGuard(settings.exitGuard, onClose)
    PositionSaving(vm, body, totalBlocks)

    // ── тема: ночная по расписанию ──
    val minuteOfDay by rememberMinuteOfDay()
    val isNight = settings.autoNight && isInTimeRange(minuteOfDay, settings.nightStartMin, settings.nightEndMin)
    val colors = settings.colors(if (isNight) ThemeOpt.DARK else settings.theme)

    // ── свайпы у краёв ──
    val currentSettings by rememberUpdatedState(settings)
    val edgeSwipes = remember(brightness) {
        EdgeSwipeController(brightness, { currentSettings }, { change -> vm.updateSettings(change) }, { hint = it })
    }
    LaunchedEffect(settings.fontSize) { edgeSwipes.onFontSizeSaved() }
    LaunchedEffect(settings.brightness) { edgeSwipes.onBrightnessSaved() }

    // В режиме страниц размер шрифта применяется после отпускания (пересчёт страниц), в ленте — сразу
    val zoom = if (zoomed) ZOOM_FACTOR else 1f
    val liveFont = if (settings.scrollMode == ScrollMode.SCROLL) edgeSwipes.liveFontSize else null
    val fontSp = (liveFont ?: settings.fontSize) * zoom

    val onAction: (ReaderAction) -> Unit = { action ->
        when (action) {
            ReaderAction.NEXT_PAGE -> body.turn(1)
            ReaderAction.PREV_PAGE -> body.turn(-1)
            ReaderAction.TOGGLE_UI -> { showUi = !showUi }
            ReaderAction.ZOOM_TOGGLE -> {
                zoomed = !zoomed
                hint = if (zoomed) "Масштаб ×$ZOOM_FACTOR" else "Масштаб ×1"
            }
            ReaderAction.OPEN_TOC -> { dialog = ReaderDialog.TOC }
            ReaderAction.OPEN_SETTINGS -> { dialog = ReaderDialog.SETTINGS }
            ReaderAction.TOGGLE_THEME -> vm.updateSettings { it.copy(theme = it.theme.next()) }
            ReaderAction.NONE, ReaderAction.BRIGHTNESS, ReaderAction.FONT_SIZE -> Unit
        }
    }

    // Физические кнопки (громкость, страничные кнопки): листают, пока открыта читалка и нет диалога
    val currentOnAction by rememberUpdatedState(onAction)
    val currentDialog by rememberUpdatedState(dialog)
    DisposableEffect(keys) {
        val unregister = keys.register { key ->
            val action = currentSettings.actionForKey(key)
            if (currentDialog != null || action == ReaderAction.NONE) {
                false
            } else {
                currentOnAction(action)
                true
            }
        }
        onDispose { unregister() }
    }

    Box(
        Modifier.fillMaxSize()
            .background(colors.bg)
            .edgeGestureExclusion()
            .tapZones(settings, onAction)
    ) {
        when (settings.scrollMode) {
            ScrollMode.PAGED -> PagedBody(
                content = content, s = settings, colors = colors, fontSp = fontSp, fonts = fonts, state = body,
                onLayoutFailed = {
                    // Если страницы разметить не удалось, переходим на ленту, чтобы книгу всё равно можно было читать
                    Toast.makeText(context, "Не удалось разметить страницы — включена лента", Toast.LENGTH_LONG).show()
                    vm.updateSettings { it.copy(scrollMode = ScrollMode.SCROLL) }
                }
            )
            ScrollMode.SCROLL -> ScrollBody(content, settings, colors, fontSp, body)
        }

        EdgeStrips(settings, edgeSwipes::onDelta, edgeSwipes::onEnd)
        HintBadge(hint, onDismiss = { hint = null }, modifier = Modifier.align(Alignment.Center))

        AnimatedVisibility(showUi, Modifier.align(Alignment.TopCenter), enter = fadeIn(), exit = fadeOut()) {
            ReaderTopBar(
                title = title,
                onBack = onClose,
                onToc = { dialog = ReaderDialog.TOC },
                onSettings = { dialog = ReaderDialog.SETTINGS }
            )
        }
        AnimatedVisibility(showUi, Modifier.align(Alignment.BottomCenter), enter = fadeIn(), exit = fadeOut()) {
            ReaderBottomBar(body, content)
        }
    }

    when (dialog) {
        ReaderDialog.SETTINGS -> SettingsSheet(
            settings = settings,
            readerOnly = ReaderOnlyOptions(
                perBook = hasBookSettings,
                onPerBookChange = { vm.setBookSettingsEnabled(it) },
                sleepMinutes = sleepTimer.minutes,
                onSleepChange = { if (it == 0) sleepTimer.cancel() else sleepTimer.start(it) }
            ),
            onDismiss = { dialog = null },
            onChange = { change -> vm.updateSettings(change) },
            onOpenAdvanced = { dialog = ReaderDialog.ADVANCED }
        )
        ReaderDialog.ADVANCED -> AdvancedSettingsDialog(
            settings = settings,
            onChange = { change -> vm.updateSettings(change) },
            onDismiss = { dialog = ReaderDialog.SETTINGS }
        )
        ReaderDialog.TOC -> TocDialog(
            chapters = content.chapters,
            onPick = { block ->
                dialog = null
                body.jumpBlock(block)
            },
            onDismiss = { dialog = null }
        )
        null -> Unit
    }

    if (sleepTimer.fired) {
        SleepTimerDialog(onCloseBook = onClose, onKeepReading = { sleepTimer.cancel() })
    }
}

/** Запоминает место чтения: при листании (с задержкой), при уходе в фон и при закрытии экрана. */
@Composable
private fun PositionSaving(vm: ReaderViewModel, body: BodyState, totalBlocks: Int) {
    LaunchedEffect(body) {
        snapshotFlow { body.block to body.char }.collectLatest { (block, char) ->
            delay(SAVE_POSITION_DEBOUNCE_MS)
            vm.savePosition(block, char, totalBlocks)
        }
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, body) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) vm.savePosition(body.block, body.char, totalBlocks)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            vm.savePosition(body.block, body.char, totalBlocks)
        }
    }
}
