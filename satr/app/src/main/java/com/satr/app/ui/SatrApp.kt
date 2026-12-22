package com.satr.app.ui

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.satr.app.data.DocStore
import com.satr.app.editor.DocEditor
import com.satr.app.ui.theme.Paper

@Composable
fun SatrApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("satr", Context.MODE_PRIVATE) }
    var showOnboarding by remember { mutableStateOf(!prefs.getBoolean("onboarded", false)) }
    var current by remember { mutableStateOf<DocEditor?>(null) }

    Box(Modifier.fillMaxSize().background(Paper)) {
        val ed = current
        when {
            showOnboarding -> OnboardingScreen {
                prefs.edit().putBoolean("onboarded", true).apply()
                showOnboarding = false
            }
            ed != null -> {
                val close = {
                    if (ed.revision > 0) DocStore.save(ed.toDoc())
                    current = null
                }
                BackHandler { close() }
                EditorScreen(ed, onClose = close)
            }
            else -> HomeScreen(
                onOpen = { id -> DocStore.load(id)?.let { current = DocEditor.from(it) } },
                onNew = { current = DocEditor.newDoc() }
            )
        }
    }
}
