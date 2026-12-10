package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.sin

private data class StorySlide(
    val title: String,
    val narration: String
)

private val storySlides = listOf(
    StorySlide(
        title = "Babak 1: Desa yang Damai",
        narration = "Pada suatu hari, ada sebuah desa yang hidup damai... hingga perang besar pecah menimpa mereka."
    ),
    StorySlide(
        title = "Babak 2: Patung Hancur",
        narration = "Mereka bertarung sekuat tenaga, tetapi patung pelindung desa hancur. Mereka pun kalah."
    ),
    StorySlide(
        title = "Babak 3: Giliranmu Memimpin!",
        narration = "Kamu juga bagian dari peperangan tersebut! Setiap level punya rintangan lebih susah—hancurkan patung musuh untuk menang!"
    )
)

@Composable
fun StoryScreen(
    onFinished: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    var slideIndex by remember { mutableIntStateOf(0) }
    var animTick by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(slideIndex) {
        val stepDelay = 50L
        var elapsed = 0L
        while (elapsed < 4500L) {
            delay(stepDelay)
            elapsed += stepDelay
            animTick += 0.05f
        }
        if (slideIndex < storySlides.lastIndex) {
            slideIndex++
        }
    }

    val slide = storySlides[slideIndex]

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 860.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "LEVEL 1 • VIDEO CERITA",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                OutlinedButton(
                    onClick = onFinished,
                    modifier = Modifier.testTag("story_skip_button")
                ) {
                    Icon(Icons.Default.FastForward, contentDescription = null)
                    Spacer(Modifier.padding(horizontal = 4.dp))
                    Text("Lewati ke Level 2")
                }
            }

            // Animated Story Cutscene Canvas
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 12.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val groundY = h * 0.76f
                    val skyColors = when (slideIndex) {
                        0 -> listOf(Color(0xFF1D2436), Color(0xFF5D4037))
                        1 -> listOf(Color(0xFF2E0B0B), Color(0xFF8E2424))
                        else -> listOf(Color(0xFF1A140B), Color(0xFF8C5A12))
                    }
                    drawRect(Brush.verticalGradient(skyColors), size = Size(w, groundY))
                    drawRect(Color(0xFF281D15), topLeft = Offset(0f, groundY), size = Size(w, h - groundY))

                    // Village Statue (crumbles in scene 2!)
                    val statueX = w * 0.25f
                    val crumbleOffset = if (slideIndex == 1) (animTick * 18f).coerceAtMost(45f) else 0f
                    drawRect(
                        color = if (slideIndex == 1) Color(0xFF8D6E63) else Color(0xFFF5B731),
                        topLeft = Offset(statueX - 18f, groundY - 90f + crumbleOffset),
                        size = Size(36f, (90f - crumbleOffset).coerceAtLeast(18f))
                    )
                    if (slideIndex != 1) {
                        drawCircle(Color(0xFFF5B731), radius = 16f, center = Offset(statueX, groundY - 104f))
                    }

                    // Animated marching stick warriors
                    for (i in 0..4) {
                        val x = w * (0.45f + i * 0.09f) + sin((animTick * 3f + i).toDouble()).toFloat() * 14f
                        val c = if (slideIndex == 2) Color(0xFFF5B731) else Color(0xFFE53935)
                        val walk = sin((animTick * 8f + i).toDouble()).toFloat() * 8f
                        drawLine(c, Offset(x, groundY - 18f), Offset(x - 6f + walk, groundY), strokeWidth = 5f, cap = StrokeCap.Round)
                        drawLine(c, Offset(x, groundY - 18f), Offset(x + 6f - walk, groundY), strokeWidth = 5f, cap = StrokeCap.Round)
                        drawLine(c, Offset(x, groundY - 18f), Offset(x, groundY - 40f), strokeWidth = 5f, cap = StrokeCap.Round)
                        drawCircle(c, radius = 8f, center = Offset(x, groundY - 48f))
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    LinearProgressIndicator(
                        progress = { (slideIndex + 1) / storySlides.size.toFloat() },
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = slide.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = slide.narration,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = {
                            if (slideIndex < storySlides.lastIndex) {
                                slideIndex++
                            } else {
                                onFinished()
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("story_next_button")
                    ) {
                        Text(
                            if (slideIndex < storySlides.lastIndex) "Lanjut Adegan"
                            else "Mulai Level 2 (Tutorial)"
                        )
                        Spacer(Modifier.padding(horizontal = 4.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                    }
                }
            }
        }
    }
}
