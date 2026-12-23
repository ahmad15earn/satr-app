package com.satr.app.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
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
    data object Home : Screen
    data class Editor(val editor: DocEditor) : Screen
}

@Composable
fun SatrApp() {
    val context = LocalContext.current
    var screen by remember { mutableStateOf<Screen>(Screen.Home) }

    fun closeEditor(editor: DocEditor) {
        if (editor.revision > 0) {
            val ok = DocStore.save(editor.toDoc())
            if (!ok) Toast.makeText(context, "লেখা সেভ করা যায়নি", Toast.LENGTH_SHORT).show()
        }
        screen = Screen.Home
    }

    BackHandler(enabled = screen is Screen.Editor) {
        (screen as? Screen.Editor)?.let { closeEditor(it.editor) }
    }

    Box(Modifier.fillMaxSize().background(Paper)) {
        AnimatedContent(
            targetState = screen,
            transitionSpec = {
                if (targetState is Screen.Editor) {
                    (slideInHorizontally(tween(220)) { it / 8 } + fadeIn(tween(220))) togetherWith
                        fadeOut(tween(140))
                } else {
                    fadeIn(tween(200)) togetherWith fadeOut(tween(140))
                }
            },
            label = "screen"
        ) { state ->
            when (state) {
                Screen.Home -> HomeScreen(
                    onOpen = { id ->
                        val doc = DocStore.load(id)
                        if (doc != null) {
                            screen = Screen.Editor(DocEditor.from(doc))
                        } else {
                            Toast.makeText(context, "লেখাটি খোলা যায়নি", Toast.LENGTH_SHORT).show()
                        }
                    },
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
