package com.samyukthayoga.studio.ui.screens.packages

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.samyukthayoga.studio.data.model.PackageEntity
import com.samyukthayoga.studio.ui.components.BookTrialScreenGradient
import com.samyukthayoga.studio.ui.components.EmptyStateCard
import com.samyukthayoga.studio.ui.components.StatusPill
import com.samyukthayoga.studio.ui.components.TopRightAddButton
import com.samyukthayoga.studio.ui.components.bookTrialOutlinedFieldColors
import com.samyukthayoga.studio.ui.theme.BookTrialBadgeBg
import com.samyukthayoga.studio.ui.theme.BookTrialBorder
import com.samyukthayoga.studio.ui.theme.BookTrialCardSurface
import com.samyukthayoga.studio.ui.theme.BookTrialClay
import com.samyukthayoga.studio.ui.theme.BookTrialClayDark
import com.samyukthayoga.studio.ui.theme.BookTrialClaySoft
import com.samyukthayoga.studio.ui.theme.BookTrialError
import com.samyukthayoga.studio.ui.theme.BookTrialInk
import com.samyukthayoga.studio.ui.theme.BookTrialInkMuted
import com.samyukthayoga.studio.ui.theme.BookTrialInkSoft
import com.samyukthayoga.studio.ui.theme.BookTrialOlive
import com.samyukthayoga.studio.ui.theme.BookTrialOnClay
import kotlinx.coroutines.launch

@Composable
fun PackagesScreen(
    viewModel: PackagesViewModel,
    snackbarHostState: SnackbarHostState,
    canModify: Boolean
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val symbol = when (state.currencyCode) {
        "USD" -> "$"
        "EUR" -> "€"
        "GBP" -> "£"
        else -> "₹"
    }

    var editingPkg by remember { mutableStateOf<PackageEntity?>(null) }
    var showCreate by remember { mutableStateOf(false) }
    var deletingPkg by remember { mutableStateOf<PackageEntity?>(null) }

    Box(modifier = Modifier.fillMaxSize().background(BookTrialScreenGradient)) {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Membership Packages",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = BookTrialInk
                        )
                        Text(
                            "Manage studio plans, class packs, and promotional pricing.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = BookTrialClayDark
                        )
                    }
                    if (canModify) {
                        Spacer(modifier = Modifier.width(12.dp))
                        TopRightAddButton(
                            contentDescription = "Add package",
                            onClick = {
                                editingPkg = null
                                showCreate = true
                            },
                            modifier = Modifier.testTag("packages_add_fab")
                        )
                    }
                }
            }

            if (state.packages.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.Sell,
                        title = "No packages yet",
                        message = "Tap + to create a membership package."
                    )
                }
            } else {
                items(state.packages, key = { it.id }) { pkg ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = BookTrialCardSurface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, BookTrialBorder, RoundedCornerShape(16.dp))
                            .testTag("package_card_${pkg.id}")
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(pkg.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = BookTrialInk, modifier = Modifier.weight(1f))
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (pkg.discountedPrice.isNotBlank() && pkg.discountedPrice != pkg.price) {
                                        Text("$symbol${pkg.price}", style = MaterialTheme.typography.bodyMedium, textDecoration = TextDecoration.LineThrough, color = BookTrialInkMuted)
                                        Text("$symbol${pkg.discountedPrice}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = BookTrialOlive)
                                    } else {
                                        Text("$symbol${pkg.price}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = BookTrialInk)
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusPill(pkg.type, BookTrialClaySoft, BookTrialClayDark)
                                StatusPill(pkg.duration, BookTrialBadgeBg, BookTrialInkSoft)
                            }

                            if (pkg.description.isNotBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(pkg.description, style = MaterialTheme.typography.bodyMedium, color = BookTrialInkSoft)
                            }

                            if (canModify) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                    IconButton(onClick = { editingPkg = pkg }, modifier = Modifier.testTag("package_edit_${pkg.id}")) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit package", tint = BookTrialClay)
                                    }
                                    IconButton(onClick = { deletingPkg = pkg }, modifier = Modifier.testTag("package_delete_${pkg.id}")) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete package", tint = BookTrialError)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate || editingPkg != null) {
        PackageEditorDialog(
            initial = editingPkg,
            onDismiss = {
                showCreate = false
                editingPkg = null
            },
            onSave = { saved ->
                viewModel.savePackage(saved) {
                    showCreate = false
                    editingPkg = null
                    scope.launch { snackbarHostState.showSnackbar("Saved package ${saved.name}.") }
                }
            }
        )
    }

    deletingPkg?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingPkg = null },
            containerColor = BookTrialCardSurface,
            titleContentColor = BookTrialInk,
            textContentColor = BookTrialInkSoft,
            title = { Text("Delete Package?") },
            text = { Text("Delete \"${target.name}\"?") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deletePackage(target.id)
                        deletingPkg = null
                        scope.launch { snackbarHostState.showSnackbar("Deleted ${target.name}.") }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BookTrialError, contentColor = BookTrialOnClay)
                ) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deletingPkg = null }) { Text("Cancel", color = BookTrialClayDark) } }
        )
    }
}

@Composable
private fun PackageEditorDialog(
    initial: PackageEntity?,
    onDismiss: () -> Unit,
    onSave: (PackageEntity) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var type by remember { mutableStateOf(initial?.type ?: PackagesViewModel.PACKAGE_TYPES.first()) }
    var duration by remember { mutableStateOf(initial?.duration ?: "1 Month") }
    var price by remember { mutableStateOf(initial?.price.orEmpty()) }
    var discountedPrice by remember { mutableStateOf(initial?.discountedPrice.orEmpty()) }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var typeExpanded by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val fieldColors = bookTrialOutlinedFieldColors()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BookTrialCardSurface,
        titleContentColor = BookTrialInk,
        textContentColor = BookTrialInkSoft,
        title = { Text(if (initial == null) "New Package" else "Edit Package") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                errorMsg?.let { Text(it, color = BookTrialError, style = MaterialTheme.typography.bodySmall) }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Package Name *") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth().testTag("package_editor_name")
                )

                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = type,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Type") },
                        trailingIcon = { Icon(Icons.Default.ArrowDropDown, contentDescription = null) },
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Box(modifier = Modifier.matchParentSize().clickable { typeExpanded = true })
                    DropdownMenu(
                        expanded = typeExpanded,
                        onDismissRequest = { typeExpanded = false },
                        modifier = Modifier.background(BookTrialCardSurface)
                    ) {
                        PackagesViewModel.PACKAGE_TYPES.forEach { t ->
                            DropdownMenuItem(
                                text = { Text(t, color = BookTrialInk) },
                                onClick = { type = t; typeExpanded = false }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = duration,
                    onValueChange = { duration = it },
                    label = { Text("Duration (e.g. 1 Month, 10 Sessions) *") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = price, onValueChange = { price = it }, label = { Text("Price *") }, singleLine = true, colors = fieldColors, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = discountedPrice, onValueChange = { discountedPrice = it }, label = { Text("Offer Price") }, singleLine = true, colors = fieldColors, modifier = Modifier.weight(1f))
                }

                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description / Benefits") }, colors = fieldColors, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().isEmpty() || price.trim().isEmpty()) {
                        errorMsg = "Package name and price are required."
                        return@Button
                    }
                    val updatedPkg = initial?.copy(
                        name = name.trim(),
                        type = type,
                        duration = duration.trim(),
                        price = price.trim(),
                        discountedPrice = discountedPrice.trim(),
                        description = description.trim()
                    ) ?: PackageEntity(
                        id = "",
                        name = name.trim(),
                        type = type,
                        duration = duration.trim(),
                        price = price.trim(),
                        discountedPrice = discountedPrice.trim(),
                        description = description.trim()
                    )
                    onSave(updatedPkg)
                },
                colors = ButtonDefaults.buttonColors(containerColor = BookTrialClay, contentColor = BookTrialOnClay),
                modifier = Modifier.testTag("package_editor_save_button")
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = BookTrialClayDark) } }
    )
}
