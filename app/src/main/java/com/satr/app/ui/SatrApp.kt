package com.satr.app.ui

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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

private sealed interface Screen {
    data object Onboarding : Screen
    data object Home : Screen
    data class Editor(val editor: DocEditor) : Screen
}

@Composable
fun SatrApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("satr", Context.MODE_PRIVATE) }
    var screen by remember {
        mutableStateOf<Screen>(if (prefs.getBoolean("onboarded", false)) Screen.Home else Screen.Onboarding)
    }

    fun closeEditor(editor: DocEditor) {
        if (editor.revision > 0) DocStore.save(editor.toDoc())
        screen = Screen.Home
    }

    BackHandler(enabled = screen is Screen.Editor) {
        (screen as? Screen.Editor)?.let { closeEditor(it.editor) }
    }

    Box(Modifier.fillMaxSize().background(Paper)) {
        AnimatedContent(
            targetState = screen,
            transitionSpec = {
                when {
                    targetState is Screen.Editor -> {
                        (slideInHorizontally(tween(360, easing = FastOutSlowInEasing)) { it / 5 } +
                            fadeIn(tween(260, delayMillis = 40))) togetherWith
                            fadeOut(tween(160))
                    }
                    initialState is Screen.Editor -> {
                        (fadeIn(tween(280, delayMillis = 40))) togetherWith
                            (slideOutHorizontally(tween(300, easing = FastOutSlowInEasing)) { it / 6 } +
                                fadeOut(tween(180)))
                    }
                    else -> fadeIn(tween(320)) togetherWith fadeOut(tween(200))
                }
            },
            label = "screen"
        ) { state ->
            when (state) {
                Screen.Onboarding -> OnboardingScreen {
                    prefs.edit().putBoolean("onboarded", true).apply()
                    screen = Screen.Home
                }
                Screen.Home -> HomeScreen(
                    onOpen = { id -> DocStore.load(id)?.let { screen = Screen.Editor(DocEditor.from(it)) } },
                    onNew = {
                        val editor = DocEditor.newDoc()
                        editor.requestFocus(0, 0)
                        screen = Screen.Editor(editor)
                    }
                )
                is Screen.Editor -> EditorScreen(
                    editor = state.editor,
                    onClose = { closeEditor(state.editor) }
                )
            }
        }
    }
}
