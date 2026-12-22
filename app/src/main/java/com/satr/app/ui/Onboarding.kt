package com.satr.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.satr.app.ui.components.SatrLogo
import com.satr.app.ui.components.pressScale
import com.satr.app.ui.theme.*

private data class Slide(
    val badge: String,
    val tag: String,
    val title: String,
    val body: String
)

private val SLIDES = listOf(
    Slide(
        badge = "",
        tag = "স্বাগতম",
        title = "লেখা, যেভাবে চান",
        body = "বাংলা, English আর العربية—তিন ভাষাতেই লিখুন। সাতর আপনার লেখাকে কাগজের পাতায় সাজিয়ে রাখবে।"
    ),
    Slide(
        badge = "A4",
        tag = "পেজ",
        title = "নিজে থেকেই পেজে সাজে",
        body = "লেখা বাড়লে নতুন পেজ তৈরি হয়। পেজ নম্বর, মার্জিন আর A4, A5, Letter—সব ঠিক থাকে।"
    ),
    Slide(
        badge = "Aa",
        tag = "ফরম্যাট",
        title = "শব্দকে দিন আপনার ছন্দ",
        body = "Bold, Italic, Underline, হাইলাইট, উপরে-নিচে লেখা—সব এক ছোঁয়ায়। লেখার আকার আর ফন্টও বদলান।"
    ),
    Slide(
        badge = "✒",
        tag = "ফন্ট",
        title = "আপনার পছন্দের ফন্ট",
        body = "নিজের TTF বা OTF ফন্ট যোগ করুন। সাতর সেটি লেখা ও PDF—দুটোতেই ব্যবহার করবে।"
    ),
    Slide(
        badge = "PDF",
        tag = "এক্সপোর্ট",
        title = "যেমন দেখছেন, তেমনই PDF",
        body = "যেকোনো পেজ থেকে ঝকঝকে PDF বানিয়ে সেভ করুন। লেখা থাকবে নির্বাচনযোগ্য, মুদ্রণের জন্য প্রস্তুত।"
    )
)

@Composable
fun OnboardingScreen(onDone: () -> Unit) {
    var index by rememberSaveable { mutableIntStateOf(0) }
    val last = index == SLIDES.lastIndex

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Paper, Color(0xFFF8F2E9))))
    ) {
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .offset(x = 96.dp, y = 12.dp)
                .size(280.dp)
                .background(
                    Brush.radialGradient(listOf(AccentSoft.copy(alpha = 0.85f), Color.Transparent)),
                    CircleShape
                )
        )
        Box(
            Modifier
                .align(Alignment.BottomStart)
                .offset(x = -110.dp, y = 70.dp)
                .size(280.dp)
                .background(
                    Brush.radialGradient(listOf(Grey100, Color.Transparent)),
                    CircleShape
                )
        )

        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(top = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SatrLogo(Modifier.size(34.dp))
                Spacer(Modifier.width(9.dp))
                Text("সাতর", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Ink)
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onDone) {
                    Text("এড়িয়ে যান", color = Grey600, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                }
            }

            AnimatedContent(
                targetState = index,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center,
                transitionSpec = {
                    val dir = if (targetState > initialState) 1 else -1
                    (slideInHorizontally(tween(380, easing = FastOutSlowInEasing)) { it / 4 * dir } +
                        fadeIn(tween(280, delayMillis = 30))) togetherWith
                        (slideOutHorizontally(tween(260, easing = FastOutSlowInEasing)) { -it / 5 * dir } +
                            fadeOut(tween(150)))
                },
                label = "onboarding-slide"
            ) { i ->
                SlidePage(SLIDES[i], i)
            }

            Row(
                Modifier.fillMaxWidth().padding(vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    SLIDES.indices.forEach { i ->
                        val width by animateDpAsState(
                            targetValue = if (i == index) 26.dp else 8.dp,
                            animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
                            label = "dot-$i"
                        )
                        Box(
                            Modifier
                                .size(width, 8.dp)
                                .clip(CircleShape)
                                .background(if (i == index) Accent else Grey300.copy(alpha = 0.65f))
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                Text(
                    "${(index + 1).toBnDigits()} / ${SLIDES.size.toBnDigits()}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Grey600,
                    letterSpacing = 0.5.sp
                )
            }

            Row(
                Modifier.fillMaxWidth().padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnimatedVisibility(
                    visible = index > 0,
                    enter = fadeIn(tween(180)),
                    exit = fadeOut(tween(120))
                ) {
                    val backInteraction = remember { MutableInteractionSource() }
                    Box(
                        Modifier
                            .size(56.dp)
                            .pressScale(backInteraction)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Surface)
                            .border(1.dp, Line, RoundedCornerShape(18.dp))
                            .clickable(
                                interactionSource = backInteraction,
                                indication = null
                            ) {
                                if (index > 0) index--
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "আগের ধাপ", tint = Ink, modifier = Modifier.size(21.dp))
                    }
                }

                val primaryInteraction = remember { MutableInteractionSource() }
                Surface(
                    onClick = {
                        if (last) onDone() else index++
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .pressScale(primaryInteraction, pressedScale = 0.975f),
                    shape = RoundedCornerShape(18.dp),
                    color = Ink,
                    contentColor = Paper,
                    shadowElevation = 10.dp,
                    interactionSource = primaryInteraction
                ) {
                    Row(
                        Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            if (last) "লেখা শুরু করুন" else "পরবর্তী",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SlidePage(slide: Slide, index: Int) {
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier.size(width = 270.dp, height = 214.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier
                    .size(width = 176.dp, height = 202.dp)
                    .offset(x = 26.dp, y = 4.dp)
                    .rotate(8f)
                    .clip(RoundedCornerShape(24.dp))
                    .background(AccentSoft)
            )
            Box(
                Modifier
                    .size(width = 176.dp, height = 202.dp)
                    .offset(x = -24.dp, y = 6.dp)
                    .rotate(-7f)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Grey100)
            )
            Surface(
                modifier = Modifier
                    .size(width = 186.dp, height = 206.dp)
                    .rotate(if (index % 2 == 0) -2f else 2f)
                    .shadow(10.dp, RoundedCornerShape(26.dp), clip = false, ambientColor = Ink.copy(alpha = 0.12f), spotColor = Ink.copy(alpha = 0.16f)),
                shape = RoundedCornerShape(26.dp),
                color = Surface,
                border = BorderStroke(1.dp, LineSoft)
            ) {
                Column(Modifier.fillMaxSize().padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = RoundedCornerShape(50), color = AccentSoft) {
                            Text(
                                slide.tag,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = AccentDeep,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        Box(
                            Modifier.size(6.dp).clip(CircleShape).background(Accent)
                        )
                    }
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        if (slide.badge.isEmpty()) {
                            SatrLogo(Modifier.size(98.dp))
                        } else {
                            Text(
                                slide.badge,
                                fontSize = if (slide.badge.length > 2) 38.sp else 54.sp,
                                lineHeight = 58.sp,
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                                color = Ink,
                                letterSpacing = (-1).sp
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        LineBar(0.88f)
                        LineBar(0.62f)
                    }
                }
            }
        }

        Spacer(Modifier.height(22.dp))
        Text(
            slide.title,
            fontSize = 29.sp,
            lineHeight = 35.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.5).sp,
            color = Ink,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(12.dp))
        Text(
            slide.body,
            fontSize = 15.sp,
            lineHeight = 24.sp,
            color = Grey600,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
    }
}

@Composable
private fun LineBar(fraction: Float) {
    Box(
        Modifier
            .fillMaxWidth(fraction)
            .height(6.dp)
            .clip(RoundedCornerShape(50))
            .background(Grey100)
    )
}
