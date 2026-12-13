package com.samyukthayoga.studio.ui.screens.memberportal

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.util.Log
import coil.compose.AsyncImage
import com.samyukthayoga.studio.R
import com.samyukthayoga.studio.data.model.MemberEntity
import com.samyukthayoga.studio.data.model.ResolvedMembershipPackageSummary
import com.samyukthayoga.studio.data.repository.StudioRepository
import com.samyukthayoga.studio.data.util.MemberPhotoUtils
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

private val HeroCardShape = RoundedCornerShape(24.dp)
private val HeroCardBorder = BorderStroke(1.dp, BookTrialBorder)
private val HeroPillShape = RoundedCornerShape(999.dp)
private val HeroCycleBoxShape = RoundedCornerShape(14.dp)
private val HeroMetaCellShape = RoundedCornerShape(12.dp)
private val HeroLogoutBg = BookTrialInputSurface.copy(alpha = 0.95f)
private val HeroMetaBg = BookTrialInputSurface.copy(alpha = 0.85f)
private val HeroOverlayBrush = Brush.verticalGradient(
    colors = listOf(
        BookTrialHeroGlow.copy(alpha = 0.72f),
        BookTrialCardSurface.copy(alpha = 0.94f),
        BookTrialCardSurface
    )
)
private val PortraitRingBrush = Brush.linearGradient(
    colors = listOf(BookTrialClaySoft, BookTrialClay, BookTrialClayDark)
)
private val PortraitFallbackBrush = Brush.radialGradient(
    colors = listOf(BookTrialClay, BookTrialClayDark)
)
private val WhitespaceSplitRegex = Regex("\\s+")

@Composable
fun PortalHeroProfileCard(
    member: MemberEntity,
    packageSummary: ResolvedMembershipPackageSummary,
    statusLabel: String,
    daysUntilExpiry: Int?,
    totalClasses: Int,
    branchDisplay: String = "",
    isWide: Boolean = false,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (statusDot, statusBg, statusFg) = when (statusLabel) {
        "Active" -> Triple(StatusActive, BookTrialOliveSoft, SageDeep)
        "Expiring Soon" -> Triple(StatusWarning, StatusWarningBg, StatusWarning)
        "Expired" -> Triple(BookTrialError, StatusDangerBg, BookTrialError)
        else -> Triple(BookTrialInkMuted, BookTrialBadgeBg, BookTrialInkSoft)
    }

    val feesPaidDisplay = packageSummary.feesPaidDisplay
    val feesPaidDateDisplay = packageSummary.feesPaidDateDisplay
    val startDateDisplay = packageSummary.startDateDisplay
    val validUntilDisplay = packageSummary.endDateDisplay
    val planDisplay = packageSummary.packageName.ifBlank {
        member.plan.ifBlank { "Studio Membership" }
    }

    Surface(
        shape = HeroCardShape,
        color = BookTrialCardSurface,
        shadowElevation = 0.dp,
        border = HeroCardBorder,
        modifier = modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_portal_sanctuary_banner),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.32f,
                modifier = Modifier.matchParentSize()
            )

            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(HeroOverlayBrush)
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
                            .background(BookTrialBadgeBg, HeroPillShape)
                            .border(1.dp, BookTrialBorder, HeroPillShape)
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
                            text = "SAMYUKTHA YOGA",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.9.sp,
                            color = BookTrialClayDark
                        )
                    }

                    Surface(
                        onClick = onLogout,
                        shape = HeroPillShape,
                        color = HeroLogoutBg,
                        border = HeroCardBorder,
                        modifier = Modifier
                            .height(48.dp)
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

                if (isWide) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(22.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val photoVersion = remember(member.updatedAt) {
                            member.updatedAt?.let { "${it.seconds}_${it.nanoseconds}" }.orEmpty()
                        }
                        ProminentMemberPortrait(
                            name = member.name,
                            photoUri = member.photoUri,
                            photoVersion = photoVersion,
                            size = 126.dp
                        )

                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            ProfileIdentityHeader(
                                name = member.name,
                                planDisplay = planDisplay,
                                branchDisplay = branchDisplay,
                                statusLabel = statusLabel,
                                statusDot = statusDot,
                                statusBg = statusBg,
                                statusFg = statusFg,
                                centered = false
                            )
                            MembershipMetadataGrid(
                                feesPaidDisplay = feesPaidDisplay,
                                feesPaidDateDisplay = feesPaidDateDisplay,
                                startDateDisplay = startDateDisplay,
                                validUntilDisplay = validUntilDisplay
                            )
                            PaymentSyncDetailStrip(
                                statusLabel = packageSummary.paymentStatusLabel,
                                detailsDisplay = packageSummary.paymentDetailsDisplay,
                                isPackageFallback = packageSummary.isFromPackageRateFallback
                            )
                        }
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val photoVersion = remember(member.updatedAt) {
                            member.updatedAt?.let { "${it.seconds}_${it.nanoseconds}" }.orEmpty()
                        }
                        ProminentMemberPortrait(
                            name = member.name,
                            photoUri = member.photoUri,
                            photoVersion = photoVersion,
                            size = 116.dp
                        )
                        ProfileIdentityHeader(
                            name = member.name,
                            planDisplay = planDisplay,
                            branchDisplay = branchDisplay,
                            statusLabel = statusLabel,
                            statusDot = statusDot,
                            statusBg = statusBg,
                            statusFg = statusFg,
                            centered = true
                        )
                        MembershipMetadataGrid(
                            feesPaidDisplay = feesPaidDisplay,
                            feesPaidDateDisplay = feesPaidDateDisplay,
                            startDateDisplay = startDateDisplay,
                            validUntilDisplay = validUntilDisplay
                        )
                        PaymentSyncDetailStrip(
                            statusLabel = packageSummary.paymentStatusLabel,
                            detailsDisplay = packageSummary.paymentDetailsDisplay,
                            isPackageFallback = packageSummary.isFromPackageRateFallback
                        )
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
                            .background(BookTrialInputSurface, HeroCycleBoxShape)
                            .border(1.dp, BookTrialBorder, HeroCycleBoxShape)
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
                                .clip(HeroPillShape)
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
    photoVersion: String,
    size: Dp
) {
    val context = LocalContext.current
    val imageRequest = remember(context, photoUri, photoVersion) {
        MemberPhotoUtils.buildPhotoImageRequest(
            context = context,
            rawPhotoUri = photoUri,
            versionKey = photoVersion,
            sizePx = 320,
            crossfadeMs = 150
        )
    }
    var loadFailed by remember(photoUri, photoVersion) { mutableStateOf(false) }
    val initials = remember(name) {
        name.trim()
            .split(WhitespaceSplitRegex)
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifBlank { "Y" }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size + 16.dp)
            .border(1.5.dp, BookTrialClaySoft, CircleShape)
            .background(PortraitRingBrush, CircleShape)
            .padding(4.dp)
            .testTag("member_profile_portrait")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(BookTrialCardSurface, CircleShape)
                .padding(3.dp)
        ) {
            // Initials portrait always sits behind AsyncImage so loading & error states never show a blank circle
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(PortraitFallbackBrush, CircleShape)
            ) {
                Text(
                    text = initials,
                    fontFamily = PlayfairDisplayFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 36.sp,
                    color = BookTrialOnClay
                )
            }

            if (imageRequest != null && !loadFailed) {
                AsyncImage(
                    model = imageRequest,
                    contentDescription = "$name profile photograph",
                    contentScale = ContentScale.Crop,
                    onSuccess = { loadFailed = false },
                    onError = { err ->
                        loadFailed = true
                        val scheme = photoUri.substringBefore(':', "raw").take(24)
                        Log.w("PortalHeroPortrait", "Could not load member photo (scheme=$scheme): ${err.result.throwable.message}")
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfileIdentityHeader(
    name: String,
    planDisplay: String,
    branchDisplay: String = "",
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
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(
                space = 8.dp,
                alignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
            ),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .background(statusBg, HeroPillShape)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .background(statusDot, CircleShape)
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
                    .background(BookTrialClaySoft, HeroPillShape)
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

            if (branchDisplay.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .background(BookTrialBadgeBg, HeroPillShape)
                        .border(1.dp, BookTrialBorder, HeroPillShape)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                        .testTag("member_branch_badge")
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = "Studio branch",
                        tint = BookTrialClayDark,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = branchDisplay,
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
}

@Composable
private fun MembershipMetadataGrid(
    feesPaidDisplay: String,
    feesPaidDateDisplay: String,
    startDateDisplay: String,
    validUntilDisplay: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            MetadataCell(
                icon = Icons.Default.Payments,
                label = "Fees Paid",
                value = feesPaidDisplay,
                modifier = Modifier
                    .weight(1f)
                    .testTag("fees_paid_card")
            )
            MetadataCell(
                icon = Icons.AutoMirrored.Filled.ReceiptLong,
                label = "Payment Date",
                value = feesPaidDateDisplay,
                modifier = Modifier
                    .weight(1f)
                    .testTag("payment_date_card")
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            MetadataCell(
                icon = Icons.Default.EventAvailable,
                label = "Starting Date",
                value = startDateDisplay,
                modifier = Modifier
                    .weight(1f)
                    .testTag("starting_date_card")
            )
            MetadataCell(
                icon = Icons.Default.Schedule,
                label = "Ending Date",
                value = validUntilDisplay,
                modifier = Modifier
                    .weight(1f)
                    .testTag("ending_date_card")
            )
        }
    }
}

@Composable
private fun PaymentSyncDetailStrip(
    statusLabel: String,
    detailsDisplay: String,
    isPackageFallback: Boolean
) {
    if (statusLabel.isBlank() && detailsDisplay.isBlank()) return
    val badgeBg = if (isPackageFallback || statusLabel.equals("Pending", ignoreCase = true)) {
        StatusWarningBg
    } else {
        BookTrialOliveSoft
    }
    val badgeFg = if (isPackageFallback || statusLabel.equals("Pending", ignoreCase = true)) {
        StatusWarning
    } else {
        SageDeep
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .background(HeroMetaBg, HeroMetaCellShape)
            .border(1.dp, BookTrialBorder, HeroMetaCellShape)
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("payment_details_banner")
    ) {
        if (statusLabel.isNotBlank()) {
            Box(
                modifier = Modifier
                    .background(badgeBg, HeroPillShape)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = badgeFg,
                    maxLines = 1
                )
            }
        }
        Text(
            text = detailsDisplay.ifBlank { "Synced with studio records" },
            style = MaterialTheme.typography.bodySmall,
            color = BookTrialInkSoft,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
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
            .background(HeroMetaBg, HeroMetaCellShape)
            .border(1.dp, BookTrialBorder, HeroMetaCellShape)
            .padding(horizontal = 10.dp, vertical = 9.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(28.dp)
                .background(BookTrialCardSurface, CircleShape)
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
