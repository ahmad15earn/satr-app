package com.satr.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.satr.app.data.DocStore
import com.satr.app.data.Fonts
import com.satr.app.ui.SatrApp
import com.satr.app.ui.theme.SatrTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        DocStore.init(applicationContext)
        Fonts.init(applicationContext)
        setContent {
            SatrTheme { SatrApp() }
        }
    }
}
