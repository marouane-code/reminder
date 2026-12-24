package com.eyecare.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eyecare.app.domain.model.AppLanguage
import com.eyecare.app.domain.model.AppSettings
import com.eyecare.app.notifications.NotificationHelper
import com.eyecare.app.ui.localization.LocalAppStrings
import com.eyecare.app.ui.localization.getAppStrings
import com.eyecare.app.ui.navigation.EyeCareNavGraph
import com.eyecare.app.ui.theme.EyeCareTheme
import java.util.Locale

class MainActivity : ComponentActivity() {

    private var deepLinkMedicationId by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        deepLinkMedicationId = intent?.getStringExtra(NotificationHelper.EXTRA_MEDICATION_ID)

        val container = (application as EyeCareApplication).container

        setContent {
            val settings by container.settingsRepository.settings.collectAsStateWithLifecycle(
                initialValue = AppSettings()
            )

            val appStrings = getAppStrings(settings.appLanguage)
            val isRtl = when (settings.appLanguage) {
                AppLanguage.ARABIC, AppLanguage.DARIJA -> true
                AppLanguage.ENGLISH, AppLanguage.FRENCH -> false
                AppLanguage.SYSTEM -> Locale.getDefault().language in listOf("ar", "ary", "fa", "he", "ur")
            }
            val layoutDirection = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

            CompositionLocalProvider(
                LocalAppStrings provides appStrings,
                LocalLayoutDirection provides layoutDirection
            ) {
                EyeCareTheme(
                    themeMode = settings.themeMode,
                    appTheme = settings.appTheme
                ) {
                    EyeCareNavGraph(
                        container = container,
                        initialMedicationId = deepLinkMedicationId,
                        onConsumeInitialMedication = { deepLinkMedicationId = null }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        deepLinkMedicationId = intent.getStringExtra(NotificationHelper.EXTRA_MEDICATION_ID)
    }
}
