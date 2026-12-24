package com.satr.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.satr.app.data.DocStore
import com.satr.app.model.DocFile
import com.satr.app.ui.components.SatrLogo
import com.satr.app.ui.components.pressScale
import com.satr.app.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(onOpen: (String) -> Unit, onNew: () -> Unit) {
    var docs by remember { mutableStateOf(DocStore.list()) }
    var toDelete by remember { mutableStateOf<DocFile?>(null) }
    var showGuide by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }

    val filtered = remember(docs, query) {
        val q = query.trim()
        if (q.isEmpty()) docs else docs.filter { doc ->
            doc.title.contains(q, ignoreCase = true) ||
                doc.pages.any { it.text.contains(q, ignoreCase = true) }
        }
    }
    val totalPages = remember(docs) { docs.sumOf { it.pages.size } }

    Box(
        Modifier
            .fillMaxSize()
            .background(Paper)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp)
        ) {
            HomeHeader(onGuide = { showGuide = true })

            Spacer(Modifier.height(24.dp))

            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "আপনার লেখা",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Ink,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    "${docs.size.toBnDigits()}টি লেখা · ${totalPages.toBnDigits()} পেজ",
                    fontSize = 12.sp,
                    color = Grey600
                )
            }

            if (docs.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                SearchField(query = query, onQueryChange = { query = it })
                Spacer(Modifier.height(12.dp))
            }

            when {
                docs.isEmpty() -> EmptyState(Modifier.weight(1f).fillMaxWidth())
                filtered.isEmpty() -> NoResults(Modifier.weight(1f).fillMaxWidth()) { query = "" }
                else -> LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(items = filtered, key = { it.id }) { doc ->
                        DocCard(
                            doc = doc,
                            onClick = { onOpen(doc.id) },
                            onDelete = { toDelete = doc }
                        )
                    }
                }
            }
        }

        NewDocButton(
            onClick = onNew,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .fillMaxWidth()
        )
    }

    toDelete?.let { doc ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            containerColor = Paper,
            shape = RoundedCornerShape(16.dp),
            title = { Text("লেখাটি মুছবেন?", color = Ink, fontWeight = FontWeight.Bold) },
            text = { Text("\"${doc.title}\" স্থায়ীভাবে মুছে যাবে। এটি ফেরানো যাবে না।", color = Grey600) },
            confirmButton = {
                TextButton(
                    onClick = {
                        DocStore.delete(doc.id)
                        docs = DocStore.list()
                        toDelete = null
                    },
                    shape = RoundedCornerShape(8.dp)
                ) { Text("মুছুন", color = AccentDeep, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { toDelete = null }, shape = RoundedCornerShape(8.dp)) {
                    Text("রাখুন", color = Grey600)
                }
            }
        )
    }

    if (showGuide) GuideDialog { showGuide = false }
}

@Composable
private fun HomeHeader(onGuide: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(top = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Surface)
                .border(1.dp, Line, RoundedCornerShape(12.dp))
                .padding(5.dp)
        ) {
            SatrLogo(Modifier.fillMaxSize())
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text("সাতর", fontSize = 21.sp, fontWeight = FontWeight.Bold, color = Ink)
            Text("বাংলা, ইংরেজি ও আরবি লেখার খাতা", fontSize = 11.sp, color = Grey600)
        }
        val helpInteraction = remember { MutableInteractionSource() }
        Box(
            Modifier
                .pressScale(helpInteraction, pressedScale = 0.97f)
                .clip(RoundedCornerShape(8.dp))
                .clickable(
                    interactionSource = helpInteraction,
                    indication = null,
                    onClick = onGuide
                )
                .padding(8.dp)
        ) {
            Text("সাহায্য", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Grey600)
        }
    }
}

@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .height(46.dp)
            .clip(shape)
            .background(Surface)
            .border(1.dp, Line, shape)
            .padding(start = 12.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Default.Search,
            contentDescription = null,
            tint = Grey600,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            textStyle = TextStyle(color = Ink, fontSize = 15.sp),
            cursorBrush = SolidColor(Accent),
            modifier = Modifier.weight(1f),
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text("শিরোনাম বা লেখা খুঁজুন", color = Grey600, fontSize = 14.sp)
                    }
                    inner()
                }
            }
        )
        if (query.isNotEmpty()) {
            IconButton(onClick = { onQueryChange("") }, modifier = Modifier.size(34.dp)) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "খোঁজা মুছুন",
                    tint = Grey600,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun DocCard(
    doc: DocFile,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    var menuOpen by remember(doc.id) { mutableStateOf(false) }
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(12.dp)
    val initial = doc.title.trim().firstOrNull()?.toString() ?: "স"

    Row(
        Modifier
            .fillMaxWidth()
            .pressScale(interaction, pressedScale = 0.985f)
            .clip(shape)
            .background(Surface)
            .border(1.dp, LineSoft, shape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(start = 12.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Grey50),
            contentAlignment = Alignment.Center
        ) {
            Text(initial, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = InkSoft)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                doc.title,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "${doc.pages.size.toBnDigits()} পেজ · ${doc.paper.label} · ${relativeTime(doc.updated)}",
                fontSize = 12.sp,
                color = Grey600,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box {
            IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Default.MoreVert, contentDescription = "আরও", tint = Grey600)
            }
            DropdownMenu(
                expanded = menuOpen,
                onDismissRequest = { menuOpen = false },
                containerColor = Surface,
                shape = RoundedCornerShape(12.dp)
            ) {
                DropdownMenuItem(
                    text = { Text("খুলুন", color = Ink) },
                    onClick = {
                        menuOpen = false
                        onClick()
                    }
                )
                DropdownMenuItem(
                    text = { Text("মুছুন", color = AccentDeep) },
                    leadingIcon = { Icon(Icons.Default.Delete, null, tint = AccentDeep) },
                    onClick = {
                        menuOpen = false
                        onDelete()
                    }
                )
            }
        }
    }
}

@Composable
private fun EmptyState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(bottom = 86.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        SatrLogo(Modifier.size(88.dp))
        Spacer(Modifier.height(18.dp))
        Text("এখনো কোনো লেখা নেই", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink)
        Spacer(Modifier.height(6.dp))
        Text(
            "নতুন লেখা চাপুন, তারপর পাতায় লিখতে শুরু করুন।",
            fontSize = 14.sp,
            lineHeight = 21.sp,
            color = Grey600,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun NoResults(modifier: Modifier = Modifier, onClear: () -> Unit) {
    Column(
        modifier = modifier.padding(bottom = 86.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("কিছু পাওয়া যায়নি", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = Ink)
        Spacer(Modifier.height(6.dp))
        Text(
            "এই শব্দে কোনো লেখা নেই।",
            fontSize = 13.sp,
            color = Grey600,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        TextButton(onClick = onClear, shape = RoundedCornerShape(8.dp)) {
            Text("খোঁজা মুছে ফেলুন", color = AccentDeep, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun NewDocButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        modifier = modifier
            .height(52.dp)
            .pressScale(interaction, pressedScale = 0.98f),
        shape = RoundedCornerShape(12.dp),
        color = Ink,
        contentColor = Paper,
        shadowElevation = 0.dp,
        interactionSource = interaction
    ) {
        Row(
            Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("নতুন লেখা", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

private fun relativeTime(ms: Long): String {
    val diff = System.currentTimeMillis() - ms
    return when {
        diff < 0 -> SimpleDateFormat("d MMM yyyy", Locale.forLanguageTag("bn-BD")).format(Date(ms))
        diff < 60_000 -> "এখন"
        diff < 3_600_000 -> "${(diff / 60_000).toBnDigits()} মিনিট আগে"
        diff < 86_400_000 -> "আজ, " + SimpleDateFormat("h:mm", Locale.ENGLISH).format(Date(ms)).toBnDigits()
        diff < 172_800_000 -> "গতকাল"
        else -> SimpleDateFormat("d MMM yyyy", Locale.forLanguageTag("bn-BD")).format(Date(ms))
    }
}

fun String.toBnDigits(): String {
    val bn = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
    return buildString(length) {
        for (ch in this@toBnDigits) append(if (ch in '0'..'9') bn[ch - '0'] else ch)
    }
}

fun Int.toBnDigits(): String = toString().toBnDigits()

fun Long.toBnDigits(): String = toString().toBnDigits()
