package com.satr.app.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.satr.app.R
import com.satr.app.data.DocStore
import com.satr.app.model.DocFile
import com.satr.app.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(onOpen: (String) -> Unit, onNew: () -> Unit) {
    var docs by remember { mutableStateOf(DocStore.list()) }
    var toDelete by remember { mutableStateOf<DocFile?>(null) }
    var showGuide by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(R.drawable.satr_logo),
                contentDescription = "Satr",
                modifier = Modifier.size(40.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("সাতর", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Ink)
                Text("Satr · লিখুন, সাজান, PDF করুন", fontSize = 12.sp, color = Grey600)
            }
            TextButton(onClick = { showGuide = true }) { Text("গাইড", color = Ink) }
        }
        HorizontalDivider(color = Grey100)

        if (docs.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    "এখনো কোনো লেখা নেই।\nনিচের বোতাম চেপে শুরু করুন।",
                    color = Grey600,
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                Modifier.weight(1f),
                contentPadding = PaddingValues(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(docs, key = { it.id }) { doc ->
                    DocCard(doc, onClick = { onOpen(doc.id) }, onLongClick = { toDelete = doc })
                }
            }
        }

        Button(
            onClick = onNew,
            modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp).height(54.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Ink, contentColor = Paper)
        ) {
            Text("+ নতুন লেখা", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        }
    }

    toDelete?.let { doc ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("লেখাটি মুছবেন?", color = Ink, fontWeight = FontWeight.Bold) },
            text = { Text("\"${doc.title}\" স্থায়ীভাবে মুছে যাবে।", color = Grey600) },
            confirmButton = {
                TextButton(onClick = {
                    DocStore.delete(doc.id)
                    docs = DocStore.list()
                    toDelete = null
                }) { Text("মুছুন", color = Ink) }
            },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("না", color = Grey600) } }
        )
    }

    if (showGuide) GuideDialog { showGuide = false }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DocCard(doc: DocFile, onClick: () -> Unit, onLongClick: () -> Unit) {
    val fmt = remember { SimpleDateFormat("d MMM yyyy, h:mm a", Locale.ENGLISH) }
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Paper)
            .border(1.dp, Grey100, shape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(16.dp)
    ) {
        Text(
            doc.title,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            color = Ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(4.dp))
        Text(
            "${doc.pages.size} পেজ · ${doc.paper.label} · ${fmt.format(Date(doc.updated))}",
            fontSize = 12.sp,
            color = Grey600
        )
    }
}
