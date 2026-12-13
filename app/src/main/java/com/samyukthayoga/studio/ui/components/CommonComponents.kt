package com.samyukthayoga.studio.ui.components

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.samyukthayoga.studio.R
import com.samyukthayoga.studio.data.util.MemberPhotoUtils
import com.samyukthayoga.studio.ui.theme.BookTrialBorder
import com.samyukthayoga.studio.ui.theme.BookTrialCardSurface
import com.samyukthayoga.studio.ui.theme.BookTrialClay
import com.samyukthayoga.studio.ui.theme.BookTrialClayDark
import com.samyukthayoga.studio.ui.theme.BookTrialClaySoft
import com.samyukthayoga.studio.ui.theme.BookTrialCream
import com.samyukthayoga.studio.ui.theme.BookTrialCreamDeep
import com.samyukthayoga.studio.ui.theme.BookTrialHeroGlow
import com.samyukthayoga.studio.ui.theme.BookTrialInk
import com.samyukthayoga.studio.ui.theme.BookTrialInkMuted
import com.samyukthayoga.studio.ui.theme.BookTrialInkSoft
import com.samyukthayoga.studio.ui.theme.BookTrialInputSurface
import com.samyukthayoga.studio.ui.theme.BookTrialOnClay

val BookTrialScreenGradient = Brush.verticalGradient(
    colors = listOf(
        BookTrialHeroGlow,
        BookTrialCream,
        BookTrialCreamDeep
    )
)

@Composable
fun bookTrialOutlinedFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = BookTrialInk,
    unfocusedTextColor = BookTrialInk,
    focusedContainerColor = BookTrialInputSurface,
    unfocusedContainerColor = BookTrialInputSurface,
    focusedBorderColor = BookTrialClay,
    unfocusedBorderColor = BookTrialBorder,
    focusedLabelColor = BookTrialClayDark,
    unfocusedLabelColor = BookTrialInkSoft,
    focusedPlaceholderColor = BookTrialInkMuted,
    unfocusedPlaceholderColor = BookTrialInkMuted,
    focusedLeadingIconColor = BookTrialClay,
    unfocusedLeadingIconColor = BookTrialInkSoft,
    focusedTrailingIconColor = BookTrialClayDark,
    unfocusedTrailingIconColor = BookTrialInkSoft,
    cursorColor = BookTrialClay
)

@Composable
fun bookTrialFilterChipColors(
    selectedContainerColor: Color = BookTrialClay,
    selectedLabelColor: Color = BookTrialOnClay
) = FilterChipDefaults.filterChipColors(
    containerColor = BookTrialInputSurface,
    labelColor = BookTrialInkSoft,
    selectedContainerColor = selectedContainerColor,
    selectedLabelColor = selectedLabelColor
)

@Composable
fun bookTrialFilterChipBorder(
    selected: Boolean,
    selectedBorderColor: Color = BookTrialClay
) = FilterChipDefaults.filterChipBorder(
    enabled = true,
    selected = selected,
    borderColor = BookTrialBorder,
    selectedBorderColor = selectedBorderColor
)

@Composable
fun StudioLogoImage(
    logoUri: String,
    size: Dp = 40.dp,
    modifier: Modifier = Modifier
) {
    val shape = remember { RoundedCornerShape(10.dp) }
    if (logoUri.isNotBlank()) {
        val context = LocalContext.current
        val model = remember(logoUri, context) {
            ImageRequest.Builder(context)
                .data(logoUri)
                .size(192)
                .crossfade(true)
                .build()
        }
        AsyncImage(
            model = model,
            contentDescription = "Studio logo",
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(size)
                .clip(shape)
        )
    } else {
        Image(
            painter = painterResource(id = R.drawable.brand_logo),
            contentDescription = "Samyuktha Yoga logo",
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(size)
                .clip(shape)
        )
    }
}

@Composable
fun AvatarBadge(
    name: String,
    photoUri: String = "",
    size: Dp = 44.dp,
    containerColor: Color = BookTrialClaySoft,
    contentColor: Color = BookTrialClayDark
) {
    val context = LocalContext.current
    val model = remember(photoUri, context) {
        MemberPhotoUtils.buildPhotoImageRequest(
            context = context,
            rawPhotoUri = photoUri,
            sizePx = 192,
            crossfadeMs = 150
        )
    }
    var loadFailed by remember(photoUri) { mutableStateOf(false) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(containerColor)
            .then(
                if (model != null && !loadFailed) {
                    Modifier.border(1.dp, BookTrialBorder, CircleShape)
                } else {
                    Modifier
                }
            )
    ) {
        Text(
            text = name.trim().firstOrNull()?.uppercase() ?: "?",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = contentColor
        )
        if (model != null && !loadFailed) {
            AsyncImage(
                model = model,
                contentDescription = "$name photo",
                contentScale = ContentScale.Crop,
                onSuccess = { loadFailed = false },
                onError = { loadFailed = true },
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape)
            )
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = containerColor,
        contentColor = contentColor,
        shape = RoundedCornerShape(999.dp),
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun KpiCard(
    title: String,
    value: String,
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    val cardShape = remember { RoundedCornerShape(16.dp) }
    val iconShape = remember { RoundedCornerShape(12.dp) }
    Card(
        shape = cardShape,
        colors = CardDefaults.cardColors(containerColor = BookTrialCardSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier.border(1.dp, BookTrialBorder, cardShape)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(iconShape)
                        .background(iconBg)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = iconTint,
                        modifier = Modifier.size(22.dp)
                    )
                }
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = iconTint,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = BookTrialInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = BookTrialInkSoft,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    containerColor: Color = BookTrialCardSurface,
    borderColor: Color = BookTrialBorder,
    iconTint: Color = BookTrialClay,
    titleColor: Color = BookTrialInk,
    messageColor: Color = BookTrialInkSoft
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = iconTint,
                modifier = Modifier.size(36.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = titleColor
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = messageColor
            )
        }
    }
}

@Composable
fun TopRightAddButton(
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = BookTrialClay,
    contentColor: Color = BookTrialOnClay
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        contentColor = contentColor,
        shadowElevation = 2.dp,
        modifier = modifier.size(48.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = contentDescription
            )
        }
    }
}

fun shareTextCsv(context: Context, subject: String, csvContent: String) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/csv"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, csvContent)
    }
    context.startActivity(Intent.createChooser(sendIntent, subject))
}
