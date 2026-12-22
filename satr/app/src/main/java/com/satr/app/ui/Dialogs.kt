package com.satr.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.satr.app.data.Fonts
import com.satr.app.ui.theme.*

private val GUIDE = listOf(
    "B  I  U  S" to "লেখা select করে চাপুন: বোল্ড, ইটালিক, আন্ডারলাইন, কাটা দাগ। আবার চাপলে উঠে যাবে।",
    "x²   x₂" to "উপরে বা নিচে লেখা। একই বোতাম আবার চাপলে সাধারণ লেখায় ফিরবে।",
    "১৬   A+  A−" to "লেখার আকার। ১৬ চাপলে সাইজের তালিকা আসবে, A+ আর A− ধাপে ধাপে বাড়ায়-কমায়।",
    "রঙের বক্স" to "হাইলাইটের রং। যে রং আগে থেকে আছে সেটা আবার চাপলে উঠে যাবে।",
    "মুছুন" to "select করা লেখার সব ফরম্যাট সরিয়ে দেয়।",
    "বাম · মাঝে · ডানে" to "পুরো লেখার অবস্থান ঠিক করে। সব পেজে একই রকম থাকবে।",
    "Aa ফন্ট" to "ডিফল্ট, Serif, Monospace, অথবা আপনার নিজের আপলোড করা ফন্ট।",
    "+ পেজ" to "নতুন A4 পেজ যোগ করে। লেখা পেজের শেষে পৌঁছালে নিজে থেকেই পরের পেজে যাবে।",
    "−  100%  +" to "জুম কমান বা বাড়ান, যাতে ছোট লেখা সহজে পড়া যায়।",
    "A4 ▾" to "কাগজের সাইজ বদলান: A4, A5 বা Letter।",
    "PDF" to "যেমন দেখছেন ঠিক তেমন PDF সেভ হবে। কোথায় সেভ হবে সেটাও আপনি বেছে নেবেন।",
    "?" to "এই গাইডটি আবার দেখতে এখানে চাপুন।"
)

@Composable
fun GuideDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("সাতর গাইড", fontWeight = FontWeight.Bold, color = Ink) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                GUIDE.forEach { (key, desc) ->
                    Column {
                        Text(key, fontWeight = FontWeight.SemiBold, color = Ink)
                        Text(desc, fontSize = 14.sp, color = Grey600)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("বুঝেছি", color = Ink) } }
    )
}

@Composable
fun FontDialog(
    selected: String,
    onSelect: (String) -> Unit,
    onAdd: () -> Unit,
    onRemove: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ফন্ট বেছে নিন", fontWeight = FontWeight.Bold, color = Ink) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                FontRow("ডিফল্ট ফন্ট", "", selected, onSelect, null)
                FontRow("Serif", "serif", selected, onSelect, null)
                FontRow("Monospace", "mono", selected, onSelect, null)
                Fonts.custom.forEach { f ->
                    FontRow(f.name, f.id, selected, onSelect) { onRemove(f.id) }
                }
                Spacer(Modifier.height(14.dp))
                OutlinedButton(
                    onClick = onAdd,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("+ আমার ফন্ট আপলোড (TTF / OTF)", color = Ink)
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("বন্ধ করুন", color = Ink) } }
    )
}

@Composable
private fun FontRow(
    name: String,
    id: String,
    selected: String,
    onSelect: (String) -> Unit,
    onRemove: (() -> Unit)?
) {
    val on = selected == id
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (on) Grey100 else Paper)
            .clickable { onSelect(id) }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(name, fontWeight = FontWeight.SemiBold, color = Ink)
            Text(
                "আমার লেখা 123 · مرحبا",
                fontFamily = Fonts.family(id),
                fontSize = 15.sp,
                color = Grey600
            )
        }
        if (onRemove != null) {
            TextButton(onClick = onRemove) { Text("মুছুন", color = Grey600) }
        }
    }
}
