package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ContentVisibility
import com.example.data.MemberProfile
import com.example.data.NodeType
import com.example.data.NoteTargetType
import com.example.data.RevisionEntry
import com.example.data.SectionNode
import com.example.data.UiState
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ExportActionsBar
import com.example.ui.components.NoteQuickDialog
import com.example.ui.components.RevisionHistoryDialog
import com.example.ui.components.StatusPill
import com.example.ui.theme.ManhajDarkSectionTheme
import com.example.util.ExportableDocument
import com.example.util.copyToClipboard
import com.example.util.formatTimestampArabic

@Composable
fun SectionsScreen(
    profile: MemberProfile,
    allSections: List<SectionNode>,
    revisionsState: UiState<List<RevisionEntry>>,
    isBusy: Boolean,
    initialNodeId: String? = null,
    onBack: () -> Unit,
    onSaveNode: (
        existingId: String?, parentId: String, title: String, content: String,
        referencesText: String, nodeType: NodeType, visibility: ContentVisibility,
        sortOrder: Long, attachmentLabels: List<String>, changeSummary: String, onDone: () -> Unit,
    ) -> Unit,
    onSoftDelete: (SectionNode, Boolean) -> Unit,
    onPermanentDelete: (SectionNode) -> Unit,
    onLoadRevisions: (String) -> Unit,
    onSaveNote: (NoteTargetType, String, String, String, Boolean) -> Unit,
) {
    ManhajDarkSectionTheme {
        var currentParentId by remember { mutableStateOf("") }
        var readingNode by remember(initialNodeId, allSections) {
            mutableStateOf(if (initialNodeId != null) allSections.firstOrNull { it.id == initialNodeId } else null)
        }
        var editingNode by remember { mutableStateOf<SectionNode?>(null) }
        var showCreateDialog by remember { mutableStateOf(false) }
        var showRevisionsFor by remember { mutableStateOf<SectionNode?>(null) }
        var noteTarget by remember { mutableStateOf<SectionNode?>(null) }
        var activeTab by remember { mutableIntStateOf(0) } // 0 = tree, 1 = recycle bin (for admins)

        val liveNodes = remember(allSections) { allSections.filter { !it.softDeleted } }
        val trashNodes = remember(allSections) { allSections.filter { it.softDeleted } }

        val breadcrumbChain = remember(currentParentId, liveNodes) {
            val chain = mutableListOf<SectionNode>()
            var cursor = currentParentId
            val visited = mutableSetOf<String>()
            while (cursor.isNotBlank() && visited.add(cursor)) {
                val found = liveNodes.firstOrNull { it.id == cursor } ?: break
                chain.add(0, found)
                cursor = found.parentId
            }
            chain
        }

        BackHandler(enabled = readingNode != null || currentParentId.isNotBlank()) {
            when {
                readingNode != null -> readingNode = null
                currentParentId.isNotBlank() -> {
                    currentParentId = liveNodes.firstOrNull { it.id == currentParentId }?.parentId.orEmpty()
                }
            }
        }

        if (readingNode != null) {
            val current = liveNodes.firstOrNull { it.id == readingNode!!.id } ?: readingNode!!
            SectionNodeReaderScreen(
                node = current,
                profile = profile,
                childCount = liveNodes.count { it.parentId == current.id },
                onBack = { readingNode = null },
                onOpenChildren = {
                    currentParentId = current.id
                    readingNode = null
                },
                onEdit = {
                    editingNode = current
                    showCreateDialog = true
                },
                onHistory = {
                    onLoadRevisions(current.id)
                    showRevisionsFor = current
                },
                onBookmark = { noteTarget = current },
                onTrash = {
                    onSoftDelete(current, true)
                    readingNode = null
                },
            )
        } else {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                topBar = {
                    Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = {
                                        if (currentParentId.isNotBlank()) {
                                            currentParentId = liveNodes.firstOrNull { it.id == currentParentId }?.parentId.orEmpty()
                                        } else onBack()
                                    }) {
                                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "رجوع")
                                    }
                                    Column {
                                        Text("الأقسام والخانات", style = MaterialTheme.typography.titleLarge)
                                        Text(
                                            if (profile.canCreateOrEditSections) "وضع الإشراف والتحرير (داكن)" else "وضع القراءة والنسخ فقط (داكن)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }
                            if (profile.canSoftDeleteSections) {
                                TabRow(selectedTabIndex = activeTab, containerColor = MaterialTheme.colorScheme.surface) {
                                    Tab(
                                        selected = activeTab == 0,
                                        onClick = { activeTab = 0 },
                                        text = { Text("الشجرة العلمية (${liveNodes.size})") },
                                    )
                                    Tab(
                                        selected = activeTab == 1,
                                        onClick = { activeTab = 1 },
                                        text = { Text("سلة المحذوفات (${trashNodes.size})") },
                                    )
                                }
                            }
                        }
                    }
                },
                floatingActionButton = {
                    if (profile.canCreateOrEditSections && activeTab == 0) {
                        FloatingActionButton(
                            onClick = {
                                editingNode = null
                                showCreateDialog = true
                            },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("add_section_fab"),
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = "إنشاء قسم أو خانة")
                        }
                    }
                },
            ) { padding ->
                if (activeTab == 1) {
                    if (trashNodes.isEmpty()) {
                        EmptyStateView(
                            icon = Icons.Outlined.RestoreFromTrash,
                            title = "سلة المحذوفات فارغة",
                            subtitle = "تُحفظ العناصر المحذوفة مؤقتاً وفق المدة المحددة من المدير العام قبل حذفها نهائياً.",
                            modifier = Modifier.padding(padding),
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize().padding(padding),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(trashNodes, key = { it.id }) { node ->
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(node.title, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "${node.typeEnum.arabicLabel} • ${formatTimestampArabic(node.updatedAt)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(onClick = { onSoftDelete(node, false) }) {
                                                Icon(Icons.Outlined.RestoreFromTrash, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("استعادة")
                                            }
                                            if (profile.isAdmin) {
                                                TextButton(onClick = { onPermanentDelete(node) }) {
                                                    Text("حذف نهائي", color = MaterialTheme.colorScheme.error)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    val children = remember(currentParentId, liveNodes) {
                        liveNodes.filter { it.parentId == currentParentId }
                            .sortedWith(compareBy<SectionNode> { if (it.typeEnum == NodeType.SECTION) 0 else 1 }.thenBy { it.sortOrder }.thenBy { it.title })
                    }

                    Column(modifier = Modifier.fillMaxSize().padding(padding)) {
                        // Breadcrumb strip
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                "الرئيسية",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (currentParentId.isBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.clickable { currentParentId = "" }.padding(horizontal = 6.dp, vertical = 4.dp),
                            )
                            breadcrumbChain.forEach { crumb ->
                                Icon(Icons.Outlined.ChevronLeft, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    crumb.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (crumb.id == currentParentId) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.clickable { currentParentId = crumb.id }.padding(horizontal = 6.dp, vertical = 4.dp),
                                )
                            }
                        }

                        if (children.isEmpty()) {
                            EmptyStateView(
                                icon = Icons.Outlined.AccountTree,
                                title = if (currentParentId.isBlank()) "لا توجد أقسام رئيسية بعد" else "هذا القسم فارغ حالياً",
                                subtitle = if (profile.canCreateOrEditSections)
                                    "استخدم زر الإضافة لإنشاء قسم فرعي أو خانة علمية جديدة ولصق البحوث والنصوص داخلها."
                                else
                                    "سيظهر هنا المحتوى العلمي بمجرد إضافته واعتماده من المشرفين.",
                                actionLabel = if (profile.canCreateOrEditSections) "إنشاء خانة جديدة" else null,
                                onAction = if (profile.canCreateOrEditSections) ({
                                    editingNode = null
                                    showCreateDialog = true
                                }) else null,
                            )
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                items(children, key = { it.id }) { node ->
                                    val subCount = liveNodes.count { it.parentId == node.id }
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                if (node.typeEnum == NodeType.SECTION && node.content.isBlank()) {
                                                    currentParentId = node.id
                                                } else {
                                                    readingNode = node
                                                }
                                            }
                                            .testTag("section_item_${node.id}"),
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(
                                            1.dp,
                                            if (node.typeEnum == NodeType.SECTION)
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                                            else MaterialTheme.colorScheme.outline
                                        ),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .background(
                                                        if (node.typeEnum == NodeType.SECTION)
                                                            MaterialTheme.colorScheme.primaryContainer
                                                        else MaterialTheme.colorScheme.surfaceVariant,
                                                        RoundedCornerShape(12.dp),
                                                    ),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    if (node.typeEnum == NodeType.SECTION) Icons.Outlined.Folder else Icons.Outlined.Description,
                                                    contentDescription = null,
                                                    tint = if (node.typeEnum == NodeType.SECTION)
                                                        MaterialTheme.colorScheme.primary
                                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    Text(
                                                        node.title,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f, fill = false),
                                                    )
                                                    if (node.visibilityEnum != ContentVisibility.PUBLIC) {
                                                        Icon(Icons.Outlined.VisibilityOff, contentDescription = "مقيّد", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.tertiary)
                                                    }
                                                }
                                                Text(
                                                    buildString {
                                                        append(node.typeEnum.arabicLabel)
                                                        if (subCount > 0) append(" • $subCount فرعي")
                                                        if (node.attachmentLabels.isNotEmpty()) append(" • ${node.attachmentLabels.size} مرفق")
                                                        append(" • إصدار ${node.versionCount}")
                                                    },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            if (node.typeEnum == NodeType.SECTION) {
                                                IconButton(onClick = { currentParentId = node.id }) {
                                                    Icon(Icons.Outlined.ChevronLeft, contentDescription = "فتح القسم الفرعي")
                                                }
                                            } else {
                                                Icon(Icons.Outlined.ChevronLeft, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    }
                                }
                                item { Spacer(Modifier.height(72.dp)) }
                            }
                        }
                    }
                }
            }
        }

        if (showCreateDialog) {
            SectionEditorDialog(
                existing = editingNode,
                defaultParentId = currentParentId,
                allSections = liveNodes,
                isBusy = isBusy,
                onDismiss = { showCreateDialog = false },
                onSave = { parentId, title, content, refs, type, vis, sortOrder, attachments, summary ->
                    onSaveNode(
                        editingNode?.id, parentId, title, content, refs, type, vis,
                        sortOrder, attachments, summary
                    ) {
                        showCreateDialog = false
                    }
                },
            )
        }

        showRevisionsFor?.let { target ->
            RevisionHistoryDialog(
                docTitle = target.title,
                currentContent = target.content,
                revisionsState = revisionsState,
                canRestore = profile.canCreateOrEditSections,
                onDismiss = { showRevisionsFor = null },
                onRestore = { rev ->
                    onSaveNode(
                        target.id, target.parentId, rev.title, rev.content, rev.referencesText,
                        target.typeEnum, target.visibilityEnum, target.sortOrder,
                        target.attachmentLabels, "استعادة النسخة #${rev.versionNumber}"
                    ) {}
                },
            )
        }

        noteTarget?.let { target ->
            NoteQuickDialog(
                targetTitle = target.title,
                onDismiss = { noteTarget = null },
                onSave = { text, fav ->
                    onSaveNote(NoteTargetType.SECTION, target.id, target.title, text, fav)
                    noteTarget = null
                },
            )
        }
    }
}

@Composable
private fun SectionNodeReaderScreen(
    node: SectionNode,
    profile: MemberProfile,
    childCount: Int,
    onBack: () -> Unit,
    onOpenChildren: () -> Unit,
    onEdit: () -> Unit,
    onHistory: () -> Unit,
    onBookmark: () -> Unit,
    onTrash: () -> Unit,
) {
    val context = LocalContext.current
    val exportDoc = remember(node) {
        ExportableDocument(
            title = node.title,
            author = node.authorName,
            category = node.typeEnum.arabicLabel,
            body = node.content,
            referencesText = node.referencesText,
            dateLabel = formatTimestampArabic(node.updatedAt),
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "رجوع")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBookmark) {
                            Icon(Icons.Outlined.BookmarkBorder, contentDescription = "مفضلة وملاحظة")
                        }
                        IconButton(onClick = onHistory) {
                            Icon(Icons.Outlined.History, contentDescription = "سجل التعديلات")
                        }
                        if (profile.canCreateOrEditSections) {
                            IconButton(onClick = onEdit, modifier = Modifier.testTag("edit_section_button")) {
                                Icon(Icons.Outlined.Edit, contentDescription = "تحرير الخانة")
                            }
                        }
                        if (profile.canSoftDeleteSections) {
                            IconButton(onClick = onTrash) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "نقل لسلة المحذوفات", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                StatusPill(node.typeEnum.arabicLabel, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer)
                StatusPill("إصدار ${node.versionCount}", MaterialTheme.colorScheme.onSurfaceVariant, MaterialTheme.colorScheme.surfaceVariant)
                StatusPill(node.visibilityEnum.arabicLabel, MaterialTheme.colorScheme.onSurfaceVariant, MaterialTheme.colorScheme.surfaceVariant)
            }

            Text(node.title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(
                "بواسطة: ${node.authorName} • آخر تحديث: ${formatTimestampArabic(node.updatedAt)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            ExportActionsBar(exportDoc)

            if (childCount > 0 || node.typeEnum == NodeType.SECTION) {
                OutlinedButton(onClick = onOpenChildren, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.Folder, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("استعراض الخانات الفرعية ($childCount)")
                }
            }

            HorizontalDivider()

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = node.content.ifBlank { "لا يوجد متن نصي مضاف داخل هذه الخانة بعد." },
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(16.dp),
                )
            }

            if (node.referencesText.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("المصادر والحواشي الموثّقة", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        Text(node.referencesText, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            if (node.attachmentLabels.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("المرفقات (${node.attachmentLabels.size})", style = MaterialTheme.typography.titleSmall)
                    node.attachmentLabels.forEach { label ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth().clickable { copyToClipboard(context, "اسم المرفق", label) },
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Outlined.AttachFile, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                Icon(Icons.Outlined.ContentCopy, contentDescription = "نسخ الاسم", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            Text(
                "ملاحظة: المحتوى العلمي للقراءة والنسخ والتصدير فقط دون تعليقات.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SectionEditorDialog(
    existing: SectionNode?,
    defaultParentId: String,
    allSections: List<SectionNode>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        parentId: String, title: String, content: String, refs: String,
        nodeType: NodeType, vis: ContentVisibility, sortOrder: Long,
        attachments: List<String>, summary: String,
    ) -> Unit,
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var content by remember { mutableStateOf(existing?.content.orEmpty()) }
    var refs by remember { mutableStateOf(existing?.referencesText.orEmpty()) }
    var nodeType by remember { mutableStateOf(existing?.typeEnum ?: NodeType.NODE) }
    var visibility by remember { mutableStateOf(existing?.visibilityEnum ?: ContentVisibility.PUBLIC) }
    var parentId by remember { mutableStateOf(existing?.parentId ?: defaultParentId) }
    var sortText by remember { mutableStateOf((existing?.sortOrder ?: 0L).toString()) }
    var changeSummary by remember { mutableStateOf("") }
    val attachments = remember { mutableStateListOf<String>().apply { addAll(existing?.attachmentLabels.orEmpty()) } }

    val docPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val name = context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                val idx = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && c.moveToFirst()) c.getString(idx) else null
            } ?: uri.lastPathSegment ?: "مرفق علمي"
            if (attachments.size < 20) attachments.add(name)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "إنشاء قسم أو خانة جديدة" else "تحرير القسم / الخانة") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NodeType.entries.forEach { t ->
                        FilterChip(
                            selected = nodeType == t,
                            onClick = { nodeType = t },
                            label = { Text(t.arabicLabel) },
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان الخانة / القسم *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("section_title_input"),
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("النص أو لصق البحث كاملاً") },
                    minLines = 5,
                    maxLines = 10,
                    modifier = Modifier.fillMaxWidth().testTag("section_content_input"),
                )
                OutlinedTextField(
                    value = refs,
                    onValueChange = { refs = it },
                    label = { Text("المصادر والحواشي (أسفل النص)") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("الخصوصية والظهور:", style = MaterialTheme.typography.labelLarge)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ContentVisibility.entries.forEach { v ->
                        FilterChip(selected = visibility == v, onClick = { visibility = v }, label = { Text(v.arabicLabel, style = MaterialTheme.typography.labelSmall) })
                    }
                }
                OutlinedTextField(
                    value = sortText,
                    onValueChange = { sortText = it.filter(Char::isDigit) },
                    label = { Text("ترتيب العرض (رقم)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (allSections.any { it.id != existing?.id }) {
                    Text("القسم الأب (لنقل الخانة):", style = MaterialTheme.typography.labelLarge)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = parentId.isBlank(), onClick = { parentId = "" }, label = { Text("جذر رئيسي") })
                        allSections.filter { it.id != existing?.id && it.typeEnum == NodeType.SECTION }.take(12).forEach { sec ->
                            FilterChip(selected = parentId == sec.id, onClick = { parentId = sec.id }, label = { Text(sec.title.take(18)) })
                        }
                    }
                }
                OutlinedButton(onClick = { docPicker.launch(arrayOf("*/*")) }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("إرفاق ملف (PDF, Word, Excel, وسائط...)")
                }
                if (attachments.isNotEmpty()) {
                    attachments.forEachIndexed { i, label ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text(label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            TextButton(onClick = { attachments.removeAt(i) }) { Text("إزالة", color = MaterialTheme.colorScheme.error) }
                        }
                    }
                }
                if (existing != null) {
                    OutlinedTextField(
                        value = changeSummary,
                        onValueChange = { changeSummary = it },
                        label = { Text("ملخص التعديل (لسجل النسخ)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        parentId, title, content, refs, nodeType, visibility,
                        sortText.toLongOrNull() ?: 0L, attachments.toList(), changeSummary
                    )
                },
                enabled = !isBusy && title.isNotBlank(),
                modifier = Modifier.testTag("save_section_button"),
            ) {
                Text(if (existing == null) "إنشاء" else "حفظ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        },
    )
}
