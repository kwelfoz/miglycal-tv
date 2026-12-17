package app.miglycal

import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import app.miglycal.ui.MiglycalApp

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        window.setBackgroundDrawableResource(android.R.color.black)
        vm.player.connect()
        setContent {
            // Storage access is granted per folder through Android's SAF picker.
            MiglycalApp(vm, hasPermission = true, requestPermission = {})
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        when (keyCode) {
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
            KeyEvent.KEYCODE_HEADSETHOOK -> {
                vm.player.toggle()
                return true
            }
            KeyEvent.KEYCODE_MEDIA_PLAY -> {
                if (!vm.player.state.value.playing) vm.player.toggle()
                return true
            }
            KeyEvent.KEYCODE_MEDIA_PAUSE -> {
                if (vm.player.state.value.playing) vm.player.toggle()
                return true
            }
            KeyEvent.KEYCODE_MEDIA_NEXT -> {
                vm.player.next()
                return true
            }
            KeyEvent.KEYCODE_MEDIA_PREVIOUS -> {
                vm.player.prev()
                return true
            }
            KeyEvent.KEYCODE_MEDIA_REWIND -> {
                vm.player.seekTo((vm.player.position() - 10_000L).coerceAtLeast(0L))
                return true
            }
            KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> {
                vm.player.seekTo(vm.player.position() + 10_000L)
                return true
            }
        }
        // D-pad, OK and Back are left to Compose / Android's normal focus system.
        return super.onKeyDown(keyCode, event)
    }
}