package com.example.ui.screens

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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.LocalLibrary
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.LibrarySource
import com.example.data.MemberProfile
import com.example.data.NoteTargetType
import com.example.data.SourceType
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ExportActionsBar
import com.example.ui.components.NoteQuickDialog
import com.example.ui.components.StatusPill
import com.example.util.ExportableDocument
import com.example.util.copyToClipboard
import com.example.util.normalizeArabic

@Composable
fun LibraryScreen(
    profile: MemberProfile,
    publicSources: List<LibrarySource>,
    privateSources: List<LibrarySource>,
    isBusy: Boolean,
    initialSourceId: String? = null,
    onBack: () -> Unit,
    onAddSource: (
        isPrivate: Boolean, title: String, author: String, sourceType: SourceType,
        category: String, volumeOrEdition: String, summary: String,
        fullTextExcerpt: String, publisher: String, year: String, attachmentLabel: String, onDone: () -> Unit,
    ) -> Unit,
    onDeleteSource: (isPrivate: Boolean, source: LibrarySource) -> Unit,
    onSaveNote: (NoteTargetType, String, String, String, Boolean) -> Unit,
) {
    val context = LocalContext.current
    var activeTab by remember { mutableIntStateOf(0) } // 0 public, 1 private
    var filterType by remember { mutableStateOf<SourceType?>(null) }
    var filterQuery by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }
    var readingSource by remember(initialSourceId, publicSources, privateSources) {
        mutableStateOf(
            if (initialSourceId != null) (publicSources + privateSources).firstOrNull { it.id == initialSourceId }
            else null
        )
    }
    var noteTarget by remember { mutableStateOf<LibrarySource?>(null) }

    val canAddCurrent = activeTab == 1 || profile.canEditPublicLibrary
    val coverPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_library_cover) else null

    val displayed = remember(activeTab, publicSources, privateSources, filterType, filterQuery) {
        val base = if (activeTab == 0) publicSources else privateSources
        val normQ = normalizeArabic(filterQuery.trim())
        base.filter { src ->
            (filterType == null || src.typeEnum == filterType) &&
                (normQ.isEmpty() || normalizeArabic("${src.title} ${src.author} ${src.category} ${src.summary} ${src.fullTextExcerpt}").contains(normQ))
        }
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
                            Text("المكتبة العلمية", style = MaterialTheme.typography.titleLarge)
                            Text("نظام مزدوج للمصادر: عامة ومكتبة خاصة بكل باحث", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    TabRow(selectedTabIndex = activeTab) {
                        Tab(selected = activeTab == 0, onClick = { activeTab = 0 }, text = { Text("المكتبة العامة (${publicSources.size})") })
                        Tab(selected = activeTab == 1, onClick = { activeTab = 1 }, text = { Text("مكتبتي الخاصة (${privateSources.size})") })
                    }
                }
            }
        },
        floatingActionButton = {
            if (canAddCurrent) {
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("add_library_source_fab"),
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = "إضافة مصدر")
                }
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Box(modifier = Modifier.fillMaxWidth().height(126.dp).clip(RoundedCornerShape(16.dp))) {
                    AsyncImage(
                        model = R.drawable.img_library_cover,
                        contentDescription = "غلاف المكتبة العلمية",
                        placeholder = coverPreview,
                        error = coverPreview,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier.fillMaxSize().background(
                            Brush.horizontalGradient(listOf(Color(0xFF0B2422).copy(alpha = 0.85f), Color.Black.copy(alpha = 0.3f)))
                        )
                    )
                    Column(
                        modifier = Modifier.align(Alignment.CenterStart).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            if (activeTab == 0) "مصادر المكتبة العلمية العامة" else "خزانة مصادرك الخاصة",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                        )
                        Text(
                            if (activeTab == 0) "مراجع محقّقة للكتب والبحوث والروايات متاحة لجميع الأعضاء"
                            else "أضف كتبك ووثائقك وملاحظاتك المصدرية بشكل مستقل",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.88f),
                        )
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = filterQuery,
                    onValueChange = { filterQuery = it },
                    label = { Text("تصفية بالعنوان أو المؤلف أو المتن...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("library_filter_input"),
                )
            }

            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FilterChip(selected = filterType == null, onClick = { filterType = null }, label = { Text("الكل") })
                    SourceType.entries.forEach { t ->
                        FilterChip(selected = filterType == t, onClick = { filterType = t }, label = { Text(t.arabicLabel) })
                    }
                }
            }

            if (displayed.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Outlined.LocalLibrary,
                        title = "لا توجد مصادر مطابقة",
                        subtitle = if (canAddCurrent) "أضف مصدراً جديداً مع بيانات الطبعة والمقتطف النصي ليدعم البحث والذكاء العلمي." else "ستظهر المصادر المعتمدة هنا فور إضافتها من الإدارة.",
                        actionLabel = if (canAddCurrent) "إضافة مصدر الآن" else null,
                        onAction = if (canAddCurrent) ({ showAddDialog = true }) else null,
                    )
                }
            } else {
                items(displayed, key = { it.id }) { src ->
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable { readingSource = src },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Outlined.MenuBook, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                Text(src.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                StatusPill(src.typeEnum.arabicLabel, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer)
                            }
                            Text(
                                buildString {
                                    append(src.author)
                                    if (src.volumeOrEdition.isNotBlank()) append(" • ${src.volumeOrEdition}")
                                    if (src.year.isNotBlank()) append(" • ${src.year}")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (src.summary.isNotBlank()) {
                                Text(src.summary, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    readingSource?.let { src ->
        val citation = buildString {
            append("${src.title} — ${src.author}")
            if (src.volumeOrEdition.isNotBlank()) append(" (${src.volumeOrEdition})")
            if (src.publisher.isNotBlank()) append("، ${src.publisher}")
            if (src.year.isNotBlank()) append("، ${src.year}")
        }
        val isPrivate = src.visibility == "PRIVATE"
        val canDelete = isPrivate || profile.isAdmin

        AlertDialog(
            onDismissRequest = { readingSource = null },
            title = { Text(src.title, style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatusPill("${src.typeEnum.arabicLabel} • ${src.category}", MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer)
                    Text(citation, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    if (src.summary.isNotBlank()) Text("الملخص: ${src.summary}", style = MaterialTheme.typography.bodySmall)
                    if (src.fullTextExcerpt.isNotBlank()) {
                        Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f), shape = RoundedCornerShape(10.dp)) {
                            Text(src.fullTextExcerpt, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp))
                        }
                    }
                    if (src.attachmentLabel.isNotBlank()) {
                        Text("الملف المرفق: ${src.attachmentLabel}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    ExportActionsBar(
                        ExportableDocument(
                            title = src.title,
                            author = src.author,
                            category = src.category,
                            abstractText = src.summary,
                            body = src.fullTextExcerpt.ifBlank { src.summary },
                            referencesText = citation,
                        )
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { copyToClipboard(context, "توثيق المصدر", citation) }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("نسخ التوثيق", style = MaterialTheme.typography.labelSmall)
                        }
                        IconButton(onClick = { noteTarget = src }) {
                            Icon(Icons.Outlined.BookmarkBorder, contentDescription = "حفظ في المفضلة")
                        }
                        if (canDelete) {
                            IconButton(onClick = {
                                onDeleteSource(isPrivate, src)
                                readingSource = null
                            }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف المصدر", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { readingSource = null }) { Text("إغلاق") } },
        )
    }

    if (showAddDialog) {
        AddLibrarySourceDialog(
            isPrivate = activeTab == 1,
            isBusy = isBusy,
            onDismiss = { showAddDialog = false },
            onSave = { title, author, type, cat, vol, sum, excerpt, pub, year, att ->
                onAddSource(activeTab == 1, title, author, type, cat, vol, sum, excerpt, pub, year, att) {
                    showAddDialog = false
                }
            },
        )
    }

    noteTarget?.let { src ->
        NoteQuickDialog(
            targetTitle = src.title,
            onDismiss = { noteTarget = null },
            onSave = { text, fav ->
                onSaveNote(NoteTargetType.LIBRARY, src.id, src.title, text, fav)
                noteTarget = null
            },
        )
    }
}

@Composable
private fun AddLibrarySourceDialog(
    isPrivate: Boolean,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        title: String, author: String, type: SourceType, category: String,
        vol: String, summary: String, excerpt: String, publisher: String,
        year: String, attachment: String,
    ) -> Unit,
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var author by remember { mutableStateOf("") }
    var sourceType by remember { mutableStateOf(SourceType.BOOK) }
    var category by remember { mutableStateOf("أصول ومنهجية") }
    var volume by remember { mutableStateOf("") }
    var publisher by remember { mutableStateOf("") }
    var year by remember { mutableStateOf("") }
    var summary by remember { mutableStateOf("") }
    var excerpt by remember { mutableStateOf("") }
    var attachment by remember { mutableStateOf("") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            attachment = context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                val idx = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && c.moveToFirst()) c.getString(idx) else null
            } ?: uri.lastPathSegment.orEmpty()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isPrivate) "إضافة مصدر لمكتبتي الخاصة" else "إضافة مصدر للمكتبة العامة") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SourceType.entries.forEach { t ->
                        FilterChip(selected = sourceType == t, onClick = { sourceType = t }, label = { Text(t.arabicLabel) })
                    }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان الكتاب / المصدر *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("lib_title_input"))
                OutlinedTextField(value = author, onValueChange = { author = it }, label = { Text("المؤلف / المحقّق *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("lib_author_input"))
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("التصنيف") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = volume, onValueChange = { volume = it }, label = { Text("الجزء / الطبعة") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = year, onValueChange = { year = it }, label = { Text("السنة") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = publisher, onValueChange = { publisher = it }, label = { Text("دار النشر / الجهة") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = summary, onValueChange = { summary = it }, label = { Text("وصف مختصر") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = excerpt, onValueChange = { excerpt = it }, label = { Text("مقتطف نصي مفهرس للبحث والذكاء العلمي") }, minLines = 3, maxLines = 6, modifier = Modifier.fillMaxWidth())
                OutlinedButton(onClick = { picker.launch(arrayOf("*/*")) }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (attachment.isBlank()) "ربط ملف مرجعي (PDF/Word/TXT)" else attachment, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, author, sourceType, category, volume, summary, excerpt, publisher, year, attachment) },
                enabled = !isBusy && title.isNotBlank() && author.isNotBlank(),
                modifier = Modifier.testTag("save_lib_source_button"),
            ) { Text("حفظ المصدر") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } },
    )
}
