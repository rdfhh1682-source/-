package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.MarkEmailRead
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppNotification
import com.example.data.NoteTargetType
import com.example.data.PersonalNote
import com.example.ui.components.EmptyStateView
import com.example.ui.components.NoteQuickDialog
import com.example.ui.components.StatusPill
import com.example.util.formatTimestampArabic

@Composable
fun NotesScreen(
    notes: List<PersonalNote>,
    onBack: () -> Unit,
    onSaveNote: (existingId: String?, targetType: NoteTargetType, targetId: String, targetTitle: String, noteText: String, favorite: Boolean) -> Unit,
    onDeleteNote: (String) -> Unit,
) {
    var activeTab by remember { mutableIntStateOf(0) } // 0 all, 1 favorites only
    var showAdd by remember { mutableStateOf(false) }
    var editingNote by remember { mutableStateOf<PersonalNote?>(null) }

    val displayed = remember(notes, activeTab) {
        if (activeTab == 1) notes.filter { it.favorite } else notes
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "رجوع") }
                        Column {
                            Text("المفضلة والملاحظات الخاصة", style = MaterialTheme.typography.titleLarge)
                            Text("مرئية لك وحدك ولا تظهر لبقية الأعضاء", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    TabRow(selectedTabIndex = activeTab) {
                        Tab(selected = activeTab == 0, onClick = { activeTab = 0 }, text = { Text("الكل (${notes.size})") })
                        Tab(selected = activeTab == 1, onClick = { activeTab = 1 }, text = { Text("المفضلة (${notes.count { it.favorite }})") })
                    }
                }
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAdd = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_note_fab"),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "ملاحظة جديدة")
            }
        },
    ) { padding ->
        if (displayed.isEmpty()) {
            EmptyStateView(
                icon = Icons.Outlined.BookmarkBorder,
                title = "لا توجد ملاحظات محفوظة",
                subtitle = "احفظ فوائدك وعلاماتك المرجعية من الأقسام والبحوث والمكتبة أو أنشئ ملاحظة مستقلة.",
                actionLabel = "إضافة ملاحظة",
                onAction = { showAdd = true },
                modifier = Modifier.padding(padding),
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(displayed, key = { it.id }) { note ->
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable { editingNote = note },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                                    Icon(
                                        if (note.favorite) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(note.targetTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                }
                                IconButton(onClick = { onDeleteNote(note.id) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف الملاحظة", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                                }
                            }
                            if (note.noteText.isNotBlank()) {
                                Text(note.noteText, style = MaterialTheme.typography.bodyMedium)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                StatusPill(note.targetTypeEnum.arabicLabel, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer)
                                Text(formatTimestampArabic(note.updatedAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }

    if (showAdd) {
        NoteQuickDialog(
            targetTitle = "ملاحظة بحثية مستقلة",
            initialFavorite = false,
            onDismiss = { showAdd = false },
            onSave = { text, fav ->
                onSaveNote(null, NoteTargetType.GENERAL, "", text.lineSequence().firstOrNull()?.take(60)?.ifBlank { "ملاحظة علمية" } ?: "ملاحظة علمية", text, fav)
                showAdd = false
            },
        )
    }

    editingNote?.let { note ->
        NoteQuickDialog(
            targetTitle = note.targetTitle,
            initialNote = note.noteText,
            initialFavorite = note.favorite,
            onDismiss = { editingNote = null },
            onSave = { text, fav ->
                onSaveNote(note.id, note.targetTypeEnum, note.targetId, note.targetTitle, text, fav)
                editingNote = null
            },
        )
    }
}

@Composable
fun NotificationsScreen(
    notifications: List<AppNotification>,
    onBack: () -> Unit,
    onMarkRead: (String) -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "رجوع") }
                    Column {
                        Text("مركز الإشعارات", style = MaterialTheme.typography.titleLarge)
                        Text("${notifications.count { !it.readFlag }} غير مقروء من أصل ${notifications.size}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        },
    ) { padding ->
        if (notifications.isEmpty()) {
            EmptyStateView(
                icon = Icons.Outlined.Notifications,
                title = "لا توجد إشعارات حالياً",
                subtitle = "ستصلك هنا تنبيهات مراجعة البحوث وحالة العضوية وتحديثات الإدارة.",
                modifier = Modifier.padding(padding),
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(notifications, key = { it.id }) { n ->
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable { if (!n.readFlag) onMarkRead(n.id) },
                        colors = CardDefaults.cardColors(
                            containerColor = if (!n.readFlag) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                            else MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (!n.readFlag) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                            else MaterialTheme.colorScheme.outlineVariant
                        ),
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(
                                if (n.readFlag) Icons.Outlined.MarkEmailRead else Icons.Outlined.Notifications,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(n.title, style = MaterialTheme.typography.titleSmall, fontWeight = if (!n.readFlag) FontWeight.Bold else FontWeight.Medium)
                                Text(n.body, style = MaterialTheme.typography.bodySmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    StatusPill(n.notifTypeEnum.arabicLabel, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer)
                                    Spacer(Modifier.width(4.dp))
                                    Text(formatTimestampArabic(n.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
