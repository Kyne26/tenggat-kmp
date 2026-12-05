package id.tenggat.app

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts

class MainActivity : ComponentActivity() {
    private var permCb: ((Boolean) -> Unit)? = null
    private val permLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        permCb?.invoke(ok); permCb = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        AppCtx.requestPerm = { cb -> permCb = cb; permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (Nav.tab != 0) Nav.tab = 0
                else { isEnabled = false; onBackPressedDispatcher.onBackPressed() }
            }
        })
        setContent { App() }
    }

    override fun onDestroy() {
        AppCtx.requestPerm = null
        super.onDestroy()
    }
}
