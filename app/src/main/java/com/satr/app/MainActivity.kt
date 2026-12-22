package com.satr.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.satr.app.data.DocStore
import com.satr.app.data.Fonts
import com.satr.app.ui.SatrApp
import com.satr.app.ui.theme.SatrTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        DocStore.init(applicationContext)
        Fonts.init(applicationContext)
        setContent {
            SatrTheme {
                SatrApp()
            }
        }
    }
}
