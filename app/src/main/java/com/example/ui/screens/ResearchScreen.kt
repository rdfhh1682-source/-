package com.example.ui.screens

import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.MemberProfile
import com.example.data.NoteTargetType
import com.example.data.ResearchPaper
import com.example.data.ResearchStatus
import com.example.data.ResearchTemplate
import com.example.data.ResearchVisibility
import com.example.data.RevisionEntry
import com.example.data.UiState
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ExportActionsBar
import com.example.ui.components.NoteQuickDialog
import com.example.ui.components.ResearchStatusBadge
import com.example.ui.components.RevisionHistoryDialog
import com.example.ui.components.StatusPill
import com.example.ui.theme.ManhajDarkSectionTheme
import com.example.util.ExportableDocument
import com.example.util.formatTimestampArabic

@Composable
fun ResearchScreen(
    profile: MemberProfile,
    myPapers: List<ResearchPaper>,
    publishedPapers: List<ResearchPaper>,
    sharedPapers: List<ResearchPaper>,
    directoryMembers: List<MemberProfile>,
    revisionsState: UiState<List<RevisionEntry>>,
    isBusy: Boolean,
    initialPaperId: String? = null,
    onBack: () -> Unit,
    onSavePaper: (
        existingId: String?, title: String, abstractText: String, body: String,
        referencesText: String, template: ResearchTemplate, category: String,
        visibility: ResearchVisibility, sharedWithUids: List<String>,
        attachmentLabels: List<String>, submitForReview: Boolean,
        changeSummary: String, onDone: () -> Unit,
    ) -> Unit,
    onDeletePaper: (ResearchPaper) -> Unit,
    onReviewPaper: (ResearchPaper, ResearchStatus, String) -> Unit,
    onLoadRevisions: (String) -> Unit,
    onSaveNote: (NoteTargetType, String, String, String, Boolean) -> Unit,
) {
    ManhajDarkSectionTheme {
        val allKnown = remember(myPapers, publishedPapers, sharedPapers) {
            (myPapers + publishedPapers + sharedPapers).distinctBy { it.id }
        }
        var activeTab by remember { mutableIntStateOf(0) }
        var readingPaper by remember(initialPaperId, allKnown) {
            mutableStateOf(if (initialPaperId != null) allKnown.firstOrNull { it.id == initialPaperId } else null)
        }
        var editingPaper by remember { mutableStateOf<ResearchPaper?>(null) }
        var chosenTemplate by remember { mutableStateOf<ResearchTemplate?>(null) }
        var showTemplatePicker by remember { mutableStateOf(false) }
        var showEditor by remember { mutableStateOf(false) }
        var showRevisionsFor by remember { mutableStateOf<ResearchPaper?>(null) }
        var noteTarget by remember { mutableStateOf<ResearchPaper?>(null) }

        BackHandler(enabled = readingPaper != null || showEditor) {
            when {
                showEditor -> showEditor = false
                readingPaper != null -> readingPaper = null
            }
        }

        when {
            showEditor -> {
                ResearchEditorScreen(
                    existing = editingPaper,
                    template = chosenTemplate ?: editingPaper?.templateEnum ?: ResearchTemplate.ACADEMIC_PAPER,
                    directoryMembers = directoryMembers.filter { it.userId != profile.userId },
                    isBusy = isBusy,
                    onCancel = { showEditor = false },
                    onSave = { title, abs, body, refs, tmpl, cat, vis, shared, atts, submit, summary ->
                        onSavePaper(editingPaper?.id, title, abs, body, refs, tmpl, cat, vis, shared, atts, submit, summary) {
                            showEditor = false
                            readingPaper = null
                        }
                    },
                )
            }
            readingPaper != null -> {
                val current = allKnown.firstOrNull { it.id == readingPaper!!.id } ?: readingPaper!!
                ResearchReaderScreen(
                    paper = current,
                    profile = profile,
                    onBack = { readingPaper = null },
                    onEdit = {
                        editingPaper = current
                        chosenTemplate = current.templateEnum
                        showEditor = true
                    },
                    onHistory = {
                        onLoadRevisions(current.id)
                        showRevisionsFor = current
                    },
                    onBookmark = { noteTarget = current },
                    onDelete = {
                        onDeletePaper(current)
                        readingPaper = null
                    },
                    onReview = { status, note ->
                        onReviewPaper(current, status, note)
                    },
                )
            }
            else -> {
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    topBar = {
                        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    IconButton(onClick = onBack) {
                                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "رجوع")
                                    }
                                    Column {
                                        Text("البحوث ودفاتر الاستدلال", style = MaterialTheme.typography.titleLarge)
                                        Text("العمل فردي • النشر بعد موافقة الإدارة • قراءة بدون تعليقات", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                                TabRow(selectedTabIndex = activeTab, containerColor = MaterialTheme.colorScheme.surface) {
                                    Tab(selected = activeTab == 0, onClick = { activeTab = 0 }, text = { Text("المنشورة (${publishedPapers.count { it.statusEnum == ResearchStatus.PUBLISHED && !it.softDeleted }})") })
                                    Tab(selected = activeTab == 1, onClick = { activeTab = 1 }, text = { Text("بحوثي (${myPapers.size})") })
                                    Tab(selected = activeTab == 2, onClick = { activeTab = 2 }, text = { Text("المشارَكة (${sharedPapers.size})") })
                                }
                            }
                        }
                    },
                    floatingActionButton = {
                        FloatingActionButton(
                            onClick = {
                                editingPaper = null
                                showTemplatePicker = true
                            },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("new_research_fab"),
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = "بحث جديد")
                        }
                    },
                ) { padding ->
                    val list = when (activeTab) {
                        0 -> publishedPapers.filter { it.statusEnum == ResearchStatus.PUBLISHED && !it.softDeleted }
                        1 -> myPapers.filter { !it.softDeleted }
                        else -> sharedPapers.filter { !it.softDeleted }
                    }
                    if (list.isEmpty()) {
                        EmptyStateView(
                            icon = Icons.Outlined.EditNote,
                            title = when (activeTab) {
                                0 -> "لا توجد بحوث منشورة بعد"
                                1 -> "لم تبدأ بكتابة بحث بعد"
                                else -> "لا توجد بحوث مشاركة معك حالياً"
                            },
                            subtitle = "استخدم المحرر الأكاديمي مع القوالب الجاهزة وتوثيق المصادر أسفل النص.",
                            actionLabel = "إنشاء بحث أو دفتر استدلال",
                            onAction = {
                                editingPaper = null
                                showTemplatePicker = true
                            },
                            modifier = Modifier.padding(padding),
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize().padding(padding),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(list, key = { it.id }) { paper ->
                                Card(
                                    modifier = Modifier.fillMaxWidth().clickable { readingPaper = paper },
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                paper.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            ResearchStatusBadge(paper.statusEnum, darkSurface = true)
                                        }
                                        if (paper.abstractText.isNotBlank()) {
                                            Text(
                                                paper.abstractText,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Text(
                                            "${paper.authorName} • ${paper.templateEnum.arabicLabel} • ${paper.category} • إصدار ${paper.versionCount}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                            item { Spacer(Modifier.height(72.dp)) }
                        }
                    }
                }
            }
        }

        if (showTemplatePicker) {
            AlertDialog(
                onDismissRequest = { showTemplatePicker = false },
                title = { Text("اختر قالباً أكاديمياً") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                        ResearchTemplate.entries.forEach { tmpl ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth().clickable {
                                    chosenTemplate = tmpl
                                    showTemplatePicker = false
                                    showEditor = true
                                },
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(tmpl.arabicLabel, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                    Text(tmpl.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { showTemplatePicker = false }) { Text("إلغاء") } },
            )
        }

        showRevisionsFor?.let { target ->
            RevisionHistoryDialog(
                docTitle = target.title,
                currentContent = target.body,
                revisionsState = revisionsState,
                canRestore = target.authorId == profile.userId || profile.isAdmin,
                onDismiss = { showRevisionsFor = null },
                onRestore = { rev ->
                    onSavePaper(
                        target.id, rev.title, target.abstractText, rev.content, rev.referencesText,
                        target.templateEnum, target.category, target.visibilityEnum,
                        target.sharedWithUids, target.attachmentLabels, false,
                        "استعادة النسخة #${rev.versionNumber}"
                    ) {}
                },
            )
        }

        noteTarget?.let { target ->
            NoteQuickDialog(
                targetTitle = target.title,
                onDismiss = { noteTarget = null },
                onSave = { text, fav ->
                    onSaveNote(NoteTargetType.RESEARCH, target.id, target.title, text, fav)
                    noteTarget = null
                },
            )
        }
    }
}

@Composable
private fun ResearchReaderScreen(
    paper: ResearchPaper,
    profile: MemberProfile,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onHistory: () -> Unit,
    onBookmark: () -> Unit,
    onDelete: () -> Unit,
    onReview: (ResearchStatus, String) -> Unit,
) {
    var reviewNote by remember { mutableStateOf(paper.reviewNote) }
    val exportDoc = remember(paper) {
        ExportableDocument(
            title = paper.title,
            author = paper.authorName,
            category = "${paper.category} — ${paper.templateEnum.arabicLabel}",
            abstractText = paper.abstractText,
            body = paper.body,
            referencesText = paper.referencesText,
            dateLabel = formatTimestampArabic(paper.updatedAt),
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
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "رجوع") }
                    Row {
                        IconButton(onClick = onBookmark) { Icon(Icons.Outlined.BookmarkBorder, contentDescription = "مفضلة وملاحظة") }
                        IconButton(onClick = onHistory) { Icon(Icons.Outlined.History, contentDescription = "سجل التعديلات") }
                        if (paper.authorId == profile.userId || profile.isAdmin) {
                            IconButton(onClick = onEdit) { Icon(Icons.Outlined.Edit, contentDescription = "تحرير") }
                            IconButton(onClick = onDelete) { Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error) }
                        }
                    }
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                ResearchStatusBadge(paper.statusEnum, darkSurface = true)
                StatusPill(paper.templateEnum.arabicLabel, MaterialTheme.colorScheme.onSurfaceVariant, MaterialTheme.colorScheme.surfaceVariant)
                StatusPill(paper.visibilityEnum.arabicLabel, MaterialTheme.colorScheme.onSurfaceVariant, MaterialTheme.colorScheme.surfaceVariant)
            }
            Text(paper.title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text("الباحث: ${paper.authorName} • التصنيف: ${paper.category} • إصدار ${paper.versionCount}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            ExportActionsBar(exportDoc)

            if (paper.abstractText.isNotBlank()) {
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("ملخص البحث", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        Text(paper.abstractText, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            HorizontalDivider()

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(paper.body.ifBlank { "لا يوجد متن نصي بعد." }, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(16.dp))
            }

            if (paper.referencesText.isNotBlank()) {
                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("المصادر والحواشي الموثّقة", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        Text(paper.referencesText, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            if (paper.attachmentLabels.isNotEmpty()) {
                Text("المرفقات: ${paper.attachmentLabels.joinToString(" • ")}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            if (paper.reviewNote.isNotBlank()) {
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("ملاحظة لجنة المراجعة", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text(paper.reviewNote, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            if (profile.canReview && paper.statusEnum == ResearchStatus.PENDING_REVIEW) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("قرار مراجعة النشر (المدير العام والمشرفون)", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        OutlinedTextField(
                            value = reviewNote,
                            onValueChange = { reviewNote = it },
                            label = { Text("ملاحظات المراجع للباحث") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { onReview(ResearchStatus.PUBLISHED, reviewNote) }, modifier = Modifier.weight(1f)) { Text("اعتماد ونشر") }
                            OutlinedButton(onClick = { onReview(ResearchStatus.NEEDS_REVISION, reviewNote) }, modifier = Modifier.weight(1f)) { Text("طلب تعديل") }
                        }
                        TextButton(onClick = { onReview(ResearchStatus.REJECTED, reviewNote) }, modifier = Modifier.align(Alignment.End)) {
                            Text("رفض النشر", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
            Text("لا توجد تعليقات على البحوث؛ هذه الواجهة للقراءة المنهجية والتوثيق فقط.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ResearchEditorScreen(
    existing: ResearchPaper?,
    template: ResearchTemplate,
    directoryMembers: List<MemberProfile>,
    isBusy: Boolean,
    onCancel: () -> Unit,
    onSave: (
        title: String, abs: String, body: String, refs: String,
        tmpl: ResearchTemplate, category: String, vis: ResearchVisibility,
        shared: List<String>, attachments: List<String>, submit: Boolean, summary: String,
    ) -> Unit,
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var abstractText by remember { mutableStateOf(existing?.abstractText.orEmpty()) }
    var body by remember { mutableStateOf(existing?.body ?: template.starterBody) }
    var refs by remember { mutableStateOf(existing?.referencesText.orEmpty()) }
    var category by remember { mutableStateOf(existing?.category ?: "أصول ومنهجية") }
    var visibility by remember { mutableStateOf(existing?.visibilityEnum ?: ResearchVisibility.PRIVATE) }
    var changeSummary by remember { mutableStateOf("") }
    var showShareDialog by remember { mutableStateOf(false) }
    val sharedUids = remember { mutableStateListOf<String>().apply { addAll(existing?.sharedWithUids.orEmpty()) } }
    val attachments = remember { mutableStateListOf<String>().apply { addAll(existing?.attachmentLabels.orEmpty()) } }

    val docPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val name = context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && c.moveToFirst()) c.getString(idx) else null
            } ?: uri.lastPathSegment ?: "مرفق"
            if (attachments.size < 20) attachments.add(name)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onCancel) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "رجوع") }
                        Column {
                            Text(if (existing == null) "محرر بحث جديد" else "تحرير البحث", style = MaterialTheme.typography.titleLarge)
                            Text(template.arabicLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("عنوان البحث / دفتر الاستدلال *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("research_title_input"),
            )
            OutlinedTextField(
                value = category,
                onValueChange = { category = it },
                label = { Text("التصنيف العلمي") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = abstractText,
                onValueChange = { abstractText = it },
                label = { Text("الملخص الموجز") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = body,
                onValueChange = { body = it },
                label = { Text("متن البحث / الاستدلالات") },
                minLines = 8,
                maxLines = 20,
                modifier = Modifier.fillMaxWidth().testTag("research_body_input"),
            )
            OutlinedTextField(
                value = refs,
                onValueChange = { refs = it },
                label = { Text("توثيق المصادر والحواشي يدوياً أسفل النص") },
                placeholder = { Text("1. اسم الكتاب، المؤلف، الجزء/الصفحة، دار النشر...") },
                minLines = 3,
                maxLines = 8,
                modifier = Modifier.fillMaxWidth().testTag("research_refs_input"),
            )

            Text("إعداد الخصوصية والمشاركة:", style = MaterialTheme.typography.labelLarge)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ResearchVisibility.entries.forEach { v ->
                    FilterChip(selected = visibility == v, onClick = { visibility = v }, label = { Text(v.arabicLabel) })
                }
            }
            if (visibility == ResearchVisibility.SHARED) {
                OutlinedButton(onClick = { showShareDialog = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.PeopleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("تحديد الأعضاء المشاركين (${sharedUids.size})")
                }
            }
            OutlinedButton(onClick = { docPicker.launch(arrayOf("*/*")) }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Outlined.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("إرفاق ملف (PDF, Word, Excel, صورة, صوت, فيديو, نص)")
            }
            if (attachments.isNotEmpty()) {
                attachments.forEachIndexed { idx, label ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        TextButton(onClick = { attachments.removeAt(idx) }) { Text("حذف", color = MaterialTheme.colorScheme.error) }
                    }
                }
            }
            if (existing != null) {
                OutlinedTextField(
                    value = changeSummary,
                    onValueChange = { changeSummary = it },
                    label = { Text("وصف موجز للنسخة الحالية") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { onSave(title, abstractText, body, refs, template, category, visibility, sharedUids.toList(), attachments.toList(), false, changeSummary) },
                    enabled = !isBusy && title.isNotBlank(),
                    modifier = Modifier.weight(1f).height(50.dp).testTag("save_research_draft_button"),
                ) { Text("حفظ مسودة") }
                Button(
                    onClick = { onSave(title, abstractText, body, refs, template, category, visibility, sharedUids.toList(), attachments.toList(), true, changeSummary) },
                    enabled = !isBusy && title.isNotBlank(),
                    modifier = Modifier.weight(1f).height(50.dp).testTag("submit_research_review_button"),
                ) {
                    Icon(Icons.Outlined.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("طلب نشر")
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showShareDialog) {
        AlertDialog(
            onDismissRequest = { showShareDialog = false },
            title = { Text("مشاركة البحث مع أفراد محددين") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    if (directoryMembers.isEmpty()) {
                        Text("لا يوجد أعضاء آخرون ظاهرون في الدليل حالياً.")
                    } else {
                        directoryMembers.forEach { m ->
                            val checked = m.userId in sharedUids
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable {
                                    if (checked) sharedUids.remove(m.userId) else sharedUids.add(m.userId)
                                }.padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(checked = checked, onCheckedChange = { if (it) sharedUids.add(m.userId) else sharedUids.remove(m.userId) })
                                Column {
                                    Text(m.displayName, style = MaterialTheme.typography.bodyMedium)
                                    Text(m.roleEnum.arabicLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { Button(onClick = { showShareDialog = false }) { Text("اعتماد") } },
        )
    }
}
