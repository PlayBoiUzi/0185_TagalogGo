package com.example.tagaloggo.ui.onboarding

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.tagaloggo.ui.components.DuoCard
import com.example.tagaloggo.ui.components.DuoPrimaryButton
import com.example.tagaloggo.ui.theme.DuoGold
import com.example.tagaloggo.ui.theme.DuoGreen
import com.example.tagaloggo.ui.theme.DuoSkyBlue
import kotlinx.coroutines.launch

private data class OnboardingSlide(
    val badgeEmoji: String,
    val title: String,
    val description: String,
    val sampleIndo: String,
    val sampleTagalog: String,
    val icon: ImageVector,
    val accentColor: Color
)

private val ONBOARDING_SLIDES = listOf(
    OnboardingSlide(
        badgeEmoji = "\uD83C\uDDEE\uD83C\uDDE9 \u2194 \uD83C\uDDF5\uD83C\uDDED",
        title = "Terjemahan AI Kontekstual",
        description = "Terjemahkan kalimat percakapan Indonesia \u2194 Tagalog secara otomatis saat mengetik dengan tingkat kesopanan 'po' & 'opo' yang alami.",
        sampleIndo = "Selamat pagi, apa kabar?",
        sampleTagalog = "Magandang umaga po, kumusta?",
        icon = Icons.Rounded.AutoAwesome,
        accentColor = DuoGreen
    ),
    OnboardingSlide(
        badgeEmoji = "\uD83D\uDCD7",
        title = "Phrasebook Luring & Darurat",
        description = "Akses 6 kategori ungkapan harian siap pakai termasuk kartu akses cepat Darurat kapan saja meskipun tanpa jaringan internet.",
        sampleIndo = "Berhenti di sini, Pak!",
        sampleTagalog = "Para po!",
        icon = Icons.AutoMirrored.Rounded.MenuBook,
        accentColor = DuoSkyBlue
    ),
    OnboardingSlide(
        badgeEmoji = "\uD83D\uDD0A",
        title = "Pelafalan Suara Natural",
        description = "Latih pengucapan Tagalog dengan suara AI jernih berfitur simpan cache otomatis dan cadangan suara luring di perjalanan.",
        sampleIndo = "Terima kasih banyak!",
        sampleTagalog = "Maraming salamat po!",
        icon = Icons.Rounded.RecordVoiceOver,
        accentColor = DuoGold
    )
)

/**
 * Layar Onboarding 3 slide interaktif sesuai SRS System Feature 1 (REQ-01..03, BR-04).
 */
@Composable
fun OnboardingScreen(
    onFinishOnboarding: () -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { ONBOARDING_SLIDES.size })
    val scope = rememberCoroutineScope()
    val isLastPage = pagerState.currentPage == ONBOARDING_SLIDES.lastIndex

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
            // Baris atas: Tombol Lewati (REQ-02)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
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

            // Pager 3 Slide
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { page ->
                val slide = ONBOARDING_SLIDES[page]
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    // Hero Mascot / Ilustrasi Lingkaran Duolingo-style
                    Box(
                        modifier = Modifier
                            .size(136.dp)
                            .clip(CircleShape)
                            .background(slide.accentColor.copy(alpha = 0.14f))
                            .border(3.dp, slide.accentColor.copy(alpha = 0.45f), CircleShape),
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

                    Spacer(modifier = Modifier.height(28.dp))

                    Text(
                        text = slide.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(12.dp))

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
                        borderColor = slide.accentColor.copy(alpha = 0.5f)
                    ) {
                        Text(
                            text = "\uD83C\uDDEE\uD83C\uDDE9  ${slide.sampleIndo}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "\uD83C\uDDF5\uD83C\uDDED  ${slide.sampleTagalog}",
                            style = MaterialTheme.typography.titleMedium,
                            color = slide.accentColor
                        )
                    }
                }
            }

            // Indikator titik halaman (REQ-02)
            Row(
                modifier = Modifier.padding(vertical = 20.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(ONBOARDING_SLIDES.size) { index ->
                    val selected = pagerState.currentPage == index
                    val width by animateDpAsState(
                        targetValue = if (selected) 28.dp else 10.dp,
                        label = "dotWidth"
                    )
                    val color by animateColorAsState(
                        targetValue = if (selected) DuoGreen else MaterialTheme.colorScheme.outline,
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
                text = if (isLastPage) "Mulai" else "Lanjut",
                onClick = {
                    if (isLastPage) {
                        onFinishOnboarding()
                    } else {
                        scope.launch {
                            pagerState.animateScrollToPage(pagerState.currentPage + 1)
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
