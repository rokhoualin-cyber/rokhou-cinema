package com.rokhou.cinema.ui

import android.view.KeyEvent

/**
 * Pure Kotlin actions produced by Android TV remote / hardware media keys.
 * Kept framework-light so every remote mapping can be unit-tested on the JVM.
 */
sealed interface TvPlayerKeyAction {
    data object ConsumeNoOp : TvPlayerKeyAction
    data object PassThrough : TvPlayerKeyAction
    data object ToggleControls : TvPlayerKeyAction
    data object ShowControls : TvPlayerKeyAction
    data object TogglePlayPause : TvPlayerKeyAction
    data object Play : TvPlayerKeyAction
    data object Pause : TvPlayerKeyAction
    data object StopAndClose : TvPlayerKeyAction
    data object Close : TvPlayerKeyAction
    data object ToggleMute : TvPlayerKeyAction
    data object ToggleTracks : TvPlayerKeyAction
    data class ZapChannel(val offset: Int) : TvPlayerKeyAction
    data class SeekByMs(val deltaMs: Long) : TvPlayerKeyAction
}

enum class TvGlobalShortcut {
    NONE,
    OPEN_SEARCH,
    OPEN_LIVE,
    OPEN_MENU,
}

object TvRemoteController {

    fun seekStepMs(remoteSensitivity: String): Long = when (remoteSensitivity.lowercase()) {
        "slow" -> 5_000L
        "fast" -> 20_000L
        else -> 10_000L
    }

    /**
     * Resolves hardware remote key presses inside [com.rokhou.cinema.ui.components.PlayerOverlay].
     *
     * Key design:
     * - Dedicated media / channel / mute / menu / info keys always act immediately.
     * - When [controlsVisible] is FALSE (fullscreen video), D-pad UP/DOWN zap live channels
     *   (or reveal controls for VOD), LEFT/RIGHT seek VOD (or reveal controls for Live),
     *   and OK/ENTER reveals controls and moves focus to Play/Pause.
     * - When [controlsVisible] is TRUE, D-pad UP/DOWN/LEFT/RIGHT/CENTER pass through to
     *   Compose focus navigation so the user can smoothly move between & click player buttons!
     */
    fun resolvePlayerKeyAction(
        keyCode: Int,
        isLive: Boolean,
        canZap: Boolean,
        controlsVisible: Boolean,
        remoteSensitivity: String = "normal",
    ): TvPlayerKeyAction {
        val seekMs = seekStepMs(remoteSensitivity)

        // 1. Hardware keys that ALWAYS act immediately regardless of overlay visibility
        when (keyCode) {
            KeyEvent.KEYCODE_CHANNEL_UP -> return if (canZap) TvPlayerKeyAction.ZapChannel(-1) else TvPlayerKeyAction.ShowControls
            KeyEvent.KEYCODE_CHANNEL_DOWN -> return if (canZap) TvPlayerKeyAction.ZapChannel(1) else TvPlayerKeyAction.ShowControls
            KeyEvent.KEYCODE_MEDIA_NEXT -> return if (canZap) TvPlayerKeyAction.ZapChannel(1) else TvPlayerKeyAction.SeekByMs(seekMs)
            KeyEvent.KEYCODE_MEDIA_PREVIOUS -> return if (canZap) TvPlayerKeyAction.ZapChannel(-1) else TvPlayerKeyAction.SeekByMs(-seekMs)
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> return TvPlayerKeyAction.TogglePlayPause
            KeyEvent.KEYCODE_MEDIA_PLAY -> return TvPlayerKeyAction.Play
            KeyEvent.KEYCODE_MEDIA_PAUSE -> return TvPlayerKeyAction.Pause
            KeyEvent.KEYCODE_MEDIA_STOP -> return TvPlayerKeyAction.StopAndClose
            KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> return if (!isLive) TvPlayerKeyAction.SeekByMs(seekMs) else TvPlayerKeyAction.ShowControls
            KeyEvent.KEYCODE_MEDIA_REWIND -> return if (!isLive) TvPlayerKeyAction.SeekByMs(-seekMs) else TvPlayerKeyAction.ShowControls
            KeyEvent.KEYCODE_VOLUME_MUTE, KeyEvent.KEYCODE_MUTE -> return TvPlayerKeyAction.ToggleMute
            KeyEvent.KEYCODE_INFO, KeyEvent.KEYCODE_MENU -> return TvPlayerKeyAction.ToggleControls
            KeyEvent.KEYCODE_CAPTIONS -> return TvPlayerKeyAction.ToggleTracks
            KeyEvent.KEYCODE_ESCAPE -> return TvPlayerKeyAction.Close
        }

        // 2. When controls are visible, let D-pad navigate & activate focused buttons naturally
        if (controlsVisible) {
            return when (keyCode) {
                KeyEvent.KEYCODE_SPACE -> TvPlayerKeyAction.TogglePlayPause
                else -> TvPlayerKeyAction.PassThrough
            }
        }

        // 3. Fullscreen playback (controls hidden): D-pad gives direct TV remote control
        return when (keyCode) {
            KeyEvent.KEYCODE_DPAD_UP -> if (canZap) TvPlayerKeyAction.ZapChannel(-1) else TvPlayerKeyAction.ShowControls
            KeyEvent.KEYCODE_DPAD_DOWN -> if (canZap) TvPlayerKeyAction.ZapChannel(1) else TvPlayerKeyAction.ShowControls
            KeyEvent.KEYCODE_DPAD_RIGHT -> if (!isLive) TvPlayerKeyAction.SeekByMs(seekMs) else TvPlayerKeyAction.ShowControls
            KeyEvent.KEYCODE_DPAD_LEFT -> if (!isLive) TvPlayerKeyAction.SeekByMs(-seekMs) else TvPlayerKeyAction.ShowControls
            KeyEvent.KEYCODE_DPAD_CENTER,
            KeyEvent.KEYCODE_ENTER,
            KeyEvent.KEYCODE_NUMPAD_ENTER -> TvPlayerKeyAction.ShowControls
            KeyEvent.KEYCODE_SPACE -> TvPlayerKeyAction.TogglePlayPause
            else -> TvPlayerKeyAction.PassThrough
        }
    }

    /**
     * Global TV remote shortcut keys outside of the player overlay.
     */
    fun resolveGlobalShortcut(keyCode: Int): TvGlobalShortcut = when (keyCode) {
        KeyEvent.KEYCODE_SEARCH -> TvGlobalShortcut.OPEN_SEARCH
        KeyEvent.KEYCODE_GUIDE, KeyEvent.KEYCODE_TV -> TvGlobalShortcut.OPEN_LIVE
        KeyEvent.KEYCODE_MENU -> TvGlobalShortcut.OPEN_MENU
        else -> TvGlobalShortcut.NONE
    }

    fun isConfirmKey(keyCode: Int): Boolean =
        keyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
            keyCode == KeyEvent.KEYCODE_ENTER ||
            keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER ||
            keyCode == KeyEvent.KEYCODE_SPACE

    /**
     * Prevents accidental double-triggers when a user holds non-directional TV remote buttons.
     * Directional navigation and fast-forward/rewind keys remain repeatable when held.
     */
    fun shouldIgnoreKeyRepeat(keyCode: Int, repeatCount: Int): Boolean {
        if (repeatCount <= 0) return false
        return when (keyCode) {
            KeyEvent.KEYCODE_DPAD_UP,
            KeyEvent.KEYCODE_DPAD_DOWN,
            KeyEvent.KEYCODE_DPAD_LEFT,
            KeyEvent.KEYCODE_DPAD_RIGHT,
            KeyEvent.KEYCODE_MEDIA_FAST_FORWARD,
            KeyEvent.KEYCODE_MEDIA_REWIND -> false
            else -> true
        }
    }
}
