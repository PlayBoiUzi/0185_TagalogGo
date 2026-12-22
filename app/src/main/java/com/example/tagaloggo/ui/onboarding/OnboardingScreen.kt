package com.example.tagaloggo.ui.onboarding

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.tagaloggo.ui.components.DuoCard
import com.example.tagaloggo.ui.components.DuoPrimaryButton
import com.example.tagaloggo.ui.theme.DuoGold
import com.example.tagaloggo.ui.theme.DuoGreen
import com.example.tagaloggo.ui.theme.DuoGreenLip
import com.example.tagaloggo.ui.theme.DuoSkyBlue
import com.example.tagaloggo.ui.theme.DuoSkyBlueLip
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

private data class OnboardingSlide(
    val badgeEmoji: String,
    val title: String,
    val description: String,
    val sampleIndo: String,
    val sampleTagalog: String,
    val sampleNote: String,
    val icon: ImageVector,
    val accentColor: Color,
    val lipColor: Color
)

private val ONBOARDING_SLIDES = listOf(
    OnboardingSlide(
        badgeEmoji = "\uD83C\uDDEE\uD83C\uDDE9 \u2194 \uD83C\uDDF5\uD83C\uDDED",
        title = "Terjemahan AI Kontekstual",
        description = "Terjemahkan kalimat percakapan Indonesia \u2194 Tagalog secara otomatis saat mengetik dengan tingkat kesopanan 'po' & 'opo' yang alami.",
        sampleIndo = "Selamat pagi, apa kabar?",
        sampleTagalog = "Magandang umaga po, kumusta?",
        sampleNote = "Otomatis sopan & alami untuk percakapan sehari-hari",
        icon = Icons.Rounded.AutoAwesome,
        accentColor = DuoGreen,
        lipColor = DuoGreenLip
    ),
    OnboardingSlide(
        badgeEmoji = "\uD83D\uDCD7",
        title = "Phrasebook Luring & Darurat",
        description = "Akses 6 kategori ungkapan harian siap pakai termasuk kartu akses cepat Darurat kapan saja meskipun tanpa jaringan internet.",
        sampleIndo = "Berhenti di sini, Pak!",
        sampleTagalog = "Para po!",
        sampleNote = "72 frasa terverifikasi siap pakai tanpa sinyal",
        icon = Icons.AutoMirrored.Rounded.MenuBook,
        accentColor = DuoSkyBlue,
        lipColor = DuoSkyBlueLip
    ),
    OnboardingSlide(
        badgeEmoji = "\uD83D\uDD0A",
        title = "Pelafalan Suara Natural",
        description = "Latih pengucapan Tagalog dengan suara AI jernih berfitur simpan cache otomatis dan cadangan suara luring di perjalanan.",
        sampleIndo = "Terima kasih banyak!",
        sampleTagalog = "Maraming salamat po!",
        sampleNote = "Dukung kecepatan 0,75x • 1,0x • 1,25x",
        icon = Icons.Rounded.RecordVoiceOver,
        accentColor = DuoGold,
        lipColor = Color(0xFFD97C00)
    )
)

/**
 * Layar Onboarding 3 slide interaktif dengan efek parallax & transisi aksen
 * sesuai SRS System Feature 1 (REQ-01..03, BR-04).
 */
@Composable
fun OnboardingScreen(
    onFinishOnboarding: () -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { ONBOARDING_SLIDES.size })
    val scope = rememberCoroutineScope()
    val currentSlide = ONBOARDING_SLIDES[pagerState.currentPage]
    val isLastPage = pagerState.currentPage == ONBOARDING_SLIDES.lastIndex

    val progress by animateFloatAsState(
        targetValue = (pagerState.currentPage + 1).toFloat() / ONBOARDING_SLIDES.size.toFloat(),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "onboardingProgress"
    )
    val animatedAccent by animateColorAsState(
        targetValue = currentSlide.accentColor,
        animationSpec = tween(280),
        label = "onboardingAccent"
    )
    val animatedLip by animateColorAsState(
        targetValue = currentSlide.lipColor,
        animationSpec = tween(280),
        label = "onboardingLip"
    )

    val floatTransition = rememberInfiniteTransition(label = "onboardingFloat")
    val floatY by floatTransition.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "onboardingFloatY"
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Baris atas: Progress bar Duolingo-style + Tombol Lewati (REQ-02)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .weight(1f)
                        .height(10.dp)
                        .clip(RoundedCornerShape(50)),
                    color = animatedAccent,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
                Spacer(modifier = Modifier.width(12.dp))
                TextButton(
                    onClick = onFinishOnboarding,
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Text(
                        text = "Lewati",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Pager 3 Slide dengan animasi parallax & skala
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { page ->
                val slide = ONBOARDING_SLIDES[page]
                val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
                    .absoluteValue
                    .coerceIn(0f, 1f)
                val contentScale = 1f - (0.08f * pageOffset)
                val contentAlpha = 1f - (0.35f * pageOffset)

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp)
                        .graphicsLayer {
                            scaleX = contentScale
                            scaleY = contentScale
                            alpha = contentAlpha
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    // Hero Mascot / Ilustrasi Lingkaran berlapis mengambang
                    Box(
                        modifier = Modifier
                            .offset(y = floatY.dp)
                            .size(164.dp)
                            .clip(CircleShape)
                            .background(slide.accentColor.copy(alpha = 0.08f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(134.dp)
                                .clip(CircleShape)
                                .background(slide.accentColor.copy(alpha = 0.16f))
                                .border(3.dp, slide.accentColor.copy(alpha = 0.55f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = slide.badgeEmoji,
                                    style = MaterialTheme.typography.headlineMedium
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Icon(
                                    imageVector = slide.icon,
                                    contentDescription = slide.title,
                                    tint = slide.accentColor,
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(26.dp))

                    Text(
                        text = slide.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = slide.description,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    // Kartu pratinjau percakapan ala Duolingo speech bubble
                    DuoCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = slide.accentColor.copy(alpha = 0.55f)
                    ) {
                        Text(
                            text = "\uD83C\uDDEE\uD83C\uDDE9  ${slide.sampleIndo}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "\uD83C\uDDF5\uD83C\uDDED  ${slide.sampleTagalog}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = slide.accentColor
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = slide.sampleNote,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Indikator titik halaman animasi (REQ-02)
            Row(
                modifier = Modifier.padding(vertical = 18.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(ONBOARDING_SLIDES.size) { index ->
                    val selected = pagerState.currentPage == index
                    val width by animateDpAsState(
                        targetValue = if (selected) 30.dp else 10.dp,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "dotWidth"
                    )
                    val color by animateColorAsState(
                        targetValue = if (selected) animatedAccent else MaterialTheme.colorScheme.outline,
                        animationSpec = tween(220),
                        label = "dotColor"
                    )
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .height(10.dp)
                            .width(width)
                            .clip(RoundedCornerShape(50))
                            .background(color)
                    )
                }
            }

            // Tombol Lanjut / Mulai (REQ-02 & REQ-03)
            DuoPrimaryButton(
                text = if (isLastPage) "Mulai Belajar" else "Lanjut",
                onClick = {
                    if (isLastPage) {
                        onFinishOnboarding()
                    } else {
                        scope.launch {
                            pagerState.animateScrollToPage(pagerState.currentPage + 1)
                        }
                    }
                },
                containerColor = animatedAccent,
                lipColor = animatedLip,
                leadingIcon = if (isLastPage) Icons.Rounded.CheckCircle else Icons.AutoMirrored.Rounded.ArrowForward,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
