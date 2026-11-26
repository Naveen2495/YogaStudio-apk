package com.samyukthayoga.studio.ui.screens.memberportal

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.samyukthayoga.studio.R
import com.samyukthayoga.studio.data.model.MemberEntity
import com.samyukthayoga.studio.data.repository.StudioRepository
import com.samyukthayoga.studio.ui.theme.BookTrialBadgeBg
import com.samyukthayoga.studio.ui.theme.BookTrialBorder
import com.samyukthayoga.studio.ui.theme.BookTrialCardSurface
import com.samyukthayoga.studio.ui.theme.BookTrialClay
import com.samyukthayoga.studio.ui.theme.BookTrialClayDark
import com.samyukthayoga.studio.ui.theme.BookTrialClaySoft
import com.samyukthayoga.studio.ui.theme.BookTrialError
import com.samyukthayoga.studio.ui.theme.BookTrialHeroGlow
import com.samyukthayoga.studio.ui.theme.BookTrialInk
import com.samyukthayoga.studio.ui.theme.BookTrialInkMuted
import com.samyukthayoga.studio.ui.theme.BookTrialInkSoft
import com.samyukthayoga.studio.ui.theme.BookTrialInputSurface
import com.samyukthayoga.studio.ui.theme.BookTrialOlive
import com.samyukthayoga.studio.ui.theme.BookTrialOliveSoft
import com.samyukthayoga.studio.ui.theme.BookTrialOnClay
import com.samyukthayoga.studio.ui.theme.PlayfairDisplayFontFamily
import com.samyukthayoga.studio.ui.theme.SageDeep
import com.samyukthayoga.studio.ui.theme.StatusActive
import com.samyukthayoga.studio.ui.theme.StatusDangerBg
import com.samyukthayoga.studio.ui.theme.StatusWarning
import com.samyukthayoga.studio.ui.theme.StatusWarningBg

@Composable
fun PortalHeroProfileCard(
    member: MemberEntity,
    statusLabel: String,
    daysUntilExpiry: Int?,
    totalClasses: Int,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (statusDot, statusBg, statusFg) = when (statusLabel) {
        "Active" -> Triple(StatusActive, BookTrialOliveSoft, SageDeep)
        "Expiring Soon" -> Triple(StatusWarning, StatusWarningBg, StatusWarning)
        "Expired" -> Triple(BookTrialError, StatusDangerBg, BookTrialError)
        else -> Triple(BookTrialInkMuted, BookTrialBadgeBg, BookTrialInkSoft)
    }

    val joinedDisplay = StudioRepository.formatDisplayDate(member.startDate).ifBlank { "Recorded" }
    val validUntilDisplay = StudioRepository.formatDisplayDate(member.expires).ifBlank { "Ongoing" }
    val memberIdDisplay = member.id.trim()
        .ifBlank { "SY-${member.mobile.takeLast(4).ifBlank { "001" }}" }
        .uppercase()
    val planDisplay = member.plan.ifBlank { "Studio Membership" }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = BookTrialCardSurface,
        shadowElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, BookTrialBorder, RoundedCornerShape(24.dp))
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_portal_sanctuary_banner),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .alpha(0.32f)
            )

            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                BookTrialHeroGlow.copy(alpha = 0.72f),
                                BookTrialCardSurface.copy(alpha = 0.94f),
                                BookTrialCardSurface
                            )
                        )
                    )
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(BookTrialBadgeBg)
                            .border(1.dp, BookTrialBorder, RoundedCornerShape(999.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_studio_logo),
                            contentDescription = "Samyuktha Yoga Logo",
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                        )
                        Text(
                            text = "SAMYUKTHA SANCTUARY",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.9.sp,
                            color = BookTrialClayDark
                        )
                    }

                    Surface(
                        onClick = onLogout,
                        shape = RoundedCornerShape(999.dp),
                        color = BookTrialInputSurface.copy(alpha = 0.95f),
                        modifier = Modifier
                            .height(48.dp)
                            .border(1.dp, BookTrialBorder, RoundedCornerShape(999.dp))
                            .testTag("member_portal_logout_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                contentDescription = "Log out",
                                tint = BookTrialInkSoft,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Log Out",
                                style = MaterialTheme.typography.labelMedium,
                                color = BookTrialInk
                            )
                        }
                    }
                }

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val isWide = maxWidth >= 500.dp

                    if (isWide) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(22.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            ProminentMemberPortrait(
                                name = member.name,
                                photoUri = member.photoUri,
                                size = 126.dp
                            )

                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                ProfileIdentityHeader(
                                    name = member.name,
                                    planDisplay = planDisplay,
                                    statusLabel = statusLabel,
                                    statusDot = statusDot,
                                    statusBg = statusBg,
                                    statusFg = statusFg,
                                    centered = false
                                )
                                MembershipMetadataGrid(
                                    memberIdDisplay = memberIdDisplay,
                                    joinedDisplay = joinedDisplay,
                                    validUntilDisplay = validUntilDisplay,
                                    preferredSlot = member.preferredSlot.ifBlank { "$totalClasses Practices" }
                                )
                            }
                        }
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            ProminentMemberPortrait(
                                name = member.name,
                                photoUri = member.photoUri,
                                size = 116.dp
                            )
                            ProfileIdentityHeader(
                                name = member.name,
                                planDisplay = planDisplay,
                                statusLabel = statusLabel,
                                statusDot = statusDot,
                                statusBg = statusBg,
                                statusFg = statusFg,
                                centered = true
                            )
                            MembershipMetadataGrid(
                                memberIdDisplay = memberIdDisplay,
                                joinedDisplay = joinedDisplay,
                                validUntilDisplay = validUntilDisplay,
                                preferredSlot = member.preferredSlot.ifBlank { "$totalClasses Practices" }
                            )
                        }
                    }
                }

                if (daysUntilExpiry != null) {
                    val progress = (daysUntilExpiry / 30f).coerceIn(0f, 1f)
                    val validityHeadline = when {
                        daysUntilExpiry < 0 -> "Membership expired ${-daysUntilExpiry} day(s) ago"
                        daysUntilExpiry == 0 -> "Membership renews today"
                        else -> "$daysUntilExpiry days remaining in current cycle"
                    }
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(BookTrialInputSurface)
                            .border(1.dp, BookTrialBorder, RoundedCornerShape(14.dp))
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = validityHeadline,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (daysUntilExpiry <= 7) StatusWarning else BookTrialInk
                            )
                            Text(
                                text = validUntilDisplay,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = BookTrialInkMuted
                            )
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            color = if (daysUntilExpiry <= 7) StatusWarning else BookTrialClay,
                            trackColor = BookTrialBadgeBg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProminentMemberPortrait(
    name: String,
    photoUri: String,
    size: Dp
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size + 16.dp)
            .shadow(10.dp, CircleShape, clip = false, ambientColor = BookTrialClay, spotColor = BookTrialClayDark)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(BookTrialClaySoft, BookTrialClay, BookTrialClayDark)
                )
            )
            .padding(4.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(BookTrialCardSurface)
                .padding(3.dp)
        ) {
            if (photoUri.isNotBlank()) {
                AsyncImage(
                    model = photoUri,
                    contentDescription = "$name profile photograph",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                )
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(BookTrialClay, BookTrialClayDark)
                            )
                        )
                ) {
                    val initials = name.trim()
                        .split(Regex("\\s+"))
                        .filter { it.isNotBlank() }
                        .take(2)
                        .joinToString("") { it.first().uppercase() }
                        .ifBlank { "Y" }
                    Text(
                        text = initials,
                        fontFamily = PlayfairDisplayFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 36.sp,
                        color = BookTrialOnClay
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileIdentityHeader(
    name: String,
    planDisplay: String,
    statusLabel: String,
    statusDot: Color,
    statusBg: Color,
    statusFg: Color,
    centered: Boolean
) {
    Column(
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "Namaste, welcome back",
            style = MaterialTheme.typography.bodySmall,
            color = BookTrialClayDark,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = name.ifBlank { "Valued Yogi" },
            fontFamily = PlayfairDisplayFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 29.sp,
            lineHeight = 35.sp,
            letterSpacing = 0.15.sp,
            color = BookTrialInk,
            textAlign = if (centered) TextAlign.Center else TextAlign.Start
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(statusBg)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(statusDot)
                )
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = statusFg
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(BookTrialClaySoft)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Verified,
                    contentDescription = null,
                    tint = BookTrialClay,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = planDisplay,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = BookTrialInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun MembershipMetadataGrid(
    memberIdDisplay: String,
    joinedDisplay: String,
    validUntilDisplay: String,
    preferredSlot: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            MetadataCell(
                icon = Icons.Default.Badge,
                label = "Membership ID",
                value = memberIdDisplay,
                modifier = Modifier.weight(1f)
            )
            MetadataCell(
                icon = Icons.Default.CalendarMonth,
                label = "Joined Date",
                value = joinedDisplay,
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            MetadataCell(
                icon = Icons.Default.EventAvailable,
                label = "Valid Until",
                value = validUntilDisplay,
                modifier = Modifier.weight(1f)
            )
            MetadataCell(
                icon = Icons.Default.Schedule,
                label = "Preferred Rhythm",
                value = preferredSlot,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun MetadataCell(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(BookTrialInputSurface.copy(alpha = 0.85f))
            .border(1.dp, BookTrialBorder, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 9.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(BookTrialCardSurface)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = BookTrialClay,
                modifier = Modifier.size(15.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = BookTrialInkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = BookTrialInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
