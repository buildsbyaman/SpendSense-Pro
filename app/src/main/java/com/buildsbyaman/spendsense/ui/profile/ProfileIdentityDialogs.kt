package com.buildsbyaman.spendsense.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.buildsbyaman.spendsense.ui.components.HomeGlyph
import com.buildsbyaman.spendsense.ui.components.rememberDraftDismiss
import com.buildsbyaman.spendsense.ui.components.HomeIcon
import com.buildsbyaman.spendsense.ui.components.ProfileAvatar
import com.buildsbyaman.spendsense.ui.components.SpendSenseDialog
import com.buildsbyaman.spendsense.ui.theme.DashboardBorder
import com.buildsbyaman.spendsense.ui.theme.DashboardCanvas
import com.buildsbyaman.spendsense.ui.theme.DashboardCard
import com.buildsbyaman.spendsense.ui.theme.DashboardInk
import com.buildsbyaman.spendsense.ui.theme.DashboardMuted
import com.buildsbyaman.spendsense.ui.theme.DashboardDanger
import com.buildsbyaman.spendsense.ui.theme.DashboardSurface
import com.buildsbyaman.spendsense.ui.theme.LocalDashboardDark
import com.buildsbyaman.spendsense.ui.theme.SpendsenseTheme
import com.buildsbyaman.spendsense.ui.theme.dashboardType

@Composable
internal fun EditProfileDialog(
    currentName: String,
    avatarBitmap: ImageBitmap?,
    onDismiss: () -> Unit,
    onChooseFromPhotos: () -> Unit,
    onBrowseFiles: () -> Unit,
    onRemovePhoto: (() -> Unit)?,
    onSave: (String) -> Unit
) {
    SpendSenseDialog(
        onDismissRequest = onDismiss
    ) {
        EditProfileDialogContent(
            currentName = currentName,
            avatarBitmap = avatarBitmap,
            onDismiss = onDismiss,
            onChooseFromPhotos = onChooseFromPhotos,
            onBrowseFiles = onBrowseFiles,
            onRemovePhoto = onRemovePhoto,
            onSave = onSave
        )
    }
}

@Composable
private fun EditProfileDialogContent(
    currentName: String,
    avatarBitmap: ImageBitmap?,
    onDismiss: () -> Unit,
    onChooseFromPhotos: () -> Unit,
    onBrowseFiles: () -> Unit,
    onRemovePhoto: (() -> Unit)?,
    onSave: (String) -> Unit
) {
    val initialName = currentName.trim()
    var draftName by rememberSaveable(currentName) { mutableStateOf(currentName) }
    val trimmed = draftName.trim()
    val requestDismiss = rememberDraftDismiss(
        dirty = draftName != currentName,
        enabled = true,
        onDismiss = onDismiss,
    )
    val canSave = trimmed.isNotEmpty() && trimmed != initialName
    val previewInitial = trimmed.take(1).uppercase().ifEmpty { "?" }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .widthIn(max = 400.dp),
        shape = RoundedCornerShape(26.dp),
        color = DashboardCanvas,
        border = BorderStroke(1.dp, DashboardBorder),
        shadowElevation = 16.dp
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    Modifier
                        .size(44.dp)
                        .background(DashboardSurface, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    HomeIcon(HomeGlyph.Edit, DashboardInk, Modifier.size(20.dp))
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "Edit profile",
                        modifier = Modifier.semantics { heading() },
                        style = dashboardType(22, medium = true)
                    )
                    Text(
                        "Update your name and photo",
                        style = dashboardType(13, color = DashboardMuted)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                ProfileAvatar(
                    name = previewInitial,
                    avatarBitmap = avatarBitmap,
                    size = 52.dp,
                    textSize = 26,
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = onChooseFromPhotos,
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DashboardInk.copy(alpha = 0.08f),
                                contentColor = DashboardInk,
                            ),
                        ) {
                            Text(
                                if (avatarBitmap != null) "Change photo" else "Upload photo",
                                style = dashboardType(13, medium = true),
                            )
                        }
                        if (avatarBitmap != null && onRemovePhoto != null) {
                            Button(
                                onClick = onRemovePhoto,
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = DashboardDanger.copy(alpha = 0.12f),
                                    contentColor = DashboardDanger,
                                ),
                            ) {
                                Text("Remove", style = dashboardType(13, medium = true))
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = draftName,
                    onValueChange = { draftName = it.take(80) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = DashboardCard,
                    label = { Text("Name", style = dashboardType(13)) },
                    placeholder = {
                        Text("Enter your name", style = dashboardType(14, color = DashboardMuted))
                    },
                    trailingIcon = {
                        if (draftName.isNotEmpty()) {
                            TextButton(onClick = { draftName = "" }) {
                                Text("Clear", style = dashboardType(12, medium = true))
                            }
                        }
                    },
                    textStyle = dashboardType(15, medium = true),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { if (canSave) onSave(trimmed) }
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = DashboardInk,
                        unfocusedBorderColor = DashboardBorder,
                        cursorColor = DashboardInk,
                        focusedLabelColor = DashboardInk,
                        unfocusedLabelColor = DashboardMuted
                    )
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (trimmed.isEmpty()) "Name can’t be empty" else "Up to 80 characters",
                        style = dashboardType(
                            11,
                            color = if (trimmed.isEmpty()) DashboardDanger else DashboardMuted
                        )
                    )
                    Text(
                        text = "${draftName.length}/80",
                        style = dashboardType(11, color = DashboardMuted)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .clip(CircleShape)
                        .background(DashboardInk.copy(alpha = 0.06f))
                        .clickable(role = Role.Button, onClick = requestDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Cancel", style = dashboardType(14, medium = true))
                }
                Button(
                    onClick = { onSave(trimmed) },
                    enabled = canSave,
                    modifier = Modifier.weight(1f).heightIn(min = 50.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DashboardInk,
                        contentColor = DashboardCanvas,
                        disabledContainerColor = DashboardInk.copy(alpha = 0.12f),
                        disabledContentColor = DashboardMuted
                    )
                ) {
                    Text("Save", style = dashboardType(14, medium = true, color = Color.Unspecified))
                }
            }
        }
    }
}

@Composable
internal fun ProfilePhotoDialog(
    name: String,
    avatarBitmap: ImageBitmap?,
    busy: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onChooseFromPhotos: () -> Unit,
    onBrowseFiles: () -> Unit,
    onRemovePhoto: () -> Unit
) {
    SpendSenseDialog(
        onDismissRequest = onDismiss
    ) {
        ProfilePhotoDialogContent(
            name = name,
            avatarBitmap = avatarBitmap,
            busy = busy,
            error = error,
            onDismiss = onDismiss,
            onChooseFromPhotos = onChooseFromPhotos,
            onBrowseFiles = onBrowseFiles,
            onRemovePhoto = onRemovePhoto
        )
    }
}

@Composable
private fun ProfilePhotoDialogContent(
    name: String,
    avatarBitmap: ImageBitmap?,
    busy: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onChooseFromPhotos: () -> Unit,
    onBrowseFiles: () -> Unit,
    onRemovePhoto: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .widthIn(max = 400.dp),
        shape = RoundedCornerShape(26.dp),
        color = DashboardCanvas,
        border = BorderStroke(1.dp, DashboardBorder),
        shadowElevation = 16.dp
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    Modifier
                        .size(44.dp)
                        .background(DashboardSurface, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    HomeIcon(HomeGlyph.Camera, DashboardInk, Modifier.size(20.dp))
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "Profile picture",
                        modifier = Modifier.semantics { heading() },
                        style = dashboardType(22, medium = true)
                    )
                    Text(
                        if (avatarBitmap != null) "Update or remove your photo" else "Upload a photo from your device",
                        style = dashboardType(13, color = DashboardMuted)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ProfileAvatar(
                    name = name,
                    avatarBitmap = avatarBitmap,
                    size = 96.dp,
                    textSize = 58
                )
                Text(
                    if (avatarBitmap != null) "Current profile photo" else "Using your name initial",
                    style = dashboardType(12, color = DashboardMuted)
                )
            }

            if (error != null) {
                Text(error, style = dashboardType(12, medium = true, color = DashboardDanger))
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onChooseFromPhotos,
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DashboardInk,
                        contentColor = DashboardCanvas,
                        disabledContainerColor = DashboardInk.copy(alpha = 0.12f),
                        disabledContentColor = DashboardMuted
                    )
                ) {
                    Text(
                        if (busy) "Uploading…" else "Choose from photos",
                        style = dashboardType(14, medium = true, color = Color.Unspecified)
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .clip(CircleShape)
                        .background(DashboardInk.copy(alpha = 0.06f))
                        .border(1.dp, DashboardBorder, CircleShape)
                        .clickable(enabled = !busy, role = Role.Button, onClick = onBrowseFiles),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Browse image files", style = dashboardType(14, medium = true))
                }

                if (avatarBitmap != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 46.dp)
                            .clip(CircleShape)
                            .background(DashboardDanger.copy(alpha = 0.10f))
                            .clickable(enabled = !busy, role = Role.Button, onClick = onRemovePhoto),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "Remove photo",
                            style = dashboardType(14, medium = true, color = DashboardDanger)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp)
                        .clip(CircleShape)
                        .clickable(enabled = !busy, role = Role.Button, onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Cancel", style = dashboardType(14, color = DashboardMuted))
                }
            }
        }
    }
}

@Preview(name = "Profile photo dialog light", showBackground = true, backgroundColor = 0xFFF3F2F0)
@Composable
private fun ProfilePhotoDialogPreviewLight() {
    SpendsenseTheme(darkTheme = false, dynamicColor = false) {
        Box(Modifier.padding(vertical = 24.dp)) {
            ProfilePhotoDialogContent(
                name = "Aman",
                avatarBitmap = null,
                busy = false,
                error = null,
                onDismiss = {},
                onChooseFromPhotos = {},
                onBrowseFiles = {},
                onRemovePhoto = {}
            )
        }
    }
}

@Preview(name = "Profile photo dialog dark", showBackground = true, backgroundColor = 0xFF1C1B1C)
@Composable
private fun ProfilePhotoDialogPreviewDark() {
    SpendsenseTheme(darkTheme = true, dynamicColor = false) {
        CompositionLocalProvider(LocalDashboardDark provides true) {
            Box(Modifier.padding(vertical = 24.dp)) {
                ProfilePhotoDialogContent(
                    name = "Aman",
                    avatarBitmap = null,
                    busy = false,
                    error = null,
                    onDismiss = {},
                    onChooseFromPhotos = {},
                    onBrowseFiles = {},
                    onRemovePhoto = {}
                )
            }
        }
    }
}

@Preview(name = "Edit profile dialog light", showBackground = true, backgroundColor = 0xFFF3F2F0)
@Composable
private fun EditProfileDialogPreviewLight() {
    SpendsenseTheme(darkTheme = false, dynamicColor = false) {
        Box(Modifier.padding(vertical = 24.dp)) {
            EditProfileDialogContent(
                currentName = "Aman",
                avatarBitmap = null,
                onDismiss = {},
                onChooseFromPhotos = {},
                onBrowseFiles = {},
                onRemovePhoto = {},
                onSave = {}
            )
        }
    }
}

@Preview(name = "Edit profile dialog dark", showBackground = true, backgroundColor = 0xFF1C1B1C)
@Composable
private fun EditProfileDialogPreviewDark() {
    SpendsenseTheme(darkTheme = true, dynamicColor = false) {
        CompositionLocalProvider(LocalDashboardDark provides true) {
            Box(Modifier.padding(vertical = 24.dp)) {
                EditProfileDialogContent(
                    currentName = "Aman",
                    avatarBitmap = null,
                    onDismiss = {},
                    onChooseFromPhotos = {},
                    onBrowseFiles = {},
                    onRemovePhoto = {},
                    onSave = {}
                )
            }
        }
    }
}
