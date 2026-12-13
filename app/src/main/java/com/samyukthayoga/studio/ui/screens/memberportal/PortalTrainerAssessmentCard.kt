package com.samyukthayoga.studio.ui.screens.memberportal

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samyukthayoga.studio.R
import com.samyukthayoga.studio.data.model.AssessmentHistoryEntry
import com.samyukthayoga.studio.data.model.MemberEntity
import com.samyukthayoga.studio.ui.theme.BookTrialBadgeBg
import com.samyukthayoga.studio.ui.theme.BookTrialBorder
import com.samyukthayoga.studio.ui.theme.BookTrialCardSurface
import com.samyukthayoga.studio.ui.theme.BookTrialClay
import com.samyukthayoga.studio.ui.theme.BookTrialClayDark
import com.samyukthayoga.studio.ui.theme.BookTrialClaySoft
import com.samyukthayoga.studio.ui.theme.BookTrialInk
import com.samyukthayoga.studio.ui.theme.BookTrialInkMuted
import com.samyukthayoga.studio.ui.theme.BookTrialInkSoft
import com.samyukthayoga.studio.ui.theme.BookTrialInputSurface
import com.samyukthayoga.studio.ui.theme.BookTrialOliveSoft
import com.samyukthayoga.studio.ui.theme.PlayfairDisplayFontFamily
import com.samyukthayoga.studio.ui.theme.SageDeep

private val AssessmentCardShape = RoundedCornerShape(24.dp)
private val AssessmentCardBorder = BorderStroke(1.dp, BookTrialBorder)
private val AssessmentTileShape = RoundedCornerShape(16.dp)
private val AssessmentMetaShape = RoundedCornerShape(12.dp)
private val AssessmentPillShape = RoundedCornerShape(999.dp)
private val AssessmentTileBg = BookTrialInputSurface.copy(alpha = 0.88f)

@Composable
fun PortalTrainerAssessmentCard(
    member: MemberEntity,
    modifier: Modifier = Modifier
) {
    var showAllHistory by remember(member.id) { mutableStateOf(false) }
    val history = member.assessmentHistory
    val visibleHistory = remember(history, showAllHistory) {
        if (showAllHistory || history.size <= 2) history else history.take(2)
    }

    val hasAnyAssessmentData = member.trainerName.isNotBlank() ||
        member.assessmentDate.isNotBlank() ||
        member.fitnessGoals.isNotBlank() ||
        member.trainerAssessment.isNotBlank() ||
        member.fitnessActionPlan.isNotBlank() ||
        history.isNotEmpty()

    Surface(
        shape = AssessmentCardShape,
        color = BookTrialCardSurface,
        shadowElevation = 0.dp,
        border = AssessmentCardBorder,
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize()
            .testTag("trainer_assessment_card")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = stringResource(R.string.assessment_card_kicker),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.0.sp,
                        color = BookTrialClayDark
                    )
                    Text(
                        text = stringResource(R.string.assessment_card_title),
                        fontFamily = PlayfairDisplayFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 22.sp,
                        lineHeight = 28.sp,
                        color = BookTrialInk
                    )
                }

                Box(
                    modifier = Modifier
                        .background(
                            color = if (hasAnyAssessmentData) BookTrialOliveSoft else BookTrialBadgeBg,
                            shape = AssessmentPillShape
                        )
                        .border(1.dp, BookTrialBorder, AssessmentPillShape)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = if (history.isNotEmpty()) {
                            "${history.size} logged"
                        } else if (hasAnyAssessmentData) {
                            "Synced"
                        } else {
                            "Awaiting update"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (hasAnyAssessmentData) SageDeep else BookTrialInkMuted
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                AssessmentMetaTile(
                    icon = Icons.Default.Person,
                    label = stringResource(R.string.assessment_trainer_label),
                    value = member.trainerName.ifBlank { stringResource(R.string.assessment_not_assigned) },
                    isPlaceholder = member.trainerName.isBlank(),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("trainer_name_value")
                )
                AssessmentMetaTile(
                    icon = Icons.Default.CalendarToday,
                    label = stringResource(R.string.assessment_date_label),
                    value = member.assessmentDate.ifBlank { stringResource(R.string.assessment_not_recorded) },
                    isPlaceholder = member.assessmentDate.isBlank(),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("assessment_date_value")
                )
            }

            AssessmentNarrativeTile(
                icon = Icons.Default.Flag,
                iconTint = BookTrialClay,
                iconBg = BookTrialClaySoft,
                label = stringResource(R.string.assessment_goals_label),
                body = member.fitnessGoals.ifBlank { stringResource(R.string.assessment_goals_empty) },
                isPlaceholder = member.fitnessGoals.isBlank(),
                modifier = Modifier.testTag("fitness_goals_section")
            )

            AssessmentNarrativeTile(
                icon = Icons.AutoMirrored.Filled.Assignment,
                iconTint = SageDeep,
                iconBg = BookTrialOliveSoft,
                label = stringResource(R.string.assessment_trainer_notes_label),
                body = member.trainerAssessment.ifBlank { stringResource(R.string.assessment_trainer_notes_empty) },
                isPlaceholder = member.trainerAssessment.isBlank(),
                modifier = Modifier.testTag("trainer_assessment_section")
            )

            AssessmentNarrativeTile(
                icon = Icons.Default.CheckCircleOutline,
                iconTint = BookTrialClayDark,
                iconBg = BookTrialBadgeBg,
                label = stringResource(R.string.assessment_action_plan_label),
                body = member.fitnessActionPlan.ifBlank { stringResource(R.string.assessment_action_plan_empty) },
                isPlaceholder = member.fitnessActionPlan.isBlank(),
                modifier = Modifier.testTag("fitness_action_plan_section")
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AssessmentTileBg, AssessmentTileShape)
                    .border(1.dp, BookTrialBorder, AssessmentTileShape)
                    .padding(14.dp)
                    .testTag("assessment_history_section")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(28.dp)
                                .background(BookTrialClaySoft, CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = null,
                                tint = BookTrialClayDark,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = stringResource(R.string.assessment_history_label),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = BookTrialInk
                        )
                    }

                    if (history.isNotEmpty()) {
                        Text(
                            text = "${history.size} ${if (history.size == 1) "entry" else "entries"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = BookTrialInkMuted,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                if (visibleHistory.isEmpty()) {
                    Text(
                        text = stringResource(R.string.assessment_history_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = BookTrialInkMuted
                    )
                } else {
                    visibleHistory.forEachIndexed { index, entry ->
                        AssessmentHistoryEntryRow(
                            entry = entry,
                            entryNumber = index + 1
                        )
                    }

                    if (history.size > 2) {
                        TextButton(
                            onClick = { showAllHistory = !showAllHistory },
                            modifier = Modifier
                                .align(Alignment.End)
                                .height(48.dp)
                                .testTag("assessment_history_toggle_button")
                        ) {
                            Text(
                                text = if (showAllHistory) {
                                    "Show fewer"
                                } else {
                                    "Show all (${history.size})"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = BookTrialClayDark
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = if (showAllHistory) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = if (showAllHistory) "Show fewer entries" else "Show all history entries",
                                tint = BookTrialClayDark,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AssessmentMetaTile(
    icon: ImageVector,
    label: String,
    value: String,
    isPlaceholder: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .background(AssessmentTileBg, AssessmentMetaShape)
            .border(1.dp, BookTrialBorder, AssessmentMetaShape)
            .padding(horizontal = 10.dp, vertical = 10.dp)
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
                fontWeight = if (isPlaceholder) FontWeight.Normal else FontWeight.SemiBold,
                color = if (isPlaceholder) BookTrialInkMuted else BookTrialInk,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AssessmentNarrativeTile(
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    label: String,
    body: String,
    isPlaceholder: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .background(AssessmentTileBg, AssessmentTileShape)
            .border(1.dp, BookTrialBorder, AssessmentTileShape)
            .padding(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(28.dp)
                    .background(iconBg, CircleShape)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = BookTrialInk
            )
        }

        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            lineHeight = 20.sp,
            color = if (isPlaceholder) BookTrialInkMuted else BookTrialInkSoft
        )
    }
}

@Composable
private fun AssessmentHistoryEntryRow(
    entry: AssessmentHistoryEntry,
    entryNumber: Int
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .background(BookTrialCardSurface, AssessmentMetaShape)
            .border(1.dp, BookTrialBorder, AssessmentMetaShape)
            .padding(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = entry.date.ifBlank { "Session #$entryNumber" },
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = BookTrialClayDark
            )
            if (entry.trainerName.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .background(BookTrialOliveSoft, AssessmentPillShape)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = entry.trainerName,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = SageDeep,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (entry.fitnessGoals.isNotBlank()) {
            Text(
                text = "Goals: ${entry.fitnessGoals}",
                style = MaterialTheme.typography.bodySmall,
                color = BookTrialInk
            )
        }
        if (entry.trainerAssessment.isNotBlank()) {
            Text(
                text = entry.trainerAssessment,
                style = MaterialTheme.typography.bodySmall,
                color = BookTrialInkSoft
            )
        }
        if (entry.fitnessActionPlan.isNotBlank()) {
            Text(
                text = "Action Plan: ${entry.fitnessActionPlan}",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = BookTrialClayDark
            )
        }
        if (entry.notes.isNotBlank()) {
            Text(
                text = entry.notes,
                style = MaterialTheme.typography.bodySmall,
                color = BookTrialInkMuted
            )
        }
    }
}
