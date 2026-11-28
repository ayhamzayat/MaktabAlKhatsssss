package sy.alkhat.pos

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import sy.alkhat.pos.ui.AppViewModelFactory
import sy.alkhat.pos.ui.nav.AppNav
import sy.alkhat.pos.ui.theme.MaktabTheme

class MainActivity : ComponentActivity() {
    private var hasPhonePermission by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val factory = AppViewModelFactory((application as MaktabApp).container)
        refreshPermission()
        setContent {
            val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) refreshPermission()
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }
            MaktabTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { inner ->
                    androidx.compose.foundation.layout.Box(Modifier.padding(inner)) {
                        AppNav(factory = factory, hasPhonePermission = hasPhonePermission)
                    }
                }
            }
        }
    }

    private fun refreshPermission() {
        val call = ContextCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE)
        val state = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_PHONE_STATE)
        hasPhonePermission =
            call == PackageManager.PERMISSION_GRANTED && state == PackageManager.PERMISSION_GRANTED
    }
}
