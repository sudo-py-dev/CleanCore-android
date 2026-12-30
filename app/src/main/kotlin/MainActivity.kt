package com.cleancore.app

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.cleancore.app.settings.inLanguage

class MainActivity : ComponentActivity() {
    override fun attachBaseContext(base: Context) {
        val app = base.applicationContext as CleanCoreApp
        super.attachBaseContext(base.inLanguage(app.settings.state.value.language))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { AppRoot(application as CleanCoreApp, this) }
    }
}
