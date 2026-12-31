package com.example.ui.components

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.MembershipStatus
import com.example.data.ResearchStatus
import com.example.data.RevisionEntry
import com.example.data.UiState
import com.example.ui.theme.PetrolGreenMedium
import com.example.ui.theme.StatusDraftBgLight
import com.example.ui.theme.StatusDraftLight
import com.example.ui.theme.StatusPendingBgLight
import com.example.ui.theme.StatusPendingLight
import com.example.ui.theme.StatusPublishedBgLight
import com.example.ui.theme.StatusPublishedLight
import com.example.ui.theme.StatusRejectedBgLight
import com.example.ui.theme.StatusRejectedLight
import com.example.ui.theme.StatusRevisionBgLight
import com.example.ui.theme.StatusRevisionLight
import com.example.util.DiffKind
import com.example.util.ExportableDocument
import com.example.util.computeLineDiff
import com.example.util.copyToClipboard
import com.example.util.formatTimestampArabic
import com.example.util.printOrExportPdf
import com.example.util.shareTextExport
import com.example.util.shareWordDocExport

@Composable
fun LionBrandBadge(
    size: Dp = 56.dp,
    modifier: Modifier = Modifier,
) {
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_lion_mark) else null
    Surface(
        modifier = modifier.size(size),
        shape = RoundedCornerShape(size * 0.28f),
        color = PetrolGreenMedium,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
    ) {
        AsyncImage(
            model = R.drawable.img_lion_mark,
            contentDescription = "شعار حُماة المنهج",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(size),
        )
    }
}

@Composable
fun StatusPill(
    label: String,
    textColor: Color,
    containerColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(50),
        modifier = modifier,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun ResearchStatusBadge(status: ResearchStatus, darkSurface: Boolean = false) {
    val (fg, bg) = when (status) {
        ResearchStatus.PUBLISHED -> if (darkSurface) Color(0xFF6CE5B1) to Color(0xFF103828) else StatusPublishedLight to StatusPublishedBgLight
        ResearchStatus.PENDING_REVIEW -> if (darkSurface) Color(0xFFF6C667) to Color(0xFF3E2D0B) else StatusPendingLight to StatusPendingBgLight
        ResearchStatus.NEEDS_REVISION -> if (darkSurface) Color(0xFF7DD3FC) to Color(0xFF0E3242) else StatusRevisionLight to StatusRevisionBgLight
        ResearchStatus.REJECTED -> if (darkSurface) Color(0xFFFF8F93) to Color(0xFF47181B) else StatusRejectedLight to StatusRejectedBgLight
        ResearchStatus.DRAFT -> if (darkSurface) Color(0xFFBCC6CE) to Color(0xFF252C33) else StatusDraftLight to StatusDraftBgLight
    }
    StatusPill(label = status.arabicLabel, textColor = fg, containerColor = bg)
}

@Composable
fun MembershipStatusBadge(status: MembershipStatus) {
    val (fg, bg) = when (status) {
        MembershipStatus.APPROVED -> StatusPublishedLight to StatusPublishedBgLight
        MembershipStatus.PENDING -> StatusPendingLight to StatusPendingBgLight
        MembershipStatus.SUSPENDED -> StatusRejectedLight to StatusRejectedBgLight
    }
    StatusPill(label = status.arabicLabel, textColor = fg, containerColor = bg)
}

@Composable
fun EmptyStateView(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 40.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp),
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(16.dp))
            Button(onClick = onAction) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
fun ExportActionsBar(
    doc: ExportableDocument,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedButton(
            onClick = { printOrExportPdf(context, doc) },
            modifier = Modifier.weight(1f).testTag("export_pdf_button"),
        ) {
            Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("PDF/طباعة", maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelMedium)
        }
        OutlinedButton(
            onClick = { shareWordDocExport(context, doc) },
            modifier = Modifier.weight(1f).testTag("export_word_button"),
        ) {
            Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("Word", maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelMedium)
        }
        IconButton(
            onClick = { shareTextExport(context, doc) },
            modifier = Modifier.testTag("export_txt_button"),
        ) {
            Icon(Icons.Outlined.Share, contentDescription = "مشاركة TXT")
        }
        IconButton(
            onClick = {
                copyToClipboard(context, doc.title, "${doc.title}\n\n${doc.body}\n\n${doc.referencesText}")
            },
            modifier = Modifier.testTag("copy_document_button"),
        ) {
            Icon(Icons.Outlined.ContentCopy, contentDescription = "نسخ النص")
        }
    }
}

@Composable
fun StorageQuotaCard(usedMb: Long, quotaMb: Long, modifier: Modifier = Modifier) {
    val safeQuota = quotaMb.coerceAtLeast(1L)
    val fraction = (usedMb.toFloat() / safeQuota.toFloat()).coerceIn(0f, 1f)
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("حصة التخزين السحابي", style = MaterialTheme.typography.titleSmall)
                Text(
                    "$usedMb / $safeQuota م.ب",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { fraction },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
            )
        }
    }
}

@Composable
fun NoteQuickDialog(
    targetTitle: String,
    initialNote: String = "",
    initialFavorite: Boolean = true,
    onDismiss: () -> Unit,
    onSave: (noteText: String, favorite: Boolean) -> Unit,
) {
    var noteText by remember { mutableStateOf(initialNote) }
    var favorite by remember { mutableStateOf(initialFavorite) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ملاحظة ومفضلة خاصة") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = targetTitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("ملاحظتك الشخصية (لا تظهر للآخرين)") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth().testTag("quick_note_input"),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Checkbox(checked = favorite, onCheckedChange = { favorite = it })
                    Icon(
                        if (favorite) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text("إضافة إلى العلامات المرجعية والمفضلة", style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(noteText, favorite) },
                modifier = Modifier.testTag("save_quick_note_button"),
            ) {
                Text("حفظ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        },
    )
}

@Composable
fun RevisionHistoryDialog(
    docTitle: String,
    currentContent: String,
    revisionsState: UiState<List<RevisionEntry>>,
    canRestore: Boolean,
    onDismiss: () -> Unit,
    onRestore: (RevisionEntry) -> Unit,
) {
    var selectedForDiff by remember { mutableStateOf<RevisionEntry?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("سجل التعديلات والنسخ", style = MaterialTheme.typography.titleLarge)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "إغلاق")
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth().heightIn(min = 180.dp, max = 440.dp)) {
                Text(
                    text = docTitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(8.dp))
                when (revisionsState) {
                    is UiState.Loading -> {
                        Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                    is UiState.Error -> {
                        Text(revisionsState.message, color = MaterialTheme.colorScheme.error)
                    }
                    is UiState.Success -> {
                        val revs = revisionsState.data
                        if (selectedForDiff != null) {
                            val rev = selectedForDiff!!
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("مقارنة النسخة #${rev.versionNumber} بالحالية", style = MaterialTheme.typography.titleSmall)
                                TextButton(onClick = { selectedForDiff = null }) { Text("عودة للقائمة") }
                            }
                            HorizontalDivider(Modifier.padding(vertical = 6.dp))
                            val diffLines = remember(rev.content, currentContent) {
                                computeLineDiff(rev.content, currentContent)
                            }
                            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                items(diffLines) { line ->
                                    val bg = when (line.kind) {
                                        DiffKind.ADDED -> Color(0xFF143D29).copy(alpha = 0.25f)
                                        DiffKind.REMOVED -> Color(0xFF6B1C20).copy(alpha = 0.22f)
                                        DiffKind.UNCHANGED -> Color.Transparent
                                    }
                                    val prefix = when (line.kind) {
                                        DiffKind.ADDED -> "+ "
                                        DiffKind.REMOVED -> "- "
                                        DiffKind.UNCHANGED -> "  "
                                    }
                                    Text(
                                        text = "$prefix${line.text}",
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.fillMaxWidth().background(bg).padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            if (canRestore) {
                                Spacer(Modifier.height(8.dp))
                                Button(
                                    onClick = {
                                        onRestore(rev)
                                        onDismiss()
                                    },
                                    modifier = Modifier.fillMaxWidth().testTag("restore_revision_button"),
                                ) {
                                    Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("استعادة هذه النسخة")
                                }
                            }
                        } else if (revs.isEmpty()) {
                            Text("لا توجد نسخ تاريخية محفوظة بعد.", style = MaterialTheme.typography.bodyMedium)
                        } else {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(revs, key = { it.id }) { rev ->
                                    Surface(
                                        modifier = Modifier.fillMaxWidth().border(
                                            1.dp,
                                            MaterialTheme.colorScheme.outlineVariant,
                                            RoundedCornerShape(10.dp),
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Text(
                                                    "نسخة #${rev.versionNumber}",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                )
                                                Text(
                                                    formatTimestampArabic(rev.createdAt),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            Text(
                                                "${rev.editorName} • ${rev.summary.ifBlank { "تحديث" }}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            Spacer(Modifier.height(6.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                OutlinedButton(onClick = { selectedForDiff = rev }) {
                                                    Text("مقارنة", style = MaterialTheme.typography.labelSmall)
                                                }
                                                if (canRestore) {
                                                    TextButton(onClick = {
                                                        onRestore(rev)
                                                        onDismiss()
                                                    }) {
                                                        Text("استعادة", style = MaterialTheme.typography.labelSmall)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("تم") }
        },
    )
}
