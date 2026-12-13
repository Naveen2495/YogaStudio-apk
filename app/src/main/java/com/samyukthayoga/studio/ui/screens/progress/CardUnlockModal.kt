package com.samyukthayoga.studio.ui.screens.progress

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.samyukthayoga.studio.ui.theme.BookTrialBorder
import com.samyukthayoga.studio.ui.theme.BookTrialCardSurface
import com.samyukthayoga.studio.ui.theme.BookTrialClay
import com.samyukthayoga.studio.ui.theme.BookTrialClayDark
import com.samyukthayoga.studio.ui.theme.BookTrialCream
import com.samyukthayoga.studio.ui.theme.BookTrialInk
import com.samyukthayoga.studio.ui.theme.BookTrialInkMuted
import com.samyukthayoga.studio.ui.theme.BookTrialInkSoft
import com.samyukthayoga.studio.ui.theme.CormorantGaramondFontFamily
import com.samyukthayoga.studio.ui.theme.PlayfairDisplayFontFamily
import com.samyukthayoga.studio.ui.theme.PortalEmerald
import com.samyukthayoga.studio.ui.theme.PortalForestDeep
import com.samyukthayoga.studio.ui.theme.PortalGold
import com.samyukthayoga.studio.ui.theme.PortalGoldDeep
import com.samyukthayoga.studio.ui.theme.PortalGoldLight
import com.samyukthayoga.studio.ui.theme.PortalGoldSoft

private fun poseSpiritualMeaning(poseId: String): String = when (poseId) {
    "mountain" -> "Steadfast presence, unshakeable equanimity in the heart"
    "tree" -> "Rooted deep into the earth, reaching upward for the infinite"
    "easy" -> "Effortless stillness, open chest, and tranquil breath"
    "child" -> "Sacred surrender and humble inward turning of the mind"
    "fold" -> "Releasing worldly tension, softening into the present flow"
    "downdog" -> "Whole-body rejuvenation, bridging earth and celestial sky"
    "cobra" -> "Awakening primal vitality with courageous heart expansion"
    "bridge" -> "Heart elevation, uniting conscious mind and prana"
    "shava" -> "Total conscious stillness, integrating the sacred practice"
    "warrior2" -> "Fierce unwavering focus, resolute purpose, peaceful spirit"
    "warrior1" -> "Grounded power and devoted aspiration to higher wisdom"
    "triangle" -> "Sacred triune alignment of physical form, breath, and spirit"
    "chair" -> "Igniting inner tapas, building enduring spiritual fortitude"
    "boat" -> "Core radiance and poise balanced on the edge of effort"
    "lowlunge" -> "Opening the hip gates, bowing deeply in reverence"
    "halfmoon" -> "Luminous equilibrium radiating outward like the full moon"
    "sideangle" -> "Continuous diagonal stream of revitalizing life-force"
    "warrior3" -> "Poised flight of faith, absolute balance between sky and earth"
    "dancer" -> "The cosmic dance of grace, balance, and creative flow"
    "sideplank" -> "Unyielding inner core strength, uplifting radiant consciousness"
    "camel" -> "Fearless vulnerability, offering the open heart to heaven"
    "lotus" -> "Unfolding pristine beauty from the mud of worldly existence"
    "crow" -> "Playful courage, floating weightlessly above all self-doubt"
    "wheel" -> "Boundless radiant vitality, backbending into joy"
    "headstand" -> "The king of asanas, viewing creation with enlightened perspective"
    "handstand" -> "Defying gravity through concentrated prana and mastery"
    "splits" -> "Hanuman's leap of selfless devotion and boundless love"
    else -> "Sacred embodiment of posture, focused breath, and inner peace"
}

@Composable
fun CardUnlockModal(
    card: WeeklyCardItem,
    theme: WeeklyThemeSpec,
    memberWeekNumber: Int = card.weekIndex + 1,
    onClaim: () -> Unit,
    onDismiss: () -> Unit
) {
    val rotation = remember { Animatable(0f) }
    val scale = remember { Animatable(0.92f) }
    var isFlipping by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        scale.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
        )
    }

    val isReady = card.state == WeeklyCardState.READY
    val isClaimed = card.state == WeeklyCardState.CLAIMED
    val isRevealed = isClaimed
    val palette = theme.palette

    fun triggerManualRevealAndClaim() {
        if (!isReady || isFlipping) return
        isFlipping = true
        scope.launch {
            rotation.animateTo(
                targetValue = 90f,
                animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)
            )
            onClaim()
            rotation.snapTo(-90f)
            rotation.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
            )
            isFlipping = false
        }
    }

    val modalBorderBrush = Brush.linearGradient(
        colors = listOf(
            Color(0xFFFFECB3),
            palette.primaryColor,
            Color(0xFFC5A367),
            Color(0xFFFFD54F)
        )
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = true)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xE6080E0A))
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(palette.glowColor.copy(alpha = 0.22f), Color.Transparent),
                            center = center,
                            radius = size.minDimension * 0.7f
                        ),
                        radius = size.minDimension * 0.7f,
                        center = center
                    )
                }
                .padding(24.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = BookTrialCardSurface,
                border = BorderStroke(1.5.dp, modalBorderBrush),
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = scale.value
                        scaleY = scale.value
                        rotationY = rotation.value
                        cameraDistance = 14f * density
                    }
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.padding(24.dp)
                ) {
                    // Header Bar: Rarity badge & Close button
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = card.rarity.borderStart.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, card.rarity.borderStart.copy(alpha = 0.5f))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = "✦",
                                    color = card.rarity.borderEnd,
                                    fontSize = 11.sp
                                )
                                Text(
                                    text = "${card.rarity.label.uppercase()} · GEM #${card.cardNumber}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = card.rarity.borderEnd,
                                    letterSpacing = 0.8.sp
                                )
                            }
                        }

                        Surface(
                            onClick = onDismiss,
                            shape = CircleShape,
                            color = BookTrialInk.copy(alpha = 0.07f),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close modal",
                                    tint = BookTrialInk,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    // Card Showcase Artwork
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(220.dp, 196.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(
                                    Brush.radialGradient(
                                        colors = when {
                                            isRevealed -> listOf(palette.surfaceColor, palette.glowColor.copy(alpha = 0.55f))
                                            isReady -> listOf(Color(0xFF3A2E1E), Color(0xFF1A1510))
                                            else -> listOf(Color(0xFF2B2520), Color(0xFF141210))
                                        },
                                        center = Offset(110.dp.value, 98.dp.value),
                                        radius = 140.dp.value
                                    ),
                                    RoundedCornerShape(22.dp)
                                )
                                .border(
                                    if (isReady) 1.8.dp else 1.2.dp,
                                    when {
                                        isRevealed -> palette.primaryColor.copy(alpha = 0.55f)
                                        isReady -> PortalGold
                                        else -> Color(0xFF4A4035)
                                    },
                                    RoundedCornerShape(22.dp)
                                )
                                .then(
                                    if (isReady) {
                                        Modifier.clickable { triggerManualRevealAndClaim() }
                                    } else {
                                        Modifier
                                    }
                                )
                                .padding(14.dp)
                        ) {
                            if (isRevealed) {
                                YogaPoseMedallionCanvas(
                                    poseId = card.poseId,
                                    palette = palette,
                                    rarity = card.rarity,
                                    flip = card.flip,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                MysteryPoseCanvas(
                                    palette = palette,
                                    rarity = card.rarity,
                                    locked = !isReady,
                                    isBig = true,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }

                    // Posture Names & Sanskrit
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = when {
                                isRevealed -> card.englishName
                                isReady -> "Ready to Reveal"
                                else -> "Mystery Yoga Pose"
                            },
                            fontFamily = CormorantGaramondFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 28.sp,
                            color = BookTrialInk,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = when {
                                isRevealed -> card.sanskritName
                                isReady -> "Tap the card to unveil & collect"
                                else -> "Unrevealed Archival Posture"
                            },
                            fontFamily = PlayfairDisplayFontFamily,
                            fontStyle = FontStyle.Italic,
                            fontWeight = FontWeight.Medium,
                            fontSize = 17.sp,
                            color = if (isReady) PortalGoldDeep else palette.secondaryColor,
                            textAlign = TextAlign.Center
                        )
                    }

                    // Spiritual Meaning or Guidance
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.65f),
                        border = BorderStroke(0.8.dp, BookTrialBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = when {
                                isRevealed -> poseSpiritualMeaning(card.poseId)
                                isReady -> "Tap the Namaste emblem or button below to reveal this posture and collect +${card.rarity.xp} XP."
                                else -> "Attend ${card.remaining} more class${if (card.remaining == 1) "" else "es"} this week to unlock this posture."
                            },
                            fontFamily = CormorantGaramondFontFamily,
                            fontStyle = FontStyle.Italic,
                            fontSize = 15.sp,
                            color = BookTrialInkSoft,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }

                    // Theme Pill Metadata
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Week $memberWeekNumber · ${theme.name}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = BookTrialInkMuted
                        )
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    // Claim / Collected / Locked Action Button
                    when {
                        isClaimed -> {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = PortalEmerald.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, PortalEmerald.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(14.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = PortalEmerald,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Collected in Archival Sanctuary",
                                        fontWeight = FontWeight.Bold,
                                        color = PortalEmerald,
                                        fontSize = 15.sp
                                    )
                                }
                            }
                        }

                        isReady -> {
                            Button(
                                onClick = { triggerManualRevealAndClaim() },
                                enabled = !isFlipping,
                                colors = ButtonDefaults.buttonColors(containerColor = PortalGold),
                                shape = RoundedCornerShape(14.dp),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = PortalForestDeep
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Reveal & Collect (+${card.rarity.xp} XP)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = PortalForestDeep
                                )
                            }
                        }

                        else -> {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = BookTrialInk.copy(alpha = 0.05f),
                                border = BorderStroke(1.dp, BookTrialBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(14.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = null,
                                        tint = BookTrialInkMuted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Locked · ${card.remaining} more class${if (card.remaining == 1) "" else "es"} needed",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = BookTrialInkSoft
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

