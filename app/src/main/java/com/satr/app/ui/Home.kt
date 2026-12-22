package com.satr.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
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
import kotlinx.coroutines.delay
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
    val today = remember {
        SimpleDateFormat("d MMMM, EEEE", Locale.forLanguageTag("bn-BD")).format(Date())
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Paper, Color(0xFFFAF6EF))))
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp)
        ) {
            HomeHeader(onGuide = { showGuide = true })

            Spacer(Modifier.height(10.dp))
            Text(
                text = "আজ কী লিখবেন?",
                fontSize = 30.sp,
                lineHeight = 36.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp,
                color = Ink
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "ভাবনাগুলোকে কাগজে নামান—বাংলা, English আর العربية, একসাথে।",
                fontSize = 14.sp,
                lineHeight = 21.sp,
                color = Grey600
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                MetaPill("${docs.size.toBnDigits()}টি লেখা")
                MetaPill("${totalPages.toBnDigits()} পেজ")
                Text(
                    today,
                    fontSize = 12.sp,
                    color = Grey600,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            if (docs.isNotEmpty()) {
                Spacer(Modifier.height(18.dp))
                SearchField(query = query, onQueryChange = { query = it })
                Spacer(Modifier.height(16.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("আপনার লেখা", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                    Spacer(Modifier.width(8.dp))
                    Surface(shape = CircleShape, color = AccentSoft) {
                        Text(
                            filtered.size.toBnDigits(),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = AccentDeep,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
            }

            when {
                docs.isEmpty() -> EmptyState(Modifier.weight(1f).fillMaxWidth())
                filtered.isEmpty() -> NoResults(query, Modifier.weight(1f).fillMaxWidth()) { query = "" }
                else -> LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 108.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(filtered, key = { _, doc -> doc.id }) { index, doc ->
                        DocCard(
                            doc = doc,
                            index = index,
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
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .fillMaxWidth()
        )
    }

    toDelete?.let { doc ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            containerColor = Paper,
            shape = RoundedCornerShape(28.dp),
            title = { Text("লেখাটি মুছবেন?", color = Ink, fontWeight = FontWeight.Bold) },
            text = { Text("\"${doc.title}\" স্থায়ীভাবে মুছে যাবে। এটি ফেরানো যাবে না।", color = Grey600) },
            confirmButton = {
                TextButton(onClick = {
                    DocStore.delete(doc.id)
                    docs = DocStore.list()
                    toDelete = null
                }) { Text("মুছুন", color = AccentDeep, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { toDelete = null }) { Text("রাখুন", color = Grey600) }
            }
        )
    }

    if (showGuide) GuideDialog { showGuide = false }
}

@Composable
private fun HomeHeader(onGuide: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(15.dp),
            color = Surface,
            border = BorderStroke(1.dp, Line),
            shadowElevation = 1.dp,
            modifier = Modifier.size(46.dp)
        ) {
            SatrLogo(Modifier.fillMaxSize().padding(5.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("সাতর", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Ink, letterSpacing = 0.2.sp)
            Text(
                "SATR · WRITING STUDIO",
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.7.sp,
                color = Accent
            )
        }
        val interaction = remember { MutableInteractionSource() }
        Box(
            Modifier
                .size(42.dp)
                .pressScale(interaction)
                .clip(CircleShape)
                .background(Surface)
                .border(1.dp, Line, CircleShape)
                .clickable(interactionSource = interaction, indication = null, onClick = onGuide),
            contentAlignment = Alignment.Center
        ) {
            Text("?", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = Ink)
        }
    }
}

@Composable
private fun MetaPill(label: String) {
    Surface(shape = RoundedCornerShape(50), color = Surface, border = BorderStroke(1.dp, Line)) {
        Text(
            label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = InkSoft,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(shape)
            .background(Surface)
            .border(1.dp, Line, shape)
            .padding(start = 14.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Default.Search, contentDescription = null, tint = Grey600, modifier = Modifier.size(19.dp))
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
                        Text("শিরোনাম বা লেখা খুঁজুন", color = Grey600.copy(alpha = 0.8f), fontSize = 14.sp)
                    }
                    inner()
                }
            }
        )
        AnimatedVisibility(visible = query.isNotEmpty(), enter = fadeIn(tween(160)), exit = fadeOut(tween(120))) {
            IconButton(onClick = { onQueryChange("") }, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.Close, contentDescription = "খোঁজা মুছুন", tint = Grey600, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun DocCard(
    doc: DocFile,
    index: Int,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    var visible by remember(doc.id) { mutableStateOf(false) }
    var menuOpen by remember(doc.id) { mutableStateOf(false) }
    LaunchedEffect(doc.id) {
        delay((minOf(index, 6) * 42L))
        visible = true
    }
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(20.dp)
    val initial = doc.title.trim().firstOrNull()?.toString() ?: "স"

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(320)) + slideInVertically(
            animationSpec = spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMediumLow),
            initialOffsetY = { it / 4 }
        ),
        exit = fadeOut(tween(120))
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .pressScale(interaction)
                .shadow(2.dp, shape, clip = false, ambientColor = Ink.copy(alpha = 0.06f), spotColor = Ink.copy(alpha = 0.08f))
                .clip(shape)
                .background(Surface)
                .border(1.dp, LineSoft, shape)
                .clickable(interactionSource = interaction, indication = null, onClick = onClick)
                .padding(start = 14.dp, top = 14.dp, bottom = 14.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(AccentSoft),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    initial,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    color = AccentDeep
                )
            }
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    doc.title,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(5.dp))
                Text(
                    "${doc.pages.size.toBnDigits()} পেজ  ·  ${doc.paper.label}  ·  ${relativeTime(doc.updated)}",
                    fontSize = 12.sp,
                    color = Grey600,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box {
                IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(42.dp)) {
                    Icon(Icons.Default.MoreVert, contentDescription = "আরও", tint = Grey600)
                }
                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false },
                    containerColor = Surface,
                    shape = RoundedCornerShape(16.dp)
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
}

@Composable
private fun EmptyState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(bottom = 86.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(Modifier.size(170.dp), contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .size(112.dp)
                    .rotate(8f)
                    .clip(RoundedCornerShape(28.dp))
                    .background(AccentSoft)
            )
            Box(
                Modifier
                    .size(112.dp)
                    .rotate(-7f)
                    .clip(RoundedCornerShape(28.dp))
                    .background(Grey100)
            )
            Surface(
                shape = RoundedCornerShape(30.dp),
                color = Surface,
                border = BorderStroke(1.dp, Line),
                shadowElevation = 7.dp,
                modifier = Modifier.size(122.dp)
            ) {
                SatrLogo(Modifier.fillMaxSize().padding(17.dp))
            }
        }
        Spacer(Modifier.height(20.dp))
        Text("প্রথম পাতাটি এখনো ফাঁকা", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Ink)
        Spacer(Modifier.height(8.dp))
        Text(
            "একটি নতুন লেখা শুরু করুন। আপনার লেখা নিজে থেকেই\nপেজে সাজবে আর ফোনে সেভ থাকবে।",
            fontSize = 14.sp,
            lineHeight = 22.sp,
            color = Grey600,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("বাংলা", "English", "العربية").forEach { label ->
                Surface(shape = RoundedCornerShape(50), color = Grey50, border = BorderStroke(1.dp, Line)) {
                    Text(
                        label,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = InkSoft,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun NoResults(query: String, modifier: Modifier = Modifier, onClear: () -> Unit) {
    Column(
        modifier = modifier.padding(bottom = 86.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            Modifier.size(64.dp).clip(CircleShape).background(Grey100),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Search, contentDescription = null, tint = Grey600, modifier = Modifier.size(28.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text("কিছু পাওয়া যায়নি", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = Ink)
        Spacer(Modifier.height(6.dp))
        Text("\"$query\" নামে কোনো লেখা নেই।", fontSize = 13.sp, color = Grey600, textAlign = TextAlign.Center)
        Spacer(Modifier.height(10.dp))
        TextButton(onClick = onClear) { Text("খোঁজা মুছুন", color = AccentDeep, fontWeight = FontWeight.SemiBold) }
    }
}

@Composable
private fun NewDocButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(18.dp)
    Surface(
        onClick = onClick,
        modifier = modifier
            .height(56.dp)
            .pressScale(interaction, pressedScale = 0.975f),
        shape = shape,
        color = Ink,
        contentColor = Paper,
        shadowElevation = 12.dp,
        interactionSource = interaction
    ) {
        Row(
            Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(21.dp))
            Spacer(Modifier.width(8.dp))
            Text("নতুন লেখা", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.1.sp)
        }
    }
}

private fun relativeTime(ms: Long): String {
    val now = System.currentTimeMillis()
    val diff = now - ms
    return when {
        diff in 0 until 60_000 -> "এখনই"
        diff in 0 until 3_600_000 -> "${(diff / 60_000).toBnDigits()} মিনিট আগে"
        diff in 0 until 86_400_000 -> "আজ, " + SimpleDateFormat("h:mm a", Locale.ENGLISH).format(Date(ms)).toBnDigits()
        diff in 0 until 172_800_000 -> "গতকাল"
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
