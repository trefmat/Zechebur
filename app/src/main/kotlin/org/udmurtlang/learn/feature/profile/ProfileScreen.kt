package org.udmurtlang.learn.feature.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Key
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.udmurtlang.learn.R
import org.udmurtlang.learn.core.designsystem.safeContentTopPadding
import org.udmurtlang.learn.domain.model.MAX_DISPLAY_NAME_LENGTH
import org.udmurtlang.learn.core.designsystem.ReadingContentWidth
import org.udmurtlang.learn.core.designsystem.ScrollableContent
import org.udmurtlang.learn.core.designsystem.components.ZcHeader

@Composable
fun ProfileScreen(
    onBack: () -> Unit,
    onOpenStats: () -> Unit,
    onLoggedOut: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.notice) {
        if (state.notice == "logged_out" || state.notice == "deleted") onLoggedOut()
    }

    if (state.passwordDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.onIntent(ProfileIntent.CancelPassword) },
            title = { Text(stringResource(R.string.change_password)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = state.oldPassword,
                        onValueChange = { viewModel.onIntent(ProfileIntent.OldPasswordChanged(it)) },
                        label = { Text(stringResource(R.string.old_password)) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = state.newPassword,
                        onValueChange = { viewModel.onIntent(ProfileIntent.NewPasswordChanged(it)) },
                        label = { Text(stringResource(R.string.new_password)) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    state.passwordError?.let { key ->
                        Text(resolveError(key), color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.onIntent(ProfileIntent.SavePassword) }) {
                    Text(stringResource(R.string.save))
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.onIntent(ProfileIntent.CancelPassword) }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    if (state.deleteDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.onIntent(ProfileIntent.CancelDelete) },
            title = { Text(stringResource(R.string.delete_account)) },
            text = { Text(stringResource(R.string.delete_confirm)) },
            confirmButton = {
                TextButton(onClick = { viewModel.onIntent(ProfileIntent.ConfirmDelete) }) {
                    Text(
                        text = stringResource(R.string.delete_account),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.onIntent(ProfileIntent.CancelDelete) }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    if (state.isEditing) {
        AlertDialog(
            onDismissRequest = { viewModel.onIntent(ProfileIntent.CancelEdit) },
            title = { Text(stringResource(R.string.profile_name)) },
            text = {
                OutlinedTextField(
                    value = state.editingName,
                    onValueChange = { viewModel.onIntent(ProfileIntent.NameChanged(it)) },
                    label = { Text(stringResource(R.string.profile_name)) },
                    supportingText = {
                        val name = state.editingName
                        Text("${name.codePointCount(0, name.length)} / $MAX_DISPLAY_NAME_LENGTH")
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    enabled = state.editingName.isNotBlank(),
                    onClick = { viewModel.onIntent(ProfileIntent.SaveName) },
                ) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.onIntent(ProfileIntent.CancelEdit) }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    ProfileContent(
        state = state,
        onBack = onBack,
        onOpenStats = onOpenStats,
        onIntent = viewModel::onIntent,
    )
}

@Composable
internal fun ProfileContent(
    state: ProfileState,
    onBack: () -> Unit,
    onOpenStats: () -> Unit,
    onIntent: (ProfileIntent) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.fillMaxSize().background(scheme.background).safeContentTopPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ZcHeader(
            title = stringResource(R.string.profile_title),
            onBack = onBack,
            modifier = Modifier.widthIn(max = ReadingContentWidth),
        )
        ScrollableContent(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 24.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                ProfileOverview(state, onEdit = { onIntent(ProfileIntent.EditName) })
                val unlockedSlugs = remember(state.achievements) { state.achievements.map { it.slug }.toSet() }
                ProfileAchievements(unlockedSlugs)
                ProfileActionGroup {
                    ProfileAction(stringResource(R.string.stats_title), Icons.Filled.BarChart, onClick = onOpenStats)
                }

                state.profile?.let { profile ->
                    ProfileActionGroup {
                        if (!profile.isGuest) {
                            ProfileAction(stringResource(R.string.change_password), Icons.Filled.Key) {
                                onIntent(ProfileIntent.EditPassword)
                            }
                            HorizontalDivider(color = scheme.outlineVariant, modifier = Modifier.padding(start = 60.dp))
                        }
                        ProfileAction(stringResource(R.string.logout_account), Icons.AutoMirrored.Filled.Logout) {
                            onIntent(ProfileIntent.Logout)
                        }
                        HorizontalDivider(color = scheme.outlineVariant, modifier = Modifier.padding(start = 60.dp))
                        ProfileAction(stringResource(R.string.delete_account), Icons.Filled.Delete, tint = scheme.error) {
                            onIntent(ProfileIntent.DeleteAccount)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileActionGroup(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(content = content)
    }
}

@Composable
private fun ProfileAction(
    title: String,
    icon: ImageVector,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        color = Color.Transparent,
        contentColor = tint,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(36.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tint.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            }
            Text(title, color = tint, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun resolveError(key: String): String = when (key) {
    "auth_error_password" -> stringResource(R.string.auth_error_password)
    "profile_error_old" -> stringResource(R.string.profile_error_old)
    else -> key
}
