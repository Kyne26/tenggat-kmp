package id.tenggat.app

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/** Tab aktif; dibuat global supaya tombol Back Android bisa mengembalikan ke Beranda. */
object Nav {
    var tab by mutableStateOf(0)
}

@Composable
fun App() {
    TenggatTheme(Store.data.theme) {
        val t = LocalT.current
        val snack = remember { SnackbarHostState() }
        val scope = rememberCoroutineScope()
        val toast: (String) -> Unit = remember {
            { msg -> scope.launch { snack.currentSnackbarData?.dismiss(); snack.showSnackbar(msg) } }
        }
        val dialogs = remember {
            Dialogs().also { d ->
                // pesan dengan tombol aksi, mis. "Urungkan" setelah menghapus tenggat
                d.snackAction = { msg, label, action ->
                    scope.launch {
                        snack.currentSnackbarData?.dismiss()
                        val r = snack.showSnackbar(msg, actionLabel = label, duration = SnackbarDuration.Short)
                        if (r == SnackbarResult.ActionPerformed) action()
                    }
                }
            }
        }
        var addDate by remember { mutableStateOf("") }
        var calDate by remember { mutableStateOf<String?>(null) }

        // jadwalkan ulang pengingat setiap aplikasi dibuka (menyusul perubahan/zona waktu)
        LaunchedEffect(Unit) {
            Store.resync()
            // tanpa izin ini Android 13+ membuang semua notifikasi secara diam-diam
            requestNotificationPermission { ok -> if (ok) Store.resync() }
        }

        CompositionLocalProvider(LocalToast provides toast, LocalDialogs provides dialogs) {
            Scaffold(
                containerColor = t.bg,
                snackbarHost = { SnackbarHost(snack) },
                bottomBar = {
                    // hanya ikon, tanpa tulisan; ikon yang aktif membesar sedikit
                    NavigationBar(containerColor = t.bg) {
                        listOf(
                            "Beranda" to Icons.Filled.Home,
                            "Kalender" to Icons.Filled.DateRange,
                            "Tambah" to Icons.Filled.Add,
                            "Pengaturan" to Icons.Filled.Settings,
                        ).forEachIndexed { i, (label, icon) ->
                            NavigationBarItem(
                                selected = Nav.tab == i,
                                onClick = { if (i == 2) addDate = ""; Nav.tab = i },
                                icon = {
                                    val sc by animateFloatAsState(if (Nav.tab == i) 1.18f else 1f, tween(200), label = "ico")
                                    Icon(icon, label, modifier = Modifier.size(26.dp).scale(sc)) // label = deskripsi untuk pembaca layar
                                },
                                label = null,
                                alwaysShowLabel = false,
                                colors = NavigationBarItemDefaults.colors(
                                    indicatorColor = t.soft, selectedIconColor = t.brand,
                                    unselectedIconColor = t.mute,
                                ),
                            )
                        }
                    }
                },
            ) { inner ->
                Box(Modifier.padding(inner).consumeWindowInsets(inner).imePadding().fillMaxSize()) {
                    // pindah tab: layar lama memudar cepat, layar baru muncul sambil naik sedikit
                    AnimatedContent(
                        targetState = Nav.tab,
                        transitionSpec = {
                            (fadeIn(tween(240, delayMillis = 60)) + slideInVertically(tween(280)) { it / 24 })
                                .togetherWith(fadeOut(tween(110)))
                        },
                        label = "tab",
                    ) { tab ->
                        when (tab) {
                            0 -> HomeScreen(onAdd = { d -> addDate = d; Nav.tab = 2 })
                            1 -> CalendarScreen(calDate, onPaste = { d -> addDate = d; Nav.tab = 2 })
                            2 -> AddScreen(addDate, onSaved = { d ->
                                calDate = d; addDate = ""; Nav.tab = 1
                                toast("Tenggat disimpan")
                            })
                            else -> SettingsScreen()
                        }
                    }
                }
            }
            DialogHost(dialogs)
        }
    }
}