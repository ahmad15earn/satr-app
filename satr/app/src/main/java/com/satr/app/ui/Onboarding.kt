package com.satr.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.satr.app.R
import com.satr.app.ui.theme.*

private data class Slide(val badge: String, val title: String, val body: String)

private val SLIDES = listOf(
    Slide("", "স্বাগতম সাতর", "বাংলা, English আর العربية, তিন ভাষাতেই সহজে লিখুন। লেখা যেমন দেখবেন, PDF-ও তেমনই হবে।"),
    Slide("A4", "পেজে ভাগ করা লেখা", "লেখা নিজে থেকে A4 পেজে ভাগ হবে। পেজের মাঝে থাকবে gap, নিচে থাকবে পেজ নম্বর।"),
    Slide("B I U", "ফরম্যাট টুল", "লেখা select করে B, I, U, S চাপুন। আকার বদলান, হাইলাইট করুন, বাম, মাঝে বা ডানে সাজান।"),
    Slide("x²  x₂", "উপরে ও নিচে লেখা", "x² চাপলে লেখা উপরে, x₂ চাপলে নিচে বসবে। আরবি, বাংলা, English, যেকোনো কিছু লেখা যাবে।"),
    Slide("Aa", "আপনার নিজের ফন্ট", "Aa বোতাম থেকে নিজের TTF বা OTF ফন্ট upload করুন এবং লেখায় ব্যবহার করুন।"),
    Slide("PDF", "যেমন দেখছেন, তেমন PDF", "PDF বোতাম চাপলে পেজগুলো ঠিক যেভাবে দেখছেন, সেভাবেই PDF হবে।")
)

@Composable
fun OnboardingScreen(onDone: () -> Unit) {
    var index by remember { mutableIntStateOf(0) }
    val last = index == SLIDES.lastIndex

    Column(
        Modifier
            .fillMaxSize()
            .background(Paper)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 28.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onDone) { Text("এড়িয়ে যান", color = Grey600) }
        }

        Spacer(Modifier.weight(1f))

        AnimatedContent(
            targetState = index,
            transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(140)) },
            label = "onboarding"
        ) { i ->
            val s = SLIDES[i]
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (s.badge.isEmpty()) {
                    Image(
                        painter = painterResource(R.drawable.satr_logo),
                        contentDescription = "Satr logo",
                        modifier = Modifier.size(132.dp)
                    )
                } else {
                    Box(
                        Modifier
                            .size(132.dp)
                            .clip(RoundedCornerShape(32.dp))
                            .background(Grey50)
                            .border(1.dp, Grey100, RoundedCornerShape(32.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(s.badge, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Ink)
                    }
                }
                Spacer(Modifier.height(36.dp))
                Text(s.title, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Ink, textAlign = TextAlign.Center)
                Spacer(Modifier.height(12.dp))
                Text(
                    s.body,
                    fontSize = 16.sp,
                    lineHeight = 24.sp,
                    color = Grey600,
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(Modifier.weight(1f))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SLIDES.indices.forEach { i ->
                Box(
                    Modifier
                        .size(if (i == index) 22.dp else 8.dp, 8.dp)
                        .clip(CircleShape)
                        .background(if (i == index) Ink else Grey300)
                )
            }
        }

        Spacer(Modifier.height(28.dp))

        Button(
            onClick = { if (last) onDone() else index++ },
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Ink, contentColor = Paper)
        ) {
            Text(if (last) "শুরু করুন" else "পরবর্তী", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}
