package com.rokhou.cinema

import android.view.KeyEvent
import com.rokhou.cinema.ui.TvGlobalShortcut
import com.rokhou.cinema.ui.TvPlayerKeyAction
import com.rokhou.cinema.ui.TvRemoteController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TvRemoteControllerTest {

    @Test
    fun seekStepMs_respectsRemoteSensitivity() {
        assertEquals(5_000L, TvRemoteController.seekStepMs("slow"))
        assertEquals(5_000L, TvRemoteController.seekStepMs("SLOW"))
        assertEquals(10_000L, TvRemoteController.seekStepMs("normal"))
        assertEquals(10_000L, TvRemoteController.seekStepMs("unknown"))
        assertEquals(20_000L, TvRemoteController.seekStepMs("fast"))
        assertEquals(20_000L, TvRemoteController.seekStepMs("FAST"))
    }

    @Test
    fun fullscreenLiveWithZap_dpadUpDownZapAndLeftRightShowControls() {
        assertEquals(
            TvPlayerKeyAction.ZapChannel(-1),
            TvRemoteController.resolvePlayerKeyAction(
                keyCode = KeyEvent.KEYCODE_DPAD_UP,
                isLive = true,
                canZap = true,
                controlsVisible = false,
            ),
        )
        assertEquals(
            TvPlayerKeyAction.ZapChannel(1),
            TvRemoteController.resolvePlayerKeyAction(
                keyCode = KeyEvent.KEYCODE_DPAD_DOWN,
                isLive = true,
                canZap = true,
                controlsVisible = false,
            ),
        )
        assertEquals(
            TvPlayerKeyAction.ShowControls,
            TvRemoteController.resolvePlayerKeyAction(
                keyCode = KeyEvent.KEYCODE_DPAD_LEFT,
                isLive = true,
                canZap = true,
                controlsVisible = false,
            ),
        )
        assertEquals(
            TvPlayerKeyAction.ShowControls,
            TvRemoteController.resolvePlayerKeyAction(
                keyCode = KeyEvent.KEYCODE_DPAD_RIGHT,
                isLive = true,
                canZap = true,
                controlsVisible = false,
            ),
        )
    }

    @Test
    fun fullscreenVod_dpadLeftRightSeekAndUpDownCenterShowControls() {
        assertEquals(
            TvPlayerKeyAction.SeekByMs(-20_000L),
            TvRemoteController.resolvePlayerKeyAction(
                keyCode = KeyEvent.KEYCODE_DPAD_LEFT,
                isLive = false,
                canZap = false,
                controlsVisible = false,
                remoteSensitivity = "fast",
            ),
        )
        assertEquals(
            TvPlayerKeyAction.SeekByMs(5_000L),
            TvRemoteController.resolvePlayerKeyAction(
                keyCode = KeyEvent.KEYCODE_DPAD_RIGHT,
                isLive = false,
                canZap = false,
                controlsVisible = false,
                remoteSensitivity = "slow",
            ),
        )
        for (key in listOf(
            KeyEvent.KEYCODE_DPAD_UP,
            KeyEvent.KEYCODE_DPAD_DOWN,
            KeyEvent.KEYCODE_DPAD_CENTER,
            KeyEvent.KEYCODE_ENTER,
            KeyEvent.KEYCODE_NUMPAD_ENTER,
        )) {
            assertEquals(
                TvPlayerKeyAction.ShowControls,
                TvRemoteController.resolvePlayerKeyAction(
                    keyCode = key,
                    isLive = false,
                    canZap = false,
                    controlsVisible = false,
                ),
            )
        }
    }

    @Test
    fun visibleControls_dpadPassesThroughAndSpaceTogglesPlayPause() {
        for (key in listOf(
            KeyEvent.KEYCODE_DPAD_UP,
            KeyEvent.KEYCODE_DPAD_DOWN,
            KeyEvent.KEYCODE_DPAD_LEFT,
            KeyEvent.KEYCODE_DPAD_RIGHT,
            KeyEvent.KEYCODE_DPAD_CENTER,
            KeyEvent.KEYCODE_ENTER,
        )) {
            assertEquals(
                TvPlayerKeyAction.PassThrough,
                TvRemoteController.resolvePlayerKeyAction(
                    keyCode = key,
                    isLive = true,
                    canZap = true,
                    controlsVisible = true,
                ),
            )
        }

        assertEquals(
            TvPlayerKeyAction.TogglePlayPause,
            TvRemoteController.resolvePlayerKeyAction(
                keyCode = KeyEvent.KEYCODE_SPACE,
                isLive = false,
                canZap = false,
                controlsVisible = true,
            ),
        )
    }

    @Test
    fun hardwareKeys_alwaysActRegardlessOfOverlayVisibility() {
        for (controlsVisible in listOf(false, true)) {
            assertEquals(
                TvPlayerKeyAction.ZapChannel(-1),
                TvRemoteController.resolvePlayerKeyAction(KeyEvent.KEYCODE_CHANNEL_UP, true, true, controlsVisible),
            )
            assertEquals(
                TvPlayerKeyAction.ZapChannel(1),
                TvRemoteController.resolvePlayerKeyAction(KeyEvent.KEYCODE_CHANNEL_DOWN, true, true, controlsVisible),
            )
            assertEquals(
                TvPlayerKeyAction.ZapChannel(1),
                TvRemoteController.resolvePlayerKeyAction(KeyEvent.KEYCODE_MEDIA_NEXT, true, true, controlsVisible),
            )
            assertEquals(
                TvPlayerKeyAction.ZapChannel(-1),
                TvRemoteController.resolvePlayerKeyAction(KeyEvent.KEYCODE_MEDIA_PREVIOUS, true, true, controlsVisible),
            )
            assertEquals(
                TvPlayerKeyAction.SeekByMs(10_000L),
                TvRemoteController.resolvePlayerKeyAction(KeyEvent.KEYCODE_MEDIA_NEXT, false, false, controlsVisible),
            )
            assertEquals(
                TvPlayerKeyAction.SeekByMs(-10_000L),
                TvRemoteController.resolvePlayerKeyAction(KeyEvent.KEYCODE_MEDIA_PREVIOUS, false, false, controlsVisible),
            )
            assertEquals(
                TvPlayerKeyAction.TogglePlayPause,
                TvRemoteController.resolvePlayerKeyAction(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, true, true, controlsVisible),
            )
            assertEquals(
                TvPlayerKeyAction.Play,
                TvRemoteController.resolvePlayerKeyAction(KeyEvent.KEYCODE_MEDIA_PLAY, false, false, controlsVisible),
            )
            assertEquals(
                TvPlayerKeyAction.Pause,
                TvRemoteController.resolvePlayerKeyAction(KeyEvent.KEYCODE_MEDIA_PAUSE, false, false, controlsVisible),
            )
            assertEquals(
                TvPlayerKeyAction.StopAndClose,
                TvRemoteController.resolvePlayerKeyAction(KeyEvent.KEYCODE_MEDIA_STOP, false, false, controlsVisible),
            )
            assertEquals(
                TvPlayerKeyAction.SeekByMs(10_000L),
                TvRemoteController.resolvePlayerKeyAction(KeyEvent.KEYCODE_MEDIA_FAST_FORWARD, false, false, controlsVisible),
            )
            assertEquals(
                TvPlayerKeyAction.SeekByMs(-10_000L),
                TvRemoteController.resolvePlayerKeyAction(KeyEvent.KEYCODE_MEDIA_REWIND, false, false, controlsVisible),
            )
            assertEquals(
                TvPlayerKeyAction.ToggleMute,
                TvRemoteController.resolvePlayerKeyAction(KeyEvent.KEYCODE_VOLUME_MUTE, true, true, controlsVisible),
            )
            assertEquals(
                TvPlayerKeyAction.ToggleMute,
                TvRemoteController.resolvePlayerKeyAction(KeyEvent.KEYCODE_MUTE, true, true, controlsVisible),
            )
            assertEquals(
                TvPlayerKeyAction.ToggleControls,
                TvRemoteController.resolvePlayerKeyAction(KeyEvent.KEYCODE_INFO, false, false, controlsVisible),
            )
            assertEquals(
                TvPlayerKeyAction.ToggleControls,
                TvRemoteController.resolvePlayerKeyAction(KeyEvent.KEYCODE_MENU, false, false, controlsVisible),
            )
            assertEquals(
                TvPlayerKeyAction.ToggleTracks,
                TvRemoteController.resolvePlayerKeyAction(KeyEvent.KEYCODE_CAPTIONS, false, false, controlsVisible),
            )
            assertEquals(
                TvPlayerKeyAction.Close,
                TvRemoteController.resolvePlayerKeyAction(KeyEvent.KEYCODE_ESCAPE, false, false, controlsVisible),
            )
        }
    }

    @Test
    fun globalShortcuts_andConfirmKeys_mapCorrectly() {
        assertEquals(TvGlobalShortcut.OPEN_SEARCH, TvRemoteController.resolveGlobalShortcut(KeyEvent.KEYCODE_SEARCH))
        assertEquals(TvGlobalShortcut.OPEN_LIVE, TvRemoteController.resolveGlobalShortcut(KeyEvent.KEYCODE_GUIDE))
        assertEquals(TvGlobalShortcut.OPEN_LIVE, TvRemoteController.resolveGlobalShortcut(KeyEvent.KEYCODE_TV))
        assertEquals(TvGlobalShortcut.OPEN_MENU, TvRemoteController.resolveGlobalShortcut(KeyEvent.KEYCODE_MENU))
        assertEquals(TvGlobalShortcut.NONE, TvRemoteController.resolveGlobalShortcut(KeyEvent.KEYCODE_DPAD_UP))

        assertTrue(TvRemoteController.isConfirmKey(KeyEvent.KEYCODE_DPAD_CENTER))
        assertTrue(TvRemoteController.isConfirmKey(KeyEvent.KEYCODE_ENTER))
        assertTrue(TvRemoteController.isConfirmKey(KeyEvent.KEYCODE_NUMPAD_ENTER))
        assertTrue(TvRemoteController.isConfirmKey(KeyEvent.KEYCODE_SPACE))
        assertFalse(TvRemoteController.isConfirmKey(KeyEvent.KEYCODE_DPAD_LEFT))
        assertFalse(TvRemoteController.isConfirmKey(KeyEvent.KEYCODE_BACK))
    }

    @Test
    fun shouldIgnoreKeyRepeat_blocksNonDirectionalRepeatsAndAllowsNavigationHolds() {
        assertFalse(TvRemoteController.shouldIgnoreKeyRepeat(KeyEvent.KEYCODE_DPAD_CENTER, 0))
        assertFalse(TvRemoteController.shouldIgnoreKeyRepeat(KeyEvent.KEYCODE_BACK, 0))
        assertTrue(TvRemoteController.shouldIgnoreKeyRepeat(KeyEvent.KEYCODE_DPAD_CENTER, 1))
        assertTrue(TvRemoteController.shouldIgnoreKeyRepeat(KeyEvent.KEYCODE_ENTER, 2))
        assertTrue(TvRemoteController.shouldIgnoreKeyRepeat(KeyEvent.KEYCODE_BACK, 1))
        assertTrue(TvRemoteController.shouldIgnoreKeyRepeat(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, 1))
        assertTrue(TvRemoteController.shouldIgnoreKeyRepeat(KeyEvent.KEYCODE_VOLUME_MUTE, 1))
        assertTrue(TvRemoteController.shouldIgnoreKeyRepeat(KeyEvent.KEYCODE_MENU, 1))
        assertTrue(TvRemoteController.shouldIgnoreKeyRepeat(KeyEvent.KEYCODE_CHANNEL_UP, 1))
        assertFalse(TvRemoteController.shouldIgnoreKeyRepeat(KeyEvent.KEYCODE_DPAD_UP, 3))
        assertFalse(TvRemoteController.shouldIgnoreKeyRepeat(KeyEvent.KEYCODE_DPAD_DOWN, 3))
        assertFalse(TvRemoteController.shouldIgnoreKeyRepeat(KeyEvent.KEYCODE_DPAD_LEFT, 3))
        assertFalse(TvRemoteController.shouldIgnoreKeyRepeat(KeyEvent.KEYCODE_DPAD_RIGHT, 3))
        assertFalse(TvRemoteController.shouldIgnoreKeyRepeat(KeyEvent.KEYCODE_MEDIA_FAST_FORWARD, 2))
        assertFalse(TvRemoteController.shouldIgnoreKeyRepeat(KeyEvent.KEYCODE_MEDIA_REWIND, 2))
    }
}
