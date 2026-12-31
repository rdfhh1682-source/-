package com.example.ui.screens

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
import androidx.compose.foundation.verticalScroll
import android.content.Context
import android.content.Intent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AuditLog
import com.example.data.Invitation
import com.example.data.LibrarySource
import com.example.data.MemberProfile
import com.example.data.MemberRole
import com.example.data.MembershipStatus
import com.example.data.PlatformSettings
import com.example.data.ResearchPaper
import com.example.data.ResearchStatus
import com.example.data.SectionNode
import com.example.ui.components.MembershipStatusBadge
import com.example.ui.components.ResearchStatusBadge
import com.example.ui.components.StatusPill
import com.example.util.copyToClipboard
import com.example.util.formatTimestampArabic

@Composable
fun AdminPanelScreen(
    members: List<MemberProfile>,
    invitations: List<Invitation>,
    sections: List<SectionNode>,
    papers: List<ResearchPaper>,
    librarySources: List<LibrarySource>,
    auditLogs: List<AuditLog>,
    settings: PlatformSettings,
    isBusy: Boolean,
    onBack: () -> Unit,
    onCreateInvite: (code: String, role: MemberRole, maxUses: Long, note: String, onDone: () -> Unit) -> Unit,
    onToggleInvite: (Invitation) -> Unit,
    onDeleteInvite: (Invitation) -> Unit,
    onUpdateMember: (
        member: MemberProfile, role: MemberRole, status: MembershipStatus, quotaMb: Long,
        canCreateSections: Boolean, canEditNodes: Boolean, canDeleteNodes: Boolean,
        canReviewResearch: Boolean, canManageLibrary: Boolean, canUseAi: Boolean,
        canManageUsers: Boolean, onDone: () -> Unit,
    ) -> Unit,
    onReviewPaper: (ResearchPaper, ResearchStatus, String) -> Unit,
    onSaveSettings: (
        recycleBinDays: Long, defaultQuotaMb: Long, aiEnabled: Boolean,
        aiInstructions: String, inviteRequired: Boolean, recordBackupNow: Boolean,
    ) -> Unit,
) {
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    var editingMember by remember { mutableStateOf<MemberProfile?>(null) }
    var showCreateInvite by remember { mutableStateOf(false) }
    var inviteToDelete by remember { mutableStateOf<Invitation?>(null) }

    val pendingMembers = members.count { it.statusEnum == MembershipStatus.PENDING }
    val pendingPapers = papers.filter { it.statusEnum == ResearchStatus.PENDING_REVIEW && !it.softDeleted }

    val tabs = listOf(
        "الإحصائيات",
        "الأعضاء ($pendingMembers)",
        "الدعوات",
        "مراجعة البحوث (${pendingPapers.size})",
        "الإعدادات",
        "السجل",
    )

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
                            Text("لوحة المدير العام", style = MaterialTheme.typography.titleLarge)
                            Text("إدارة العضويات والصلاحيات والأقسام والذكاء والتخزين", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    ScrollableTabRow(selectedTabIndex = tab, edgePadding = 8.dp) {
                        tabs.forEachIndexed { idx, label ->
                            Tab(selected = tab == idx, onClick = { tab = idx }, text = { Text(label) })
                        }
                    }
                }
            }
        },
    ) { padding ->
        when (tab) {
            0 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            AdminStatCard("إجمالي الأعضاء", "${members.size}", Modifier.weight(1f))
                            AdminStatCard("طلبات توثيق معلّقة", "$pendingMembers", Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            AdminStatCard("الأقسام والخانات", "${sections.count { !it.softDeleted }}", Modifier.weight(1f))
                            AdminStatCard("سلة المحذوفات", "${sections.count { it.softDeleted }}", Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            AdminStatCard("بحوث بانتظار المراجعة", "${pendingPapers.size}", Modifier.weight(1f))
                            AdminStatCard("مصادر المكتبة", "${librarySources.size}", Modifier.weight(1f))
                        }
                    }
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("ملخص الحالة التشغيلية", style = MaterialTheme.typography.titleSmall)
                                Text("مدة حفظ سلة المحذوفات: ${settings.recycleBinDays} يوماً", style = MaterialTheme.typography.bodySmall)
                                Text("الحصة الافتراضية لكل عضو: ${settings.defaultQuotaMb} م.ب", style = MaterialTheme.typography.bodySmall)
                                Text("المساعد العلمي: ${if (settings.aiEnabled) "مفعّل" else "معطّل"}", style = MaterialTheme.typography.bodySmall)
                                Text("آخر نسخة احتياطية: ${settings.lastBackupLabel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
            1 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(members.sortedBy { if (it.statusEnum == MembershipStatus.PENDING) 0 else 1 }, key = { it.userId }) { m ->
                        Card(
                            modifier = Modifier.fillMaxWidth().clickable { editingMember = m },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(m.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    MembershipStatusBadge(m.statusEnum)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    StatusPill(m.roleEnum.arabicLabel, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer)
                                    if (m.inviteCodeUsed.isNotBlank()) {
                                        StatusPill("دعوة: ${m.inviteCodeUsed}", MaterialTheme.colorScheme.onSurfaceVariant, MaterialTheme.colorScheme.surfaceVariant)
                                    }
                                    StatusPill("${m.storageQuotaMb} م.ب", MaterialTheme.colorScheme.onSurfaceVariant, MaterialTheme.colorScheme.surfaceVariant)
                                }
                                if (m.specialty.isNotBlank()) {
                                    Text("التخصص: ${m.specialty}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
            2 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "توليد سريع مع نسخ تلقائي للحافظة:",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val generated = generateInviteCode(MemberRole.ADMIN)
                                        onCreateInvite(generated, MemberRole.ADMIN, 1L, "كود مدير إداري (توليد سريع)") {
                                            copyToClipboard(context, "كود مدير إداري", generated)
                                        }
                                    },
                                    enabled = !isBusy,
                                    modifier = Modifier.weight(1f).testTag("quick_admin_invite_button"),
                                ) { Text("مدير إداري") }
                                OutlinedButton(
                                    onClick = {
                                        val generated = generateInviteCode(MemberRole.SUPERVISOR)
                                        onCreateInvite(generated, MemberRole.SUPERVISOR, 1L, "كود مشرف (توليد سريع)") {
                                            copyToClipboard(context, "كود مشرف", generated)
                                        }
                                    },
                                    enabled = !isBusy,
                                    modifier = Modifier.weight(1f).testTag("quick_supervisor_invite_button"),
                                ) { Text("مشرف") }
                                OutlinedButton(
                                    onClick = {
                                        val generated = generateInviteCode(MemberRole.READER)
                                        onCreateInvite(generated, MemberRole.READER, 5L, "كود عضو (توليد سريع)") {
                                            copyToClipboard(context, "كود عضو", generated)
                                        }
                                    },
                                    enabled = !isBusy,
                                    modifier = Modifier.weight(1f).testTag("quick_member_invite_button"),
                                ) { Text("عضو") }
                            }
                            Button(onClick = { showCreateInvite = true }, modifier = Modifier.fillMaxWidth().testTag("create_invite_button")) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("إنشاء رمز دعوة مخصّص")
                            }
                        }
                    }
                    if (invitations.isEmpty()) {
                        item {
                            Text(
                                "لا توجد أكواد دعوة بعد. أنشئ كوداً لإدخال أعضاء أو مشرفين مباشرة.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    items(invitations, key = { it.code }) { inv ->
                        val targetRoleEnum = MemberRole.fromRaw(inv.targetRole)
                        val isExhausted = inv.usedCount >= inv.maxUses
                        val isSupervisorOrAdmin = targetRoleEnum == MemberRole.SUPERVISOR || targetRoleEnum == MemberRole.ADMIN
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Outlined.Key, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                        Text(inv.code, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    }
                                    Switch(checked = inv.active, onCheckedChange = { onToggleInvite(inv) })
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    StatusPill(
                                        label = targetRoleEnum.arabicLabel,
                                        textColor = if (isSupervisorOrAdmin) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.primary,
                                        containerColor = if (isSupervisorOrAdmin) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.primaryContainer,
                                    )
                                    StatusPill(
                                        label = when {
                                            !inv.active -> "معطّل"
                                            isExhausted -> "مكتمل الاستخدام"
                                            else -> "نشط"
                                        },
                                        textColor = when {
                                            !inv.active || isExhausted -> MaterialTheme.colorScheme.error
                                            else -> MaterialTheme.colorScheme.primary
                                        },
                                        containerColor = when {
                                            !inv.active || isExhausted -> MaterialTheme.colorScheme.errorContainer
                                            else -> MaterialTheme.colorScheme.surfaceVariant
                                        },
                                    )
                                    Text("الاستخدام: ${inv.usedCount}/${inv.maxUses}", style = MaterialTheme.typography.labelSmall)
                                }
                                if (inv.note.isNotBlank()) {
                                    Text(inv.note, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    IconButton(
                                        onClick = { shareInviteCode(context, inv) },
                                        modifier = Modifier.testTag("share_invite_${inv.code}"),
                                    ) {
                                        Icon(Icons.Outlined.Share, contentDescription = "مشاركة كود الدعوة")
                                    }
                                    IconButton(
                                        onClick = { copyToClipboard(context, "رمز الدعوة", inv.code) },
                                        modifier = Modifier.testTag("copy_invite_${inv.code}"),
                                    ) {
                                        Icon(Icons.Outlined.ContentCopy, contentDescription = "نسخ الرمز")
                                    }
                                    IconButton(
                                        onClick = { inviteToDelete = inv },
                                        modifier = Modifier.testTag("delete_invite_${inv.code}"),
                                    ) {
                                        Icon(
                                            Icons.Outlined.DeleteOutline,
                                            contentDescription = "حذف رمز الدعوة",
                                            tint = MaterialTheme.colorScheme.error,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            3 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (pendingPapers.isEmpty()) {
                        item { Text("لا توجد بحوث بانتظار المراجعة حالياً.", style = MaterialTheme.typography.bodyMedium) }
                    }
                    items(pendingPapers, key = { it.id }) { p ->
                        var note by remember(p.id) { mutableStateOf("") }
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(p.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                    ResearchStatusBadge(p.statusEnum)
                                }
                                Text("الباحث: ${p.authorName} • ${p.category}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("ملاحظة المراجعة") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = { onReviewPaper(p, ResearchStatus.PUBLISHED, note) }, modifier = Modifier.weight(1f)) { Text("اعتماد ونشر") }
                                    OutlinedButton(onClick = { onReviewPaper(p, ResearchStatus.NEEDS_REVISION, note) }, modifier = Modifier.weight(1f)) { Text("تعديل") }
                                    TextButton(onClick = { onReviewPaper(p, ResearchStatus.REJECTED, note) }) { Text("رفض", color = MaterialTheme.colorScheme.error) }
                                }
                            }
                        }
                    }
                }
            }
            4 -> {
                AdminSettingsTab(
                    settings = settings,
                    isBusy = isBusy,
                    modifier = Modifier.fillMaxSize().padding(padding),
                    onSave = onSaveSettings,
                )
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(auditLogs, key = { it.id }) { log ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(log.summary, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "${log.actorName} • ${log.actionType} • ${formatTimestampArabic(log.createdAt)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateInvite) {
        var role by remember { mutableStateOf(MemberRole.RESEARCHER) }
        var code by remember { mutableStateOf(generateInviteCode(MemberRole.RESEARCHER)) }
        var note by remember { mutableStateOf("") }
        var maxUsesText by remember { mutableStateOf("5") }
        AlertDialog(
            onDismissRequest = { showCreateInvite = false },
            title = { Text("إنشاء رمز دعوة جديد") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text("اختر نوع العضوية الممنوحة تلقائياً بالكود:", style = MaterialTheme.typography.labelLarge)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            MemberRole.READER,
                            MemberRole.RESEARCHER,
                            MemberRole.DEBATER,
                            MemberRole.SUPERVISOR,
                            MemberRole.ADMIN,
                        ).forEach { r ->
                            FilterChip(
                                selected = role == r,
                                onClick = {
                                    role = r
                                    if (code.isBlank() || code.contains("-")) {
                                        code = generateInviteCode(r)
                                    }
                                },
                                label = { Text(r.arabicLabel) },
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = code,
                            onValueChange = { code = it.uppercase().filter { ch -> ch.isLetterOrDigit() || ch == '-' || ch == '_' } },
                            label = { Text("رمز الدعوة") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("dialog_invite_code_input"),
                        )
                        IconButton(
                            onClick = { code = generateInviteCode(role) },
                            modifier = Modifier.testTag("generate_invite_code_button"),
                        ) {
                            Icon(Icons.Outlined.Casino, contentDescription = "توليد رمز عشوائي")
                        }
                    }
                    OutlinedTextField(
                        value = maxUsesText,
                        onValueChange = { maxUsesText = it.filter(Char::isDigit) },
                        label = { Text("أقصى عدد استخدامات") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("ملاحظة داخلية (اختياري)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        "عند إدخال هذا الرمز من قِبل العضو الجديد أو المعلّق، يُفعّل حسابه فوراً برتبة (${role.arabicLabel}) وصلاحياتها المعتمدة.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateInvite(code.trim(), role, (maxUsesText.toLongOrNull() ?: 1L).coerceAtLeast(1L), note.trim()) {
                            showCreateInvite = false
                        }
                    },
                    enabled = !isBusy && code.trim().length >= 4,
                    modifier = Modifier.testTag("confirm_create_invite_button"),
                ) {
                    Text("إنشاء الرمز")
                }
            },
            dismissButton = { TextButton(onClick = { showCreateInvite = false }) { Text("إلغاء") } },
        )
    }

    inviteToDelete?.let { inv ->
        AlertDialog(
            onDismissRequest = { inviteToDelete = null },
            title = { Text("حذف رمز الدعوة؟") },
            text = { Text("هل تريد حذف الرمز (${inv.code}) نهائياً؟ لن يتمكن أي عضو جديد من استخدامه بعد الحذف.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteInvite(inv)
                        inviteToDelete = null
                    },
                    enabled = !isBusy,
                ) { Text("حذف") }
            },
            dismissButton = { TextButton(onClick = { inviteToDelete = null }) { Text("إلغاء") } },
        )
    }

    editingMember?.let { m ->
        var role by remember(m.userId) { mutableStateOf(m.roleEnum) }
        var status by remember(m.userId) { mutableStateOf(m.statusEnum) }
        var quota by remember(m.userId) { mutableStateOf(m.storageQuotaMb.toString()) }
        var canCreateSec by remember(m.userId) { mutableStateOf(m.canCreateSections) }
        var canEditNode by remember(m.userId) { mutableStateOf(m.canEditNodes) }
        var canDelNode by remember(m.userId) { mutableStateOf(m.canDeleteNodes) }
        var canRev by remember(m.userId) { mutableStateOf(m.canReviewResearch) }
        var canLib by remember(m.userId) { mutableStateOf(m.canManageLibrary) }
        var canAi by remember(m.userId) { mutableStateOf(m.canUseAi) }
        var canUsers by remember(m.userId) { mutableStateOf(m.canManageUsers) }

        AlertDialog(
            onDismissRequest = { editingMember = null },
            title = { Text("إدارة عضو: ${m.displayName}") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("حالة التوثيق:", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MembershipStatus.entries.forEach { st ->
                            FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st.arabicLabel) })
                        }
                    }
                    Text("نوع العضوية:", style = MaterialTheme.typography.labelLarge)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MemberRole.entries.forEach { r ->
                            FilterChip(selected = role == r, onClick = { role = r }, label = { Text(r.arabicLabel) })
                        }
                    }
                    OutlinedTextField(value = quota, onValueChange = { quota = it.filter(Char::isDigit) }, label = { Text("حصة التخزين (م.ب)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Text("صلاحيات مخصصة إضافية:", style = MaterialTheme.typography.labelLarge)
                    PermCheckRow("إنشاء الأقسام والخانات", canCreateSec) { canCreateSec = it }
                    PermCheckRow("تحرير الخانات والمحتوى", canEditNode) { canEditNode = it }
                    PermCheckRow("نقل إلى سلة المحذوفات", canDelNode) { canDelNode = it }
                    PermCheckRow("مراجعة البحوث ونشرها", canRev) { canRev = it }
                    PermCheckRow("إدارة المكتبة العامة", canLib) { canLib = it }
                    PermCheckRow("استخدام المساعد العلمي", canAi) { canAi = it }
                    PermCheckRow("إدارة الأعضاء", canUsers) { canUsers = it }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateMember(
                            m, role, status, quota.toLongOrNull() ?: 500L,
                            canCreateSec, canEditNode, canDelNode, canRev, canLib, canAi, canUsers
                        ) { editingMember = null }
                    },
                    enabled = !isBusy,
                ) { Text("حفظ الصلاحيات") }
            },
            dismissButton = { TextButton(onClick = { editingMember = null }) { Text("إلغاء") } },
        )
    }
}

@Composable
private fun AdminStatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(value, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun PermCheckRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = onChange)
        Text(label, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun AdminSettingsTab(
    settings: PlatformSettings,
    isBusy: Boolean,
    modifier: Modifier = Modifier,
    onSave: (Long, Long, Boolean, String, Boolean, Boolean) -> Unit,
) {
    var trashDays by remember(settings.recycleBinDays) { mutableStateOf(settings.recycleBinDays.toString()) }
    var defaultQuota by remember(settings.defaultQuotaMb) { mutableStateOf(settings.defaultQuotaMb.toString()) }
    var aiEnabled by remember(settings.aiEnabled) { mutableStateOf(settings.aiEnabled) }
    var aiInst by remember(settings.aiInstructions) { mutableStateOf(settings.aiInstructions) }
    var inviteReq by remember(settings.inviteRequired) { mutableStateOf(settings.inviteRequired) }

    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        OutlinedTextField(value = trashDays, onValueChange = { trashDays = it.filter(Char::isDigit) }, label = { Text("مدة الاحتفاظ في سلة المحذوفات (أيام)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = defaultQuota, onValueChange = { defaultQuota = it.filter(Char::isDigit) }, label = { Text("حصة التخزين الافتراضية لكل عضو (م.ب)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("تفعيل التسجيل بالدعوات فقط", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = inviteReq, onCheckedChange = { inviteReq = it })
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("تفعيل المساعد العلمي بالذكاء الاصطناعي", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = aiEnabled, onCheckedChange = { aiEnabled = it })
        }
        OutlinedTextField(
            value = aiInst,
            onValueChange = { aiInst = it },
            label = { Text("ضوابط وتوجيهات إضافية للمساعد العلمي") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            onClick = { onSave(trashDays.toLongOrNull() ?: 30L, defaultQuota.toLongOrNull() ?: 500L, aiEnabled, aiInst, inviteReq, false) },
            enabled = !isBusy,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("حفظ الإعدادات العامة")
        }
        OutlinedButton(
            onClick = { onSave(trashDays.toLongOrNull() ?: 30L, defaultQuota.toLongOrNull() ?: 500L, aiEnabled, aiInst, inviteReq, true) },
            enabled = !isBusy,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Outlined.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("تسجيل نسخة احتياطية مرجعية الآن")
        }
        Text("آخر نسخة مسجّلة: ${settings.lastBackupLabel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun generateInviteCode(role: MemberRole): String {
    val prefix = when (role) {
        MemberRole.SUPERVISOR -> "SUP"
        MemberRole.ADMIN, MemberRole.GENERAL_ADMIN -> "ADM"
        MemberRole.RESEARCHER -> "RES"
        MemberRole.DEBATER -> "DEB"
        MemberRole.READER -> "MBR"
    }
    val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    val suffix = (1..4).map { alphabet.random() }.joinToString("")
    return "$prefix-$suffix"
}

private fun shareInviteCode(context: Context, inv: Invitation) {
    val roleLabel = MemberRole.fromRaw(inv.targetRole).arabicLabel
    val message = buildString {
        appendLine("دعوة للانضمام إلى منصة حُماة المنهج")
        appendLine("نوع العضوية: $roleLabel")
        appendLine("رمز الدعوة: ${inv.code}")
        appendLine("أدخل الرمز في بوابة الدعوة بعد تسجيل الدخول ليُفعّل حسابك فوراً.")
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "دعوة منصة حُماة المنهج")
        putExtra(Intent.EXTRA_TEXT, message)
    }
    context.startActivity(Intent.createChooser(intent, "مشاركة رمز الدعوة"))
}
