package com.example.mygpmadmin

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.lifecycleScope
import com.example.mygpmadmin.ui.theme.MyGPMAdminTheme
import com.example.mygpmadmin.ui.theme.navigation.AppNavigation
import com.example.mygpmadmin.util.CrashReporter

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Installed first so a crash during the rest of startup is still captured.
        CrashReporter.install(applicationContext)
        CrashReporter.flush(applicationContext, lifecycleScope)

        setContent {
            MyGPMAdminTheme {
                AppNavigation()
            }
        }
    }
}