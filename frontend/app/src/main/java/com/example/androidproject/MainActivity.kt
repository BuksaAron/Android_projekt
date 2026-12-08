package com.example.androidproject

import android.Manifest
import android.animation.ObjectAnimator
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.animation.doOnEnd
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import com.example.androidproject.network.RetrofitClient
import com.example.androidproject.ui.theme.AndroidProjectTheme
import com.example.progr3ssapp.ui.navigation.AppNavGraph
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Az alkalmazás egyetlen Activity-je (belépési pont).
 * Itt indul a Retrofit, a splash képernyő animációja és a Compose felület (AppNavGraph).
 */
class MainActivity : ComponentActivity() {

    // Android 17+ (BAKLAVA) alatt a helyi hálózat eléréséhez (backend a LAN-on) külön engedély kell.
    // Ez a launcher kéri el az engedélyt, és figyelmeztet, ha a felhasználó elutasította.
    private val requestLocalNetworkPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (!granted) {
                Toast.makeText(
                    this,
                    "Local network access is required to reach the backend server",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

    // Az Activity létrehozásakor fut le: inicializálás, splash, majd a Compose tartalom beállítása.
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // A hálózati réteg megkapja az alkalmazás Context-jét, hogy az interceptor ki tudja olvasni a tokent.
        RetrofitClient.init(applicationContext)
        // Rendszer-szintű (Android 12+) splash képernyő bekapcsolása.
        val splashScreen = installSplashScreen()

        requestLocalNetworkPermissionIfNeeded()

        // A splash 1,5 másodpercig marad látható; amíg az isLoading igaz, az app nem rajzol tovább.
        var isLoading = true
        lifecycleScope.launch {
            delay(1500L)
            isLoading = false
        }
        splashScreen.setKeepOnScreenCondition { isLoading }

        // Kilépő animáció: a splash 0,5 mp alatt elhalványul, majd eltávolítjuk.
        splashScreen.setOnExitAnimationListener { splashScreenViewProvider ->
            val view = splashScreenViewProvider.view
            val fadeOut = ObjectAnimator.ofFloat(view, View.ALPHA, 1f, 0f).apply {
                duration = 500L
                interpolator = AccelerateDecelerateInterpolator()
                doOnEnd {
                    splashScreenViewProvider.remove()
                }
            }
            fadeOut.start()
        }

        // Az app a teljes képernyőt használja (a rendszersáv alá is rajzol).
        enableEdgeToEdge()
        setContent {
            // A Material3 téma (színek, betűtípusok) köré csomagoljuk az egész appot.
            AndroidProjectTheme {
                // Itt kezdődik az összes képernyő és a köztük lévő navigáció.
                AppNavGraph()
            }
        }
    }

    // Csak új Android verzión kéri el a helyi hálózati engedélyt, és csak akkor, ha még nincs megadva.
    private fun requestLocalNetworkPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA &&
            checkSelfPermission(Manifest.permission.ACCESS_LOCAL_NETWORK) != PackageManager.PERMISSION_GRANTED
        ) {
            requestLocalNetworkPermission.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
        }
    }
}