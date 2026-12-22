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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
    "Aa" to "লেখার ফন্ট বদলান—ডিফল্ট, Serif, Monospace বা নিজের আপলোড করা ফন্ট।",
    "A4 ▾" to "কাগজের আকার বেছে নিন: A4, A5 বা Letter।",
    "B  I  U  S" to "লেখা নির্বাচন করে চাপুন: বোল্ড, ইটালিক, আন্ডারলাইন, কাটা দাগ। আবার চাপলে উঠে যাবে।",
    "16   x²   x₂" to "লেখার আকার, উপরে বা নিচে লেখা। একই বোতাম আবার চাপলে সাধারণ লেখায় ফিরবে।",
    "● ● ● ●" to "হাইলাইটের রং। যে রং চালু আছে সেটি আবার চাপলে হাইলাইট সরে যাবে।",
    "বাম · মাঝে · ডানে" to "পুরো লেখার অবস্থান ঠিক করে। সব পেজে একই রকম থাকবে।",
    "−  ১০০%  +" to "পেজ জুম করুন বা ছোট করুন। শতাংশে চাপ দিলে আবার ১০০%-এ ফিরবে।",
    "মুছুন" to "নির্বাচিত লেখার সব ফরম্যাট সরিয়ে দেয়।",
    "+ পেজ" to "নতুন পেজ যোগ করে। লেখা পেজের শেষে পৌঁছালে নিজে থেকেই পরের পেজে যাবে।",
    "PDF" to "যেমন দেখছেন ঠিক তেমন PDF সেভ হবে। কোথায় সেভ হবে সেটাও আপনি বেছে নেবেন।"
)

@Composable
fun GuideDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Paper,
        shape = RoundedCornerShape(28.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Surface,
                    border = BorderStroke(1.dp, Line),
                    modifier = Modifier.size(40.dp)
                ) {
                    SatrLogo(Modifier.fillMaxSize().padding(4.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("সাতর গাইড", fontWeight = FontWeight.Bold, color = Ink, fontSize = 20.sp)
                    Text("যা যা দরকার, এক নজরে", fontSize = 12.sp, color = Grey600)
                }
            }
        },
        text = {
            Column(
                Modifier
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GUIDE.forEach { (key, desc) ->
                    Row(verticalAlignment = Alignment.Top) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Grey50,
                            border = BorderStroke(1.dp, LineSoft),
                            modifier = Modifier.width(86.dp)
                        ) {
                            Text(
                                key,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Ink,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(desc, fontSize = 13.sp, lineHeight = 20.sp, color = Grey600, modifier = Modifier.weight(1f).padding(top = 3.dp))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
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
                    Text("লেখার ফন্ট", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Spacer(Modifier.height(3.dp))
                    Text("বেছে নিন কোন ফন্টে আপনার লেখা দেখা যাবে", fontSize = 13.sp, color = Grey600)
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = AccentSoft,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("Aa", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = AccentDeep)
                    }
                }
            }
            Spacer(Modifier.height(18.dp))

            FontRow("ডিফল্ট ফন্ট", "সবগুলো অক্ষর একসাথে", "", selected, onSelect, null)
            Spacer(Modifier.height(8.dp))
            FontRow("Serif", "ক্লাসিক, বইয়ের মতো", "serif", selected, onSelect, null)
            Spacer(Modifier.height(8.dp))
            FontRow("Monospace", "সমান জায়গার অক্ষর", "mono", selected, onSelect, null)

            if (Fonts.custom.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                Text("আমার ফন্ট", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Grey600, letterSpacing = 0.6.sp)
                Spacer(Modifier.height(8.dp))
                Fonts.custom.forEach { font ->
                    FontRow(
                        name = font.name,
                        subtitle = "আপলোড করা ফন্ট",
                        id = font.id,
                        selected = selected,
                        onSelect = onSelect,
                        onRemove = { onRemove(font.id) }
                    )
                    Spacer(Modifier.height(8.dp))
                }
            }

            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = onAdd,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Ink.copy(alpha = 0.25f)),
                colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(contentColor = Ink)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(8.dp))
                Text("আমার ফন্ট আপলোড (TTF / OTF)", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "ফন্ট ফাইল শুধু আপনার ফোনেই থাকে।",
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
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (on) AccentSoft else Surface)
            .border(1.dp, if (on) Accent.copy(alpha = 0.55f) else Line, shape)
            .clickable { onSelect(id) }
            .padding(start = 14.dp, top = 11.dp, bottom = 11.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(name, fontWeight = FontWeight.SemiBold, color = Ink, fontSize = 14.sp, maxLines = 1)
                Spacer(Modifier.width(6.dp))
                Text(subtitle, fontSize = 11.sp, color = Grey600, maxLines = 1)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "আমার লেখা Aa 123 · مرحبا",
                fontFamily = Fonts.family(id),
                fontSize = 18.sp,
                color = if (on) AccentDeep else InkSoft,
                maxLines = 1
            )
        }
        if (onRemove != null) {
            IconButton(onClick = onRemove, modifier = Modifier.size(38.dp)) {
                Icon(Icons.Default.Delete, contentDescription = "ফন্ট মুছুন", tint = Grey600, modifier = Modifier.size(19.dp))
            }
        } else if (on) {
            Box(
                Modifier.size(32.dp).clip(CircleShape).background(Accent),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Check, contentDescription = "নির্বাচিত", tint = Paper, modifier = Modifier.size(17.dp))
            }
        } else {
            Spacer(Modifier.width(32.dp))
        }
    }
}
