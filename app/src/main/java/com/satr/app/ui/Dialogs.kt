package com.satr.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.satr.app.data.Fonts
import com.satr.app.ui.components.SatrLogo
import com.satr.app.ui.theme.*

private val GUIDE = listOf(
    "লেখা" to "পাতায় চাপ দিয়ে লিখুন। লেখা ভরে গেলে পরের পেজ নিজেই তৈরি হবে।",
    "ফরম্যাট" to "লেখা নির্বাচন করে ফরম্যাট বার থেকে বোল্ড, হাইলাইট, আকার, ফন্ট বা অ্যালাইনমেন্ট বদলান।",
    "ফন্ট" to "Aa চেপে ফন্ট বদলান বা নিজের TTF/OTF ফন্ট যোগ করুন।",
    "কাগজ" to "A4, A5 বা Letter বেছে নিন।",
    "জুম" to "নিচের ডান কোণ থেকে পেজ ছোট বা বড় করুন। শতাংশে চাপ দিলে ১০০%-এ ফিরে আসবে।",
    "+ পেজ" to "হাতে নতুন পেজ যোগ করুন।",
    "PDF" to "PDF চেপে প্রিভিউ দেখুন, তারপর সেভ বা প্রিন্ট করুন।"
)

@Composable
fun GuideDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Paper,
        shape = RoundedCornerShape(16.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Surface)
                        .border(1.dp, Line, RoundedCornerShape(8.dp))
                        .padding(4.dp)
                ) {
                    SatrLogo(Modifier.fillMaxSize())
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("সাহায্য", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Text("সাতর যেভাবে ব্যবহার করবেন", fontSize = 12.sp, color = Grey600)
                }
            }
        },
        text = {
            Column(
                Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GUIDE.forEach { (label, desc) ->
                    Row(verticalAlignment = Alignment.Top) {
                        Text(
                            label,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Ink,
                            modifier = Modifier.width(64.dp)
                        )
                        Text(
                            desc,
                            fontSize = 13.sp,
                            lineHeight = 20.sp,
                            color = Grey600,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, shape = RoundedCornerShape(8.dp)) {
                Text("বুঝেছি", color = Ink, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@Composable
fun FontSheet(
    selected: String,
    onSelect: (String) -> Unit,
    onAdd: () -> Unit,
    onRemove: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Paper,
        dragHandle = { BottomSheetDefaults.DragHandle(color = Grey300) }
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("ফন্ট", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Spacer(Modifier.height(3.dp))
                    Text("লেখার জন্য ফন্ট বেছে নিন", fontSize = 13.sp, color = Grey600)
                }
            }
            Spacer(Modifier.height(18.dp))

            FontRow("সাধারণ", "ডিফল্ট", "", selected, onSelect, null)
            Spacer(Modifier.height(8.dp))
            FontRow("সেরিফ", "বইয়ের মতো", "serif", selected, onSelect, null)
            Spacer(Modifier.height(8.dp))
            FontRow("সমান প্রস্থ", "সমান জায়গার অক্ষর", "mono", selected, onSelect, null)

            Fonts.custom.forEach { font ->
                Spacer(Modifier.height(8.dp))
                FontRow(
                    name = font.name,
                    subtitle = "নিজের ফন্ট",
                    id = font.id,
                    selected = selected,
                    onSelect = onSelect,
                    onRemove = { onRemove(font.id) }
                )
            }

            Spacer(Modifier.height(16.dp))
            OutlinedButton(
                onClick = onAdd,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Ink.copy(alpha = 0.25f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Ink)
            ) {
                Text("নতুন ফন্ট যোগ করুন (TTF / OTF)", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "ফন্ট ফাইল শুধু এই ফোনেই থাকে।",
                fontSize = 11.sp,
                color = Grey600,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun FontRow(
    name: String,
    subtitle: String,
    id: String,
    selected: String,
    onSelect: (String) -> Unit,
    onRemove: (() -> Unit)?
) {
    val on = selected == id
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (on) AccentSoft else Surface)
            .border(1.dp, if (on) Accent.copy(alpha = 0.5f) else Line, shape)
            .clickable { onSelect(id) }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    name,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Ink,
                    maxLines = 1
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    subtitle,
                    fontSize = 11.sp,
                    color = Grey600,
                    maxLines = 1
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "আমার লেখা Aa 123",
                fontFamily = Fonts.family(id),
                fontSize = 17.sp,
                color = if (on) AccentDeep else InkSoft,
                maxLines = 1
            )
        }
        if (on) {
            Spacer(Modifier.width(8.dp))
            Icon(
                Icons.Default.Check,
                contentDescription = "নির্বাচিত",
                tint = Accent,
                modifier = Modifier.size(18.dp)
            )
        }
        if (onRemove != null) {
            IconButton(onClick = onRemove, modifier = Modifier.size(36.dp)) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "ফন্ট মুছুন",
                    tint = Grey600,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
