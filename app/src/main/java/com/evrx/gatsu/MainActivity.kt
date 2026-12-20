package com.evrx.gatsu

import android.os.Bundle
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.evrx.gatsu.ui.GatsuApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val incomingUri = intent.data
        if (
            incomingUri != null &&
            (intent.flags and Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION) != 0 &&
            (intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION) != 0
        ) {
            try {
                contentResolver.takePersistableUriPermission(
                    incomingUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
                // The temporary read grant still allows this opening session.
            }
        }
        setContent { GatsuApp(incomingUri = incomingUri) }
    }
}
