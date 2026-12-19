package com.example.feature.team

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.domain.GroupMember
import com.example.core.domain.UserRole
import com.example.ui.MainUiState
import com.example.ui.theme.MonoFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeamScreen(
    state: MainUiState,
    onBack: () -> Unit,
    onRefreshTeam: () -> Unit,
    onEnsureInvite: (UserRole, Boolean) -> Unit,
    onUpdateRole: (String, UserRole) -> Unit,
    onUpdateDisplayName: (String, String) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var renamingMember by remember { mutableStateOf<GroupMember?>(null) }
    var showRegenConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        onRefreshTeam()
    }

    val sortedMembers = remember(state.members) {
        val roleOrder = mapOf(
            UserRole.OWNER to 0,
            UserRole.ADMIN to 1,
            UserRole.OPERATOR to 2,
            UserRole.VIEWER to 3
        )
        state.members.sortedWith(
            compareBy<GroupMember> { roleOrder[it.role] ?: 9 }
                .thenBy { it.resolvedName.lowercase() }
        )
    }

    // Strictly ONE invite code shown for the group
    val activeInvite = state.invitations.firstOrNull()
    var inviteRole by remember(activeInvite?.id, activeInvite?.role) {
        mutableStateOf(activeInvite?.role ?: UserRole.OPERATOR)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Team & Roles") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                },
                actions = {
                    IconButton(onClick = onRefreshTeam, modifier = Modifier.testTag("team_refresh_button")) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "Refresh team")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Single Group Invite Code Card
            item {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth().testTag("group_invite_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Group Invite Code",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (state.myRole.canManageTeam) {
                            Text(
                                text = "Share this single code so teammates can join ${state.activeGroup?.name ?: "your group"}. Any Owner, Admin, or Operator can update details or complete sessions.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (activeInvite != null) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = MaterialTheme.shapes.medium,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = activeInvite.inviteCode,
                                                style = MaterialTheme.typography.headlineSmall.copy(
                                                    fontFamily = MonoFontFamily,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = "Default role: ${activeInvite.role.displayLabel}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Row {
                                            IconButton(
                                                onClick = {
                                                    val clip = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                    clip.setPrimaryClip(ClipData.newPlainText("Group Invite Code", activeInvite.inviteCode))
                                                },
                                                modifier = Modifier.testTag("copy_invite_button")
                                            ) {
                                                Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy invite code")
                                            }
                                            IconButton(
                                                onClick = {
                                                    val share = Intent(Intent.ACTION_SEND).apply {
                                                        type = "text/plain"
                                                        putExtra(
                                                            Intent.EXTRA_TEXT,
                                                            "Join ${state.activeGroup?.name ?: "Mini Construction Zone"} as ${activeInvite.role.displayLabel}. Group invite code: ${activeInvite.inviteCode}"
                                                        )
                                                    }
                                                    context.startActivity(Intent.createChooser(share, "Share Group Invite Code"))
                                                },
                                                modifier = Modifier.testTag("share_invite_button")
                                            ) {
                                                Icon(Icons.Outlined.Share, contentDescription = "Share invite code")
                                            }
                                        }
                                    }
                                }
                            } else {
                                Text(
                                    text = "No active invite code yet. Tap below to create your group's invite code.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Text("Role for new members", style = MaterialTheme.typography.labelMedium)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(UserRole.OPERATOR, UserRole.ADMIN, UserRole.VIEWER).forEach { role ->
                                    FilterChip(
                                        selected = inviteRole == role,
                                        onClick = {
                                            inviteRole = role
                                            onEnsureInvite(role, false)
                                        },
                                        label = { Text(role.displayLabel) }
                                    )
                                }
                            }

                            if (activeInvite != null) {
                                OutlinedButton(
                                    onClick = { showRegenConfirm = true },
                                    modifier = Modifier.fillMaxWidth().testTag("regenerate_invite_button")
                                ) {
                                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Generate New Code (Replaces Current)")
                                }
                            } else {
                                Button(
                                    onClick = { onEnsureInvite(inviteRole, false) },
                                    modifier = Modifier.fillMaxWidth().testTag("create_invite_button")
                                ) {
                                    Text("Create Group Invite Code")
                                }
                            }
                        } else {
                            Text(
                                text = "Ask your group Owner or Admin for the group invite code to add new teammates.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // All Group Members Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.Group, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("All Group Members (${sortedMembers.size})", style = MaterialTheme.typography.titleLarge)
                }
            }

            if (sortedMembers.isEmpty()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Text(
                            text = "Loading team members… Tap refresh at the top right if needed.",
                            modifier = Modifier.padding(16.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(sortedMembers, key = { it.id }) { m ->
                    val isMe = m.userId == state.authSession?.userId
                    val canRename = isMe || state.myRole.canManageTeam
                    val initials = m.resolvedName
                        .split(" ")
                        .filter { it.isNotBlank() }
                        .take(2)
                        .joinToString("") { it.first().uppercaseChar().toString() }
                        .ifBlank { "M" }

                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(
                            width = if (isMe) 1.5.dp else 1.dp,
                            color = if (isMe) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("member_card_${m.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.secondaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = initials,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(m.resolvedName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            if (isMe) {
                                                Surface(
                                                    color = MaterialTheme.colorScheme.primaryContainer,
                                                    shape = MaterialTheme.shapes.extraSmall
                                                ) {
                                                    Text(
                                                        "You",
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                        if (m.email.isNotBlank()) {
                                            Text(
                                                m.email,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            m.role.description,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        color = if (m.role == UserRole.OWNER) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.secondaryContainer,
                                        shape = MaterialTheme.shapes.small
                                    ) {
                                        Text(
                                            m.role.displayLabel,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    if (canRename) {
                                        IconButton(
                                            onClick = { renamingMember = m },
                                            modifier = Modifier.testTag("rename_member_${m.id}")
                                        ) {
                                            Icon(
                                                Icons.Outlined.Edit,
                                                contentDescription = "Edit display name",
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            if (state.myRole == UserRole.OWNER && m.role != UserRole.OWNER) {
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(UserRole.ADMIN, UserRole.OPERATOR, UserRole.VIEWER).forEach { role ->
                                        FilterChip(
                                            selected = m.role == role,
                                            onClick = { onUpdateRole(m.id, role) },
                                            label = { Text(role.displayLabel) }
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

    if (renamingMember != null) {
        val target = renamingMember!!
        var newName by remember(target.id) { mutableStateOf(target.resolvedName) }
        AlertDialog(
            onDismissRequest = { renamingMember = null },
            title = { Text("Edit Member Name") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Proper Display Name") },
                    placeholder = { Text("e.g. Anil Kumar") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("rename_member_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateDisplayName(target.id, newName.trim())
                        renamingMember = null
                    },
                    enabled = newName.trim().length >= 2
                ) { Text("Save Name") }
            },
            dismissButton = {
                TextButton(onClick = { renamingMember = null }) { Text("Cancel") }
            }
        )
    }

    if (showRegenConfirm) {
        AlertDialog(
            onDismissRequest = { showRegenConfirm = false },
            title = { Text("Replace Invite Code?") },
            text = {
                Text("This will replace the current code with a brand new one. The old code will stop working immediately.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onEnsureInvite(inviteRole, true)
                        showRegenConfirm = false
                    }
                ) { Text("Generate New Code") }
            },
            dismissButton = {
                TextButton(onClick = { showRegenConfirm = false }) { Text("Cancel") }
            }
        )
    }
}
