package com.glassdial.phone

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.glassdial.phone.core.DialerRole
import com.glassdial.phone.data.Prefs
import com.glassdial.phone.ui.GlassDialTheme
import com.glassdial.phone.ui.LockedScreen
import com.glassdial.phone.ui.MainShell
import com.glassdial.phone.ui.OnboardingScreen
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {

    private var refreshTick = mutableStateOf(0)
    private var prefillNumber = mutableStateOf<String?>(null)
    private var requestedTab = mutableStateOf<String?>(null)

    private val permLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { refreshTick.value += 1 }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntent(intent)
        setContent { Root() }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
        refreshTick.value += 1
    }

    override fun onResume() {
        super.onResume()
        refreshTick.value += 1
    }

    private fun handleIntent(i: Intent?) {
        if (i == null) return
        if (i.action == Intent.ACTION_DIAL || i.action == Intent.ACTION_VIEW) {
            i.data?.schemeSpecificPart?.let { prefillNumber.value = it }
        }
        i.getStringExtra("tab")?.let { requestedTab.value = it }
    }

    fun requestPerms() {
        val perms = buildList {
            add(Manifest.permission.READ_CONTACTS)
            add(Manifest.permission.WRITE_CONTACTS)
            add(Manifest.permission.READ_CALL_LOG)
            add(Manifest.permission.READ_PHONE_STATE)
            add(Manifest.permission.READ_PHONE_NUMBERS)
            add(Manifest.permission.CALL_PHONE)
            add(Manifest.permission.ANSWER_PHONE_CALLS)
            if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
        }
        permLauncher.launch(perms.toTypedArray())
    }

    private fun allPermsGranted(): Boolean {
        fun has(p: String) = ContextCompat.checkSelfPermission(this, p) == PackageManager.PERMISSION_GRANTED
        return has(Manifest.permission.READ_CONTACTS) &&
            has(Manifest.permission.READ_CALL_LOG) &&
            has(Manifest.permission.READ_PHONE_STATE) &&
            has(Manifest.permission.CALL_PHONE) &&
            (Build.VERSION.SDK_INT < 33 || has(Manifest.permission.POST_NOTIFICATIONS))
    }

    @Composable
    fun Root() {
        val tick by refreshTick
        val dark by Prefs.darkTheme(this).collectAsState(initial = false)
        val appLock by Prefs.appLock(this).collectAsState(initial = false)
        var unlocked by remember { mutableStateOf(false) }

        val isDefault = remember(tick) { DialerRole.isDefaultDialer(this) }
        val permsOk = remember(tick) { allPermsGranted() }

        GlassDialTheme(dark = dark) {
            when {
                !permsOk || !isDefault -> OnboardingScreen(
                    permsGranted = permsOk,
                    isDefaultDialer = isDefault,
                    onRequestPerms = { requestPerms() },
                    onRequestRole = { DialerRole.requestRole(this, 77) }
                )
                appLock && !unlocked -> {
                    LaunchedEffect(Unit) { runBiometric { unlocked = true } }
                    LockedScreen(onUnlock = { runBiometric { unlocked = true } })
                }
                else -> MainShell(
                    initialTab = requestedTab.value,
                    prefillNumber = prefillNumber.value,
                    onPrefillConsumed = { prefillNumber.value = null },
                    onTabConsumed = { requestedTab.value = null }
                )
            }
        }
    }

    private fun runBiometric(onOk: () -> Unit) {
        val bm = BiometricManager.from(this)
        val can = bm.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL
        )
        if (can != BiometricManager.BIOMETRIC_SUCCESS) { onOk(); return }
        val prompt = BiometricPrompt(
            this,
            ContextCompat.getMainExecutor(this),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) { onOk() }
            }
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock GlassDial")
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
            .build()
        prompt.authenticate(info)
    }
}
