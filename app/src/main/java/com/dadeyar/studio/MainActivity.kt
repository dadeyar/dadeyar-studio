package com.dadeyar.studio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.dadeyar.studio.data.StudioStorage
import com.dadeyar.studio.network.AiProviderService
import com.dadeyar.studio.network.GeminiTtsService
import com.dadeyar.studio.network.OmniVoiceSpaceService
import com.dadeyar.studio.network.VoiceStudioService
import com.dadeyar.studio.security.ActivationOutcome
import com.dadeyar.studio.security.LicenseManager
import com.dadeyar.studio.security.LicenseStatus
import com.dadeyar.studio.ui.components.SplashScreenOverlay
import com.dadeyar.studio.ui.screens.ActivationScreen
import com.dadeyar.studio.ui.screens.MainShellScreen
import com.dadeyar.studio.ui.theme.DadeyarStudioTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val licenseManager = LicenseManager(applicationContext)
        val storage = StudioStorage(applicationContext)
        val aiService = AiProviderService()
        val voiceStudioService = VoiceStudioService()
        val omniVoiceService = OmniVoiceSpaceService()
        val geminiTtsService = GeminiTtsService()
        val deviceId = licenseManager.getDeviceId()
        com.dadeyar.studio.quality.StudioQualityMonitor.init(applicationContext, deviceId)

        setContent {
            DadeyarStudioTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    var showSplash by remember { mutableStateOf(true) }
                    var licenseStatus by remember { mutableStateOf(licenseManager.getLicenseStatus()) }

                    Box(modifier = Modifier.fillMaxSize()) {
                        if (licenseStatus !is LicenseStatus.Active) {
                            ActivationScreen(
                                deviceId = deviceId,
                                currentStatus = licenseStatus,
                                onSubmitCode = { code ->
                                    val outcome = licenseManager.activateWithCode(code)
                                    if (outcome is ActivationOutcome.Success) {
                                        licenseStatus = outcome.status
                                    }
                                    outcome
                                }
                            )
                        } else {
                            MainShellScreen(
                                storage = storage,
                                deviceId = deviceId,
                                licenseStatus = licenseStatus,
                                aiService = aiService,
                                voiceStudioService = voiceStudioService,
                                omniVoiceService = omniVoiceService,
                                geminiTtsService = geminiTtsService
                            )
                        }

                        SplashScreenOverlay(
                            visible = showSplash,
                            onFinished = { showSplash = false }
                        )
                    }
                }
            }
        }
    }
}
